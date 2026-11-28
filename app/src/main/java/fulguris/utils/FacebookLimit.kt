package fulguris.utils

import android.content.Context
import android.net.Uri
import fulguris.app
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Daily time limit for Facebook: 20 minutes a day, the count starts again at midnight.
 * Time is counted only while a Facebook page is on screen.
 * The used time is kept in the app's own small settings file.
 */
object FacebookLimit {

    /** Daily time allowed, in seconds. */
    private const val LIMIT_SECONDS = 20 * 60

    /** The one warning is shown when this much time is used (5 minutes left). */
    private const val WARN_SECONDS = 15 * 60

    private const val PREFS_NAME = "facebook_limit"

    private fun prefs() = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun today(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    private fun usedToday(): Int {
        val p = prefs()
        return if (p.getString("day", "") == today()) p.getInt("secs", 0) else 0
    }

    /** True when this address belongs to Facebook. */
    fun isFacebook(url: String?): Boolean {
        if (url.isNullOrEmpty()) return false
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        val host = try {
            Uri.parse(url).host?.lowercase()
        } catch (e: Exception) {
            null
        } ?: return false
        return host == "facebook.com" || host.endsWith(".facebook.com")
            || host == "fb.com" || host.endsWith(".fb.com")
    }

    /** True when this is a Facebook address and today's time is already used up. */
    fun isLocked(url: String?): Boolean = isFacebook(url) && usedToday() >= LIMIT_SECONDS

    /**
     * Adds one second of use.
     * Returns 0 for nothing special, 1 when the warning should be shown now,
     * 2 when the time is used up now.
     */
    fun addSecond(): Int {
        val p = prefs()
        val day = today()
        var secs = if (p.getString("day", "") == day) p.getInt("secs", 0) else 0
        val warned = p.getString("warnedDay", "") == day
        if (secs < LIMIT_SECONDS) secs++
        val editor = p.edit().putString("day", day).putInt("secs", secs)
        var result = 0
        if (secs >= LIMIT_SECONDS) {
            result = 2
        } else if (secs >= WARN_SECONDS && !warned) {
            editor.putString("warnedDay", day)
            result = 1
        }
        editor.apply()
        return result
    }

    /** The page we show instead of Facebook when the time is used up. */
    fun lockedPageHtml(): String = "<html><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
        "<style>body{margin:0;background:#12151C;color:#E5E7EB;font-family:sans-serif;display:flex;align-items:center;justify-content:center;height:100vh;text-align:center}" +
        "h1{font-size:20px;margin:0 0 8px}p{margin:0;color:#9CA3AF;font-size:14px}</style></head>" +
        "<body><div><h1>Time is up</h1><p>Facebook is limited to 20 minutes a day. It opens again tomorrow.</p></div></body></html>"
}
