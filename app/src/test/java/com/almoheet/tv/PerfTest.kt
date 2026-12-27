package com.almoheet.tv

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.almoheet.tv.ui.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * In-process timing harness. Robolectric is not a device: the absolute numbers are
 * not TV boot times, but the same measurement taken before and after a change on the
 * same box is a fair comparison of inflate + bind + first-draw work.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w960dp-h540dp-land-xhdpi")
class PerfTest {

    private fun seed() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almoheet_tv_prefs", android.content.Context.MODE_PRIVATE)
            .edit()
            .putString("sub_type", "VIP").putString("sub_tier", "GOLD")
            .putString("sub_code", "TV-DEMO-1234").putString("sub_plan_name", "الباقة الأساسية VIP")
            .putLong("sub_expiry_ms", System.currentTimeMillis() + 30L * 24 * 3600 * 1000)
            .putBoolean("trial_used", true).putString("last_channel_id", "101")
            .apply()
    }

    private fun firstFrame(a: Activity) {
        val v: View = a.findViewById(android.R.id.content) ?: a.window.decorView
        v.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        )
        v.layout(0, 0, 1920, 1080)
        val bmp = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        bmp.recycle()
    }

    private fun time(label: String, body: () -> Activity): Double {
        seed()
        val runs = ArrayList<Long>()
        repeat(4) { i ->
            val t0 = System.nanoTime()
            val a = body()
            firstFrame(a)
            val ms = (System.nanoTime() - t0) / 1_000_000L
            if (i > 0) runs.add(ms)          // first run pays class loading; report the rest
            try { a.finish() } catch (_: Throwable) {}
        }
        runs.sort()
        val median = runs[runs.size / 2]
        println(String.format(Locale.US, "PERF %-14s median=%dms runs=%s", label, median, runs))
        return median.toDouble()
    }

    @Test
    fun measure() {
        time("home") { Robolectric.buildActivity(HomeActivity::class.java).setup().get() }
        time("catalog") { Robolectric.buildActivity(MediaCatalogActivity::class.java).setup().get() }
        time("settings") { Robolectric.buildActivity(SettingsActivity::class.java).setup().get() }
        time("search") { Robolectric.buildActivity(SearchActivity::class.java).setup().get() }
        time("player") {
            val i = Intent(ApplicationProvider.getApplicationContext(), LivePlayerActivity::class.java)
            Robolectric.buildActivity(LivePlayerActivity::class.java, i).setup().get()
        }
        time("player-ch") {
            val i = Intent(ApplicationProvider.getApplicationContext(), LivePlayerActivity::class.java)
                .putExtra("CHANNEL_ID", "104")
            Robolectric.buildActivity(LivePlayerActivity::class.java, i).setup().get()
        }
    }
}
