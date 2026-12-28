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
import java.io.File
import java.io.FileOutputStream

/** Two or three screens per JVM: the 2 GB box cannot hold the whole set at once. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w960dp-h540dp-land-xhdpi")
class Shots2Test {
    private val outDir = File(System.getProperty("shots.dir") ?: "/tmp/shots")

    private fun seed() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almoheet_tv_prefs", android.content.Context.MODE_PRIVATE)
            .edit().putString("sub_type", "VIP").putString("sub_tier", "GOLD")
            .putString("sub_code", "TV-DEMO-1234").putString("sub_plan_name", "الباقة الأساسية VIP")
            .putLong("sub_expiry_ms", System.currentTimeMillis() + 30L * 24 * 3600 * 1000)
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

    @Test fun home() {
        seed()
        val a = Robolectric.buildActivity(HomeActivity::class.java).setup().get()
        shoot(a, "a-home")
    }

    @Test fun settings() {
        seed()
        val a = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        shoot(a, "a-settings")
    }

    @Test fun catalog() {
        seed()
        val i = Intent(ApplicationProvider.getApplicationContext(), MediaCatalogActivity::class.java)
            .putExtra("SECTION_KEY", "series").putExtra("SECTION_TITLE", "المسلسلات")
        val a = Robolectric.buildActivity(MediaCatalogActivity::class.java, i).setup().get()
        shoot(a, "a-catalog")
    }
}
