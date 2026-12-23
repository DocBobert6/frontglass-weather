package com.example.music

import kotlin.random.Random

/**
 * Pure next-track picker for the background music. No Android imports,
 * so it is covered by the pure kotlinc tests (run-pure-tests.sh).
 *
 * Each bundled track set plays in random order, never the same track
 * twice in a row — the same rule the original player uses.
 */

/**
 * Music track sets (Settings -> Music, 1.2.0). Smooth Jazz is the
 * 1.0.4 CC BY set and stays the default, including for upgraders
 * with no stored value. Retro is the four AI-generated tracks from
 * the ws4kp project (netbymatt/ws4kp, MIT; credited in
 * licenses/MUSIC.md and Settings -> Data sources). The set choice
 * is independent of the design skin: any skin can play either set,
 * and picking the Retro skin does not switch the music.
 */
object MusicSet {
    const val SMOOTH_JAZZ = "smooth_jazz"
    const val RETRO = "retro"

    val ORDERED: List<String> = listOf(SMOOTH_JAZZ, RETRO)
    val LABELS: List<String> = listOf("Smooth Jazz", "Retro")

    fun normalize(stored: String?): String =
        if (stored in ORDERED) stored!! else SMOOTH_JAZZ

    fun labelFor(stored: String?): String =
        LABELS[ORDERED.indexOf(normalize(stored))]

    fun indexOf(stored: String?): Int = ORDERED.indexOf(normalize(stored))
}

/**
 * Picks the next track index. [currentIndex] is the track playing now,
 * or -1 when nothing is playing yet. Never returns [currentIndex] when
 * there is more than one track; with a single track there is nothing
 * else to pick, so it returns 0.
 */
fun nextTrackIndex(currentIndex: Int, trackCount: Int, random: Random): Int {
    if (trackCount <= 1) return 0
    if (currentIndex !in 0 until trackCount) return random.nextInt(trackCount)
    val pick = random.nextInt(trackCount - 1)
    return if (pick >= currentIndex) pick + 1 else pick
}
