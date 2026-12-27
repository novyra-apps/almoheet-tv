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
 * Channel switching used to rebind the whole 164-row list on every zap. This measures the
 * old call (range over every row) against the new one (the two rows that changed) on the
 * same adapter, same viewport.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w960dp-h540dp-land-xhdpi")
class ZapCostTest {

    private fun channels(n: Int) = (1..n).map {
        Channel(
            id = "ch_$it",
            number = 100 + it,
            name = "قناة تجريبية رقم $it",
            categoryId = "all",
            logoUrl = "",
            streamUrl = "https://example.invalid/$it.m3u8",
            quality = "FHD 1080p"
        )
    }

    private fun layoutPass(rv: RecyclerView) {
        rv.measure(
            View.MeasureSpec.makeMeasureSpec(420, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY)
        )
        rv.layout(0, 0, 420, 800)
        val bmp = Bitmap.createBitmap(420, 800, Bitmap.Config.ARGB_8888)
        rv.draw(Canvas(bmp))
        bmp.recycle()
    }

    @Test
    fun zapCost() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val list = channels(164)
        val adapter = ChannelOverlayAdapter(list, "ch_1", { false }, {}, {}, { _, _ -> })
        val rv = RecyclerView(ctx)
        rv.layoutManager = LinearLayoutManager(ctx, LinearLayoutManager.VERTICAL, false)
        rv.adapter = adapter
        layoutPass(rv)

        fun time(label: String, body: () -> Unit): Long {
            val runs = ArrayList<Long>()
            repeat(6) {
                val t0 = System.nanoTime()
                body()
                layoutPass(rv)
                runs.add((System.nanoTime() - t0) / 1_000_000L)
            }
            runs.sort()
            val median = runs[runs.size / 2]
            println(String.format(Locale.US, "ZAP %-22s median=%dms runs=%s", label, median, runs))
            return median
        }

        val before = time("rebind-all-164") {
            adapter.notifyItemRangeChanged(0, list.size, ChannelOverlayAdapter.PAYLOAD_STATE)
        }
        val after = time("rebind-2-changed") {
            adapter.setPlayingChannel("ch_77")
            adapter.setPlayingChannel("ch_78")
        }
        println("ZAP speedup = ${String.format(Locale.US, "%.1fx", before.toDouble() / after.toDouble())}")
    }
}
