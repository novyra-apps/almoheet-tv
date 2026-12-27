package com.almoheet.tv

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.almoheet.tv.data.YouTubeChannelEngine
import com.almoheet.tv.ui.LivePlayerActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Drives every playback mode the app has and records what the player does.
 * Robolectric cannot decode video, so "does it play" is not what this proves: it proves the
 * activity comes up, the overlays reach the right state, and every remote key is answered
 * without a crash or a dead screen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w960dp-h540dp-land-xhdpi")
class PlayerAuditTest {

    private fun seed() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almoheet_tv_prefs", android.content.Context.MODE_PRIVATE)
            .edit()
            .putString("sub_type", "VIP").putString("sub_tier", "GOLD")
            .putString("sub_code", "TV-DEMO-1234")
            .putLong("sub_expiry_ms", System.currentTimeMillis() + 30L * 24 * 3600 * 1000)
            .putBoolean("trial_used", true).putString("last_channel_id", "101")
            .apply()
    }

    private fun draw(a: Activity) {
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

    private fun key(a: Activity, code: Int) {
        a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        ShadowLooper.idleMainLooper()
    }

    private fun txt(a: Activity, id: Int): String =
        (a.findViewById<TextView>(id)?.text ?: "").toString()

    private fun vis(a: Activity, id: Int): String =
        when (a.findViewById<View>(id)?.visibility) {
            View.VISIBLE -> "visible"; View.GONE -> "gone"; View.INVISIBLE -> "invisible"; else -> "missing"
        }

    private fun report(mode: String, a: Activity, extra: String = "") {
        val banner = txt(a, R.id.tvBannerChannelName)
        val status = txt(a, R.id.tvBufferingText)
        println(
            String.format(
                Locale.US,
                "AUDIT %-14s loading=%s retry=%s banner=[%s] status=[%s] %s",
                mode, vis(a, R.id.loadingOverlay), vis(a, R.id.btnRetryPlayback), banner, status, extra
            )
        )
    }

    private fun open(extra: (Intent) -> Unit = {}): Pair<LivePlayerActivity, Long> {
        seed()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val i = Intent(ctx, LivePlayerActivity::class.java)
        extra(i)
        val t0 = System.nanoTime()
        val a = Robolectric.buildActivity(LivePlayerActivity::class.java, i).setup().get()
        draw(a)
        return a to (System.nanoTime() - t0) / 1_000_000L
    }

    @Test
    fun liveTv() {
        val (a, ms) = open()
        report("live-open", a, "open=${ms}ms")
        val first = txt(a, R.id.tvBannerChannelName)

        key(a, KeyEvent.KEYCODE_DPAD_UP)
        ShadowLooper.idleMainLooper()
        report("live-zap-up", a, "from=[$first]")

        key(a, KeyEvent.KEYCODE_DPAD_DOWN)
        key(a, KeyEvent.KEYCODE_DPAD_DOWN)
        report("live-zap-down", a)

        key(a, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        report("live-playpause", a)

        key(a, KeyEvent.KEYCODE_1); key(a, KeyEvent.KEYCODE_0); key(a, KeyEvent.KEYCODE_5)
        report("live-digits", a)

        key(a, KeyEvent.KEYCODE_MENU)
        report("live-drawer", a)
        key(a, KeyEvent.KEYCODE_BACK)
        report("live-drawer-close", a)
        key(a, KeyEvent.KEYCODE_BACK)
        println("AUDIT live-back-home      finishing=${a.isFinishing}")
    }

    @Test
    fun liveSpecificChannel() {
        val (a, ms) = open { it.putExtra("CHANNEL_ID", "104") }
        report("channel-104", a, "open=${ms}ms")
        key(a, KeyEvent.KEYCODE_MEDIA_NEXT)
        report("channel-next-key", a)
    }

    @Test
    fun vodMp4() {
        val (a, ms) = open {
            it.putExtra("CUSTOM_STREAM_URL", "https://example.invalid/movie.mp4")
            it.putExtra("CUSTOM_STREAM_TITLE", "فيلم تجريبي")
        }
        report("vod-mp4", a, "open=${ms}ms")
        key(a, KeyEvent.KEYCODE_DPAD_CENTER)
        report("vod-mp4-controls", a)
        key(a, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        report("vod-mp4-playpause", a)
        key(a, KeyEvent.KEYCODE_BACK)
        println("AUDIT vod-mp4-back        finishing=${a.isFinishing}")
    }

    @Test
    fun vodHls() {
        val (a, ms) = open {
            it.putExtra("CUSTOM_STREAM_URL", "https://example.invalid/live/index.m3u8")
            it.putExtra("CUSTOM_STREAM_TITLE", "بث HLS تجريبي")
        }
        report("vod-hls", a, "open=${ms}ms")
        key(a, KeyEvent.KEYCODE_BACK)
    }

    @Test
    fun offline() {
        seed()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val cm = ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
            as android.net.ConnectivityManager
        Shadows.shadowOf(cm).setActiveNetworkInfo(null)
        val i = Intent(ctx, LivePlayerActivity::class.java)
        val a = Robolectric.buildActivity(LivePlayerActivity::class.java, i).setup().get()
        draw(a)
        report("offline", a)
        key(a, KeyEvent.KEYCODE_BACK)
    }

    @Test
    fun youtubeEngine() {
        val e = YouTubeChannelEngine
        val forms = listOf(
            "https://www.youtube.com/playlist?list=PL1234567890abcdef",
            "https://youtu.be/dQw4w9WgXcQ",
            "yt-playlist://PL1234567890abcdef",
            "PL1234567890abcdef"
        )
        forms.forEach { println("AUDIT youtube-detect     $it -> ${e.isYouTubeUrl(it)}") }

        // Does a resolve always answer? A resolve that never calls back leaves the player on
        // an endless "جاري التحميل" spinner.
        val latch = CountDownLatch(1)
        val t0 = System.nanoTime()
        var answered: String? = null
        e.resolve24HourChannel("https://www.youtube.com/playlist?list=PL1234567890abcdef") { slot ->
            answered = if (slot == null) "null" else "slot(episodes=${slot.episodes.size})"
            latch.countDown()
        }
        val ok = latch.await(12, TimeUnit.SECONDS)
        val ms = (System.nanoTime() - t0) / 1_000_000L
        println("AUDIT youtube-resolve    answered=$ok result=$answered in=${ms}ms")
    }
}
