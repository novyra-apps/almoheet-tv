package com.almoheet.tv

import android.app.Activity
import com.almoheet.tv.ui.*
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w960dp-h540dp-land-xhdpi")
class ScreenShotTest {

    private val outDir = File(System.getProperty("shots.dir") ?: "/tmp/shots")

    private fun seedSubscription() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val p = ctx.getSharedPreferences("almoheet_tv_prefs", android.content.Context.MODE_PRIVATE)
        p.edit()
            .putString("sub_type", "VIP")
            .putString("sub_tier", "GOLD")
            .putString("sub_code", "TV-DEMO-1234")
            .putString("sub_plan_name", "الباقة الأساسية VIP")
            .putLong("sub_expiry_ms", System.currentTimeMillis() + 30L * 24 * 3600 * 1000)
            .putBoolean("trial_used", true)
            .putString("last_channel_id", "101")
            .apply()
    }

    private fun shoot(activity: Activity, name: String) {
        val decor: View = activity.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, 1920, 1080)
        val v: View = activity.findViewById(android.R.id.content) ?: decor
        v.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        )
        v.layout(0, 0, 1920, 1080)
        val bmp = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        v.draw(c)
        outDir.mkdirs()
        FileOutputStream(File(outDir, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun run(name: String, build: () -> Activity) {
        try {
            seedSubscription()
            val a = build()
            shoot(a, name)
            println("SHOT_OK $name")
        } catch (t: Throwable) {
            println("SHOT_FAIL $name ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    @Test
    fun all() {
        run("01-splash") { Robolectric.buildActivity(SplashActivity::class.java).setup().get() }
        run("02-welcome") { Robolectric.buildActivity(WelcomeActivity::class.java).setup().get() }
        run("03-home") { Robolectric.buildActivity(HomeActivity::class.java).setup().get() }
        run("04-catalog") {
            val i = Intent(ApplicationProvider.getApplicationContext(), MediaCatalogActivity::class.java)
            Robolectric.buildActivity(MediaCatalogActivity::class.java, i).setup().get()
        }
        run("05-details") {
            val i = Intent(ApplicationProvider.getApplicationContext(), SeriesDetailsActivity::class.java)
                .putExtra("SERIES_TITLE", "الخربة")
                .putExtra("SERIES_DESC", "حكاية حارة على أطراف المدينة، تروي على مدى ثلاثين حلقة حيوات متشابكة.")
            Robolectric.buildActivity(SeriesDetailsActivity::class.java, i).setup().get()
        }
        run("06-player") {
            val i = Intent(ApplicationProvider.getApplicationContext(), LivePlayerActivity::class.java)
            Robolectric.buildActivity(LivePlayerActivity::class.java, i).setup().get()
        }
        run("06b-player-osd") {
            val i = Intent(ApplicationProvider.getApplicationContext(), LivePlayerActivity::class.java)
            val a = Robolectric.buildActivity(LivePlayerActivity::class.java, i).setup().get()
            fun key(code: Int) {
                a.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code))
                a.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code))
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
            }
            key(android.view.KeyEvent.KEYCODE_DPAD_CENTER)   // pick the focused channel
            Thread.sleep(400)
            key(android.view.KeyEvent.KEYCODE_DPAD_DOWN)     // bring up the on-screen controls
            a
        }
        run("07-search") { Robolectric.buildActivity(SearchActivity::class.java).setup().get() }
        run("08-settings") { Robolectric.buildActivity(SettingsActivity::class.java).setup().get() }
    }
}
