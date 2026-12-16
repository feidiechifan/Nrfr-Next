package com.github.nrfr

import android.app.Application
import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.*
import org.json.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private val stable = Regex("""(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})""")
internal data class Version(val major: Int, val minor: Int, val patch: Int) : Comparable<Version> {
    override fun compareTo(other: Version) = compareValuesBy(this, other, Version::major, Version::minor, Version::patch)
}
internal fun versionKey(value: String): Version? = stable.matchEntire(value)?.destructured?.let { (a,b,c) ->
    Version(a.toInt(), b.toInt(), c.toInt())
}

internal data class Release(val version: String, val notes: String, val project: String)

// The generator mirrors the manifest in the release body for a single API request.
internal fun candidate(row: JSONObject): Release? {
    if (row.opt("draft") != false || row.opt("prerelease") != false) return null
    val body = row.getString("body")
    val marker = "<!-- nrfr-manifest "
    val m = JSONObject(body.substringAfter(marker, "").substringBefore(" -->", ""))
    val result = fromManifest(m, body.substringBefore(marker).trim()) ?: return null
    if (row.optString("tag_name") != "v"+result.project) return null
    val assets = row.getJSONArray("assets")
    val names = (0 until assets.length()).map { assets.getJSONObject(it).getString("name") }
    if ("release-manifest.json" !in names || "Nrfr-Next-Android-${result.version}.apk" !in names) return null
    return result
}

private fun fromManifest(m: JSONObject, notes: String): Release? {
    val project = m.getString("release")
    val android = m.getString("android")
    val desktop = versionKey(m.getString("desktop")) ?: return null
    if (m.opt("bundledAndroid") != android ||
        (m.opt("versionCode") as? Int ?: 0) <= 0 ||
        maxOf(versionKey(android) ?: return null, desktop) > (versionKey(project) ?: return null)) return null
    val name = "Nrfr-Next-Android-$android.apk"
    val hash = m.getJSONObject("files").getString(name)
    if (!Regex("[a-f0-9]{64}").matches(hash)) return null
    return Release(android, notes, project)
}

internal class UpdateCache(private val prefs: SharedPreferences) {
    var automatic: Boolean
        get() = prefs.getBoolean("automatic", true)
        set(value) { prefs.edit().putBoolean("automatic", value).apply() }

    fun load(): Release? = prefs.getString("version", null)?.takeIf { versionKey(it) != null }?.let {
        val project = prefs.getString("project", null) ?: return null
        if (versionKey(project) == null) return null
        Release(it, prefs.getString("notes", "").orEmpty(), project)
    }
    fun save(release: Release) = prefs.edit().putString("project", release.project).putString("version", release.version)
        .putString("notes", release.notes).apply()

}

// Shared for the lifetime of the UI process. Only dialog visibility belongs to the Activity.
internal class UpdateSession(private val cache: UpdateCache, private val fetch: () -> Release) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var started = false
    var automatic by mutableStateOf(cache.automatic)
        private set

    fun changeAutomatic(enabled: Boolean) {
        cache.automatic = enabled
        automatic = enabled
    }

    var latest by mutableStateOf(cache.load())
        private set
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    fun check(manual: Boolean) {
        if (busy || (started && !manual)) return
        started = true
        if (!manual && !automatic) return
        busy = true
        failed = false
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { fetch() }
                val previous = latest
                val valid = if (result.notes.isEmpty() && previous?.project == result.project &&
                    previous.version == result.version) result.copy(notes = previous.notes) else result
                cache.save(valid)
                latest = valid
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

class Updates internal constructor(app: Application, private val session: UpdateSession) : AndroidViewModel(app) {
    companion object {
        private fun repository(app: Application) =
            app.resources.openRawResource(R.raw.repository).bufferedReader().use { it.readText().trim() }
        private var shared: UpdateSession? = null
        private fun processSession(app: Application): UpdateSession {
            val repo = repository(app)
            return shared ?: UpdateSession(UpdateCache(app.getSharedPreferences("updates.$repo".replace("/", "_"), 0))) {
                fetchRelease(repo)
            }.also { shared = it }
        }
    }
    constructor(app: Application) : this(app, processSession(app))
    val repo = repository(app)
    internal val latest get() = session.latest
    val available get() = versionKey(latest?.version.orEmpty())?.let { it > versionKey(BuildConfig.VERSION_NAME)!! } == true
    var automatic: Boolean
        get() = session.automatic
        set(value) = session.changeAutomatic(value)
    val busy get() = session.busy
    val failed get() = session.failed
    var open by mutableStateOf(false)
    init { check() }

    fun check(manual: Boolean = false) {
        if (manual) open = true
        session.check(manual)
    }
}

internal fun fetchRelease(repo: String, request: (String) -> Pair<Int,String> = ::github): Release {
    val (status, body) = request("https://api.github.com/repos/$repo/releases/latest")
    if (status == 403 || status == 429) {
        val (code, raw) = request("https://github.com/$repo/releases/latest/download/release-manifest.json")
        require(code == 200)
        return requireNotNull(fromManifest(JSONObject(raw), ""))
    }
    require(status == 200)
    return requireNotNull(candidate(JSONObject(body)))
}

private fun github(source: String): Pair<Int,String> {
    var url = URL(source)
    repeat(5) {
        require(url.protocol == "https" && url.userInfo == null && url.port in listOf(-1,443) &&
            url.host in setOf("api.github.com","github.com","release-assets.githubusercontent.com","objects.githubusercontent.com"))
        val conn = url.openConnection() as HttpsURLConnection
        try {
            conn.connectTimeout = 7000
            conn.readTimeout = 10000
            conn.instanceFollowRedirects = false
            conn.setRequestProperty("User-Agent", "Nrfr-Next-Android")
            when (val code = conn.responseCode) {
                301, 302, 303, 307, 308 -> url = URL(url, requireNotNull(conn.getHeaderField("Location")))
                200 -> return code to conn.inputStream.bufferedReader().use { it.readText() }
                else -> return code to ""
            }
        } finally { conn.disconnect() }
    }
    error("Too many redirects")
}
