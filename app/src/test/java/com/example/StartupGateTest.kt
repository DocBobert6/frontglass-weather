package com.example

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Permanent Robolectric startup gate: MainActivity must compose its
 * first frame with the five-tab shell present. This guards the class
 * of launch failure that unit tests and a green compile cannot see.
 * Network and location are not required for the empty first frame.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StartupGateTest {

    @Test
    fun mainActivityFirstFrameComposes() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        controller.setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val decor = activity.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, 1080, 2400)
        shadowOf(Looper.getMainLooper()).idle()
        val composeView = findComposeView(decor)
        assertTrue("no AndroidComposeView in the first frame", composeView != null)
        val owner = composeView!!.javaClass
            .getMethod("getSemanticsOwner")
            .invoke(composeView) as androidx.compose.ui.semantics.SemanticsOwner
        val texts = mutableListOf<String>()
        collectTexts(owner.rootSemanticsNode, texts)
        controller.pause().stop().destroy()
        assertTrue("Forecast tab missing from first frame: $texts", texts.any { it.contains("Forecast") })
        assertTrue("Radar tab missing from first frame: $texts", texts.any { it.contains("Radar") })
        assertTrue("Settings tab missing from first frame: $texts", texts.any { it.contains("Settings") })
    }

    private fun findComposeView(view: View): View? {
        if (view.javaClass.name == "androidx.compose.ui.platform.AndroidComposeView") return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findComposeView(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun collectTexts(node: SemanticsNode, out: MutableList<String>) {
        node.config.getOrNull(SemanticsProperties.Text)?.forEach { out.add(it.text) }
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.forEach { out.add(it) }
        node.children.forEach { collectTexts(it, out) }
    }
}
