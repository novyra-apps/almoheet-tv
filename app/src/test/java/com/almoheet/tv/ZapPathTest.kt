package com.almoheet.tv

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.almoheet.tv.model.Channel
import com.almoheet.tv.ui.ChannelOverlayAdapter
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * Cost of the two operations a channel change runs through:
 *  - re-entering a category (updateChannels) - used to rebind all 164 rows
 *  - moving the playing marker (setPlayingChannel) - the zap itself
 * Old path = the adapter's previous notifyDataSetChanged(); new path = the targeted update.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w960dp-h540dp-land-xhdpi")
class ZapPathTest {

    private fun channels(n: Int) = (1..n).map {
        Channel(
            id = "ch_$it", number = 100 + it, name = "قناة $it", categoryId = "all",
            logoUrl = "", streamUrl = "https://example.invalid/$it.m3u8", quality = "FHD 1080p"
        )
    }

    private fun pass(rv: RecyclerView) {
        rv.measure(View.MeasureSpec.makeMeasureSpec(420, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY))
        rv.layout(0, 0, 420, 800)
        val b = Bitmap.createBitmap(420, 800, Bitmap.Config.ARGB_8888)
        rv.draw(Canvas(b)); b.recycle()
    }

    @Test
    fun zapPath() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val list = channels(164)
        val adapter = ChannelOverlayAdapter(list, "ch_1", { false }, {}, {}, { _, _ -> })
        val rv = RecyclerView(ctx)
        rv.layoutManager = LinearLayoutManager(ctx)
        rv.adapter = adapter
        pass(rv)

        fun time(label: String, body: () -> Unit): Long {
            val runs = ArrayList<Long>()
            repeat(7) {
                val t0 = System.nanoTime()
                body()
                pass(rv)
                runs.add((System.nanoTime() - t0) / 1_000_000L)
            }
            runs.sort()
            val med = runs[runs.size / 2]
            println(String.format(Locale.US, "ZAPPATH %-24s median=%dms runs=%s", label, med, runs))
            return med
        }

        val beforeCategory = time("category-enter-rebind-all") { adapter.notifyDataSetChanged() }
        val afterCategory = time("category-enter-targeted") { adapter.updateChannels(list, "ch_1") }
        val beforeZap = time("zap-rebind-all") {
            adapter.notifyDataSetChanged()
        }
        val afterZap = time("zap-two-rows") {
            adapter.setPlayingChannel("ch_77")
            adapter.setPlayingChannel("ch_78")
        }
        println("ZAPPATH category speedup=" + String.format(Locale.US, "%.1fx", beforeCategory.toDouble() / afterCategory.toDouble()))
        println("ZAPPATH zap speedup=" + String.format(Locale.US, "%.1fx", beforeZap.toDouble() / afterZap.toDouble()))
    }
}
