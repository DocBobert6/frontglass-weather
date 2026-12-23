#!/usr/bin/env python3
"""Permanent Release Guard: verify no DEX method exceeds MAX_REGISTERS (255).

Pure standard-library parser for Android DEX files inside APKs or directories.
Exits non-zero if any method's code_item.registers_size > 255.
"""
import struct
import sys
import zipfile
from pathlib import Path

MAX_REGISTERS = 255


def read_uleb128(data: bytes, offset: int) -> tuple[int, int]:
    result = 0
    shift = 0
    while True:
        byte = data[offset]
        offset += 1
        result |= (byte & 0x7F) << shift
        if (byte & 0x80) == 0:
            return result, offset
        shift += 7


def _dex_string(dex: bytes, string_ids_off: int, idx: int) -> str:
    str_off = struct.unpack_from("<I", dex, string_ids_off + idx * 4)[0]
    _, pos = read_uleb128(dex, str_off)
    end = dex.find(b"\x00", pos)
    return dex[pos:end].decode("utf-8", errors="replace")


def _method_label(dex: bytes, method_idx: int) -> str:
    """Resolve a method_id index to 'Lcom/foo/Bar;->name' for diagnostics."""
    try:
        string_ids_off = struct.unpack_from("<I", dex, 60)[0]
        type_ids_off = struct.unpack_from("<I", dex, 68)[0]
        method_ids_off = struct.unpack_from("<I", dex, 92)[0]
        class_idx, _proto_idx, name_idx = struct.unpack_from(
            "<HHI", dex, method_ids_off + method_idx * 8)
        descriptor_idx = struct.unpack_from(
            "<I", dex, type_ids_off + class_idx * 4)[0]
        cls = _dex_string(dex, string_ids_off, descriptor_idx)
        name = _dex_string(dex, string_ids_off, name_idx)
        return f"{cls}->{name}"
    except Exception:
        return f"method#{method_idx}"


def scan_dex_bytes(dex: bytes, source_name: str) -> tuple[int, list[tuple[str, int, int]]]:
    if len(dex) < 112 or dex[:4] != b"dex\n":
        raise ValueError(f"{source_name}: invalid DEX header")

    class_defs_size, class_defs_off = struct.unpack_from("<II", dex, 96)
    checked = 0
    offenders: list[tuple[str, int, int]] = []

    for i in range(class_defs_size):
        class_off = class_defs_off + i * 32
        class_data_off = struct.unpack_from("<I", dex, class_off + 24)[0]
        if class_data_off == 0:
            continue

        pos = class_data_off
        static_fields_size, pos = read_uleb128(dex, pos)
        instance_fields_size, pos = read_uleb128(dex, pos)
        direct_methods_size, pos = read_uleb128(dex, pos)
        virtual_methods_size, pos = read_uleb128(dex, pos)

        # Skip fields
        for _ in range(static_fields_size + instance_fields_size):
            _, pos = read_uleb128(dex, pos)
            _, pos = read_uleb128(dex, pos)

        # Inspect direct and virtual methods
        method_idx = 0
        for group_idx, count in enumerate((direct_methods_size, virtual_methods_size)):
            method_idx = 0
            for _ in range(count):
                diff, pos = read_uleb128(dex, pos)
                method_idx += diff
                _, pos = read_uleb128(dex, pos)  # access_flags
                code_off, pos = read_uleb128(dex, pos)
                if code_off == 0:
                    continue
                registers_size = struct.unpack_from("<H", dex, code_off)[0]
                checked += 1
                if registers_size > MAX_REGISTERS:
                    kind = "direct" if group_idx == 0 else "virtual"
                    label = _method_label(dex, method_idx)
                    offenders.append((f"{source_name}:{kind}#{method_idx} {label}", registers_size, code_off))

    return checked, offenders


def load_class_mapping(mapping: Path) -> dict[str, str]:
    """Map obfuscated class descriptor (Lmd0;) to original class name."""
    result: dict[str, str] = {}
    if not mapping.is_file():
        return result
    for line in mapping.read_text(errors="replace").splitlines():
        if line and not line[0].isspace() and " -> " in line and line.rstrip().endswith(":"):
            original, obfuscated = line.rstrip()[:-1].split(" -> ", 1)
            result["L" + obfuscated.replace(".", "/") + ";"] = original
    return result


def scan_target(target: Path, mapping: Path | None = None) -> int:
    apks = [target] if target.is_file() and target.suffix == ".apk" else sorted(target.glob("*.apk"))
    if not apks:
        print(f"No APK files found at {target}")
        return 1

    total_checked = 0
    all_offenders: list[tuple[str, int, int]] = []
    for apk in apks:
        with zipfile.ZipFile(apk, "r") as zf:
            dex_names = sorted(n for n in zf.namelist() if n.endswith(".dex"))
            for dex_name in dex_names:
                checked, offenders = scan_dex_bytes(zf.read(dex_name), f"{apk.name}!{dex_name}")
                total_checked += checked
                all_offenders.extend(offenders)

    print(f"DEX Register Guard: inspected {total_checked} methods across {len(apks)} APK(s) (limit={MAX_REGISTERS}).")
    if all_offenders:
        class_map = load_class_mapping(mapping) if mapping else {}
        print("FAIL: methods exceeding register limit:")
        for label, regs, off in all_offenders[:20]:
            descriptor = label.rsplit(" ", 1)[-1].split("->")[0]
            original = class_map.get(descriptor)
            suffix = f" (original: {original})" if original else ""
            print(f"  - {label}: {regs} registers (offset 0x{off:x}){suffix}")
        return 1

    print("PASS: all methods use <= 255 registers.")
    return 0


def main() -> int:
    if len(sys.argv) not in (2, 3):
        print("Usage: check_dex_registers.py <apk-file-or-dir> [r8-mapping.txt]")
        return 2
    mapping = Path(sys.argv[2]) if len(sys.argv) == 3 else None
    return scan_target(Path(sys.argv[1]), mapping)


if __name__ == "__main__":
    raise SystemExit(main())
