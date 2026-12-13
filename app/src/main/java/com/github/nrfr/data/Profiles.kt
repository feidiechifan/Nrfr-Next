package com.github.nrfr.data

import android.content.Context
import com.github.nrfr.model.SimCardInfo
import org.json.JSONArray
import org.json.JSONObject

data class Profile(val country: String, val carrier: String, val pinned: Boolean = false) {
    val valid get() = (country.isEmpty() || country.matches(Regex("[A-Z]{2}"))) &&
        (carrier.isEmpty() || carrier.isNotBlank()) && (country.isNotEmpty() || carrier.isNotEmpty())
    val label get() = listOf(country, carrier).filter(String::isNotEmpty).joinToString(" · ")

    fun matches(card: SimCardInfo) =
        (country.isEmpty() || country.equals(card.currentConfig["国家码"], true)) &&
        (carrier.isEmpty() || carrier == card.currentConfig["运营商名称"])

    companion object {
        fun from(card: SimCardInfo) = Profile(
            card.currentConfig["国家码"].orEmpty().uppercase(),
            card.currentConfig["运营商名称"].orEmpty()
        )
    }
}

// A slot owns the list. Subscription IDs are resolved again before every write.
class Profiles(context: Context) {
    private val prefs = context.getSharedPreferences("profiles_v1", Context.MODE_PRIVATE)

    private fun decode(value: JSONObject) = Profile(value.optString("country"), value.optString("carrier"), value.optBoolean("pinned"))
    private fun encode(value: Profile) = JSONObject().put("country", value.country).put("carrier", value.carrier).put("pinned", value.pinned)

    fun list(slot: Int): List<Profile> {
        val array = JSONArray(prefs.getString("list_$slot", "[]"))
        return List(array.length()) { decode(array.getJSONObject(it)) }
    }

    fun save(slot: Int, items: List<Profile>) {
        prefs.edit().putString("list_$slot", JSONArray(items.map(::encode)).toString()).apply()
    }

    fun recent(slot: Int) = prefs.getString("recent_$slot", null)?.let { decode(JSONObject(it)) }

    fun record(slot: Int, profile: Profile) {
        prefs.edit().putString("recent_$slot", encode(profile).toString()).apply()
    }
}
