package com.github.nrfr.manager

import android.content.Context
import android.os.PersistableBundle
import android.os.ServiceManager
import android.telephony.CarrierConfigManager as Keys
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.android.internal.telephony.ICarrierConfigLoader
import com.github.nrfr.model.SimCardInfo
import org.json.JSONArray
import org.json.JSONObject
import rikka.shizuku.ShizukuBinderWrapper

enum class PermissionMode { Shizuku, Root }

class CarrierConfigManager(private val context: Context, private val mode: PermissionMode) {
    private fun execute(request: JSONObject): JSONObject {
        request.put("package", context.packageName)
        return when (mode) {
            PermissionMode.Root -> RootClient.execute(context.applicationInfo.sourceDir, request)
            PermissionMode.Shizuku -> CarrierOperations.execute(request, ::ShizukuBinderWrapper)
        }
    }

    private fun subscriptions() = (0..1).mapNotNull { slot ->
        SubscriptionManager.getSubId(slot)?.firstOrNull()?.takeIf {
            if (android.os.Build.VERSION.SDK_INT >= 29) SubscriptionManager.isValidSubscriptionId(it)
            else it >= 0
        }?.let { slot + 1 to it }
    }

    fun sameSubscriptions(cards: List<SimCardInfo>) =
        subscriptions() == cards.map { it.slot to it.subId }

    fun getSimCards(): List<SimCardInfo> {
        val subscriptions = subscriptions()
        val configs = execute(JSONObject().put("read", JSONArray(subscriptions.map { it.second })))
        val phone = context.getSystemService(TelephonyManager::class.java)
        return subscriptions.map { (slot, id) ->
            val name = try {
                phone?.createForSubscriptionId(id)?.networkOperatorName.orEmpty()
            } catch (_: SecurityException) {
                phone?.networkOperatorName.orEmpty()
            }
            val config = configs.getJSONObject(id.toString())
            SimCardInfo(slot, id, name, config.keys().asSequence().associateWith { config.getString(it) })
        }
    }

    fun setCarrierConfig(subId: Int, countryCode: String?, carrierName: String?) {
        execute(JSONObject().put("set", subId).put("country", countryCode).put("carrier", carrierName))
    }

    fun resetCarrierConfig(subId: Int) {
        execute(JSONObject().put("reset", subId))
    }
}

// Both processes use the platform AIDL stub. Only Shizuku wraps the service binder.
internal object CarrierOperations {
    fun execute(request: JSONObject, wrap: (android.os.IBinder) -> android.os.IBinder): JSONObject {
        val binder = checkNotNull(ServiceManager.getService(Context.CARRIER_CONFIG_SERVICE)) {
            "系统运营商配置服务不可用"
        }
        val loader = ICarrierConfigLoader.Stub.asInterface(wrap(binder))
        val result = JSONObject()
        when {
            request.has("read") -> {
                val ids = request.getJSONArray("read")
                for (i in 0 until ids.length()) {
                    val id = ids.getInt(i)
                    val config = checkNotNull(loader.getConfigForSubId(id, request.getString("package"))) {
                        "无法读取订阅 $id 的配置"
                    }
                    val values = JSONObject()
                    config.getString(Keys.KEY_SIM_COUNTRY_ISO_OVERRIDE_STRING)
                        ?.takeIf { it.isNotEmpty() }?.let { values.put("国家码", it) }
                    if (config.getBoolean(Keys.KEY_CARRIER_NAME_OVERRIDE_BOOL, false)) {
                        values.put("运营商名称", config.getString(Keys.KEY_CARRIER_NAME_STRING))
                    }
                    result.put(id.toString(), values)
                }
            }
            request.has("set") -> {
                val country = request.optString("country")
                val carrier = request.optString("carrier")
                require(country.length == 2 || carrier.isNotEmpty()) { "请填写国家码或运营商名称" }
                val bundle = PersistableBundle()
                if (country.length == 2) {
                    bundle.putString(Keys.KEY_SIM_COUNTRY_ISO_OVERRIDE_STRING, country.lowercase())
                }
                if (carrier.isNotEmpty()) {
                    bundle.putBoolean(Keys.KEY_CARRIER_NAME_OVERRIDE_BOOL, true)
                    bundle.putString(Keys.KEY_CARRIER_NAME_STRING, carrier)
                }
                loader.overrideConfig(request.getInt("set"), bundle, true)
            }
            request.has("reset") -> {
                val id = request.getInt("reset")
                loader.overrideConfig(id, null, true)
                // ColorOS 15 can reload the old disk cache after a null reset.
                // Empty bundles are skipped by the cache writer. Persist a marker
                // with no telephony keys, then clear it from the live config.
                if (android.os.Build.VERSION.SDK_INT == 35 &&
                    android.os.Build.MANUFACTURER.equals("OnePlus", ignoreCase = true)
                ) {
                    val marker = PersistableBundle().apply {
                        putBoolean("com.github.nrfr.reset", true)
                    }
                    loader.overrideConfig(id, marker, true)
                    loader.overrideConfig(id, null, true)
                }
            }
            else -> error("未知操作")
        }
        return result
    }
}
