package com.github.nrfr

import android.app.Application
import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private val stable = Regex("""(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})""")
internal data class Version(val major: Int, val minor: Int, val patch: Int) : Comparable<Version> {
    override fun compareTo(other: Version) = compareValuesBy(this, other, Version::major, Version::minor, Version::patch)
}
internal fun versionKey(value: String): Version? = stable.matchEntire(value)?.destructured?.let { (a,b,c) ->
    Version(a.toInt(), b.toInt(), c.toInt())
}

internal data class Release(val version: String, val notes: String)

internal fun androidRelease(rows: JSONArray): Release? = (0 until rows.length()).mapNotNull { index ->
    val row = rows.optJSONObject(index) ?: return@mapNotNull null
    if (row.optBoolean("draft", true) || row.optBoolean("prerelease", true)) return@mapNotNull null
    val tag = row.optString("tag_name")
    val version = tag.removePrefix("android-v")
    if (tag == version || versionKey(version) == null) return@mapNotNull null
    val assets = row.optJSONArray("assets") ?: return@mapNotNull null
    if ((0 until assets.length()).none {
        assets.optJSONObject(it)?.optString("name") == "Nrfr-Next-Android-$version.apk"
    }) return@mapNotNull null
    Release(version, if (row.isNull("body")) "" else row.optString("body"))
}.maxByOrNull { versionKey(it.version)!! }

internal class UpdateCache(private val prefs: SharedPreferences) {
    fun due(now: Long) = now - prefs.getLong("checked", 0) !in 0L until 21_600_000L
    fun start(now: Long) = prefs.edit().putLong("checked", now).apply()
    fun load() = prefs.getString("version", null)?.takeIf { versionKey(it) != null }?.let {
        Release(it, prefs.getString("notes", "").orEmpty())
    }
    fun save(release: Release?) = prefs.edit().putString("version", release?.version)
        .putString("notes", release?.notes).apply()
    fun unseen(version: String) = !prefs.getBoolean("seen.$version", false)
    fun seen(version: String) = prefs.edit().putBoolean("seen.$version", true).apply()
}

class Updates(app: Application) : AndroidViewModel(app) {
    val repo = app.resources.openRawResource(R.raw.repository).bufferedReader().use { it.readText().trim() }
    private val cache = UpdateCache(app.getSharedPreferences("updates.$repo".replace("/", "_"), 0))
    internal var latest by mutableStateOf(cache.load())
        private set
    val available get() = versionKey(latest?.version.orEmpty())?.let { it > versionKey(BuildConfig.VERSION_NAME)!! } == true
    var open by mutableStateOf(false)
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    init {
        if (cache.due(System.currentTimeMillis())) check()
        else if (available && cache.unseen(latest!!.version)) open = true
    }

    fun displayed() {
        if (available) cache.seen(latest!!.version)
    }

    fun check(manual: Boolean = false) {
        if (manual) open = true
        if (busy) return
        busy = true
        failed = false
        cache.start(System.currentTimeMillis())
        viewModelScope.launch {
            try {
                latest = withContext(Dispatchers.IO) {
                    val conn = URL("https://api.github.com/repos/$repo/releases?per_page=100")
                        .openConnection() as HttpsURLConnection
                    try {
                        conn.connectTimeout = 5000
                        conn.readTimeout = 7000
                        conn.instanceFollowRedirects = false
                        conn.setRequestProperty("User-Agent", "Nrfr-Next-Android")
                        require(conn.responseCode == 200)
                        conn.inputStream.bufferedReader().use { androidRelease(JSONArray(it.readText())) }
                    } finally {
                        conn.disconnect()
                    }
                }
                cache.save(latest)
                if (!manual && available && cache.unseen(latest!!.version)) open = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            } finally {
                busy = false
            }
        }
    }
}
