package com.almoheet.tv

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.KeyEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.almoheet.tv.ui.LivePlayerActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w960dp-h540dp-land-xhdpi")
class Shots3Test {
    private val outDir = File(System.getProperty("shots.dir") ?: "/tmp/shots")

    private fun seed() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almoheet_tv_prefs", android.content.Context.MODE_PRIVATE)
            .edit().putString("sub_type", "VIP").putString("sub_tier", "GOLD")
            .putString("sub_code", "TV-DEMO-1234").putLong("sub_expiry_ms", System.currentTimeMillis() + 30L * 24 * 3600 * 1000)
            .putBoolean("trial_used", true).putString("last_channel_id", "101").apply()
    }

    private fun shoot(a: Activity, name: String) {
        val v: View = a.findViewById(android.R.id.content) ?: a.window.decorView
        v.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, 1920, 1080)
        val bmp = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        outDir.mkdirs()
        FileOutputStream(File(outDir, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        println("SHOT_OK $name")
    }

    @Test fun player() {
        seed()
        val a = Robolectric.buildActivity(LivePlayerActivity::class.java).setup().get()
        shoot(a, "b-player")
        fun key(code: Int) {
            a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
            a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
            ShadowLooper.idleMainLooper()
        }
        key(KeyEvent.KEYCODE_DPAD_DOWN)
        ShadowLooper.idleMainLooper()
        shoot(a, "b-player-overlay")
    }
}
