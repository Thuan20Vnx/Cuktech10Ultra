package com.cuktech.ultra.data

import android.content.Context
import android.content.SharedPreferences
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import org.json.JSONArray
import org.json.JSONObject

enum class AppThemeMode(val code: String, val label: String) {
    LIGHT("light", "Sáng"),
    DARK("dark", "Tối"),
    SYSTEM("system", "Hệ thống");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: LIGHT
    }
}

enum class BackgroundPreset(val code: String, val label: String) {
    PURE_WHITE("white", "Thuần trắng"),
    ICE_GLASS("ice", "Kính xanh"),
    SOFT_MINT("mint", "Bạc hà"),
    WARM_SAND("sand", "Kem ấm"),
    LIQUID_GLASS("liquid", "Liquid Glass");

    companion object {
        fun fromCode(code: String?): BackgroundPreset =
            entries.firstOrNull { it.code == code } ?: LIQUID_GLASS
    }
}

data class ChargerProfile(
    val mac: String,
    val did: String = "",
    val tokenHex: String = "",
    val bleKeyHex: String = "",
    val deviceName: String = DEFAULT_DEVICE_NAME,
    val model: String = DEFAULT_MODEL,
    val server: String = DEFAULT_SERVER
) {
    val hasBleAuth: Boolean
        get() = mac.isNotBlank() && tokenHex.length == 24

    fun normalized(): ChargerProfile = copy(
        mac = normalizeMac(mac),
        did = did.trim(),
        tokenHex = normalizeHex(tokenHex),
        bleKeyHex = normalizeHex(bleKeyHex),
        deviceName = deviceName.trim().ifBlank { DEFAULT_DEVICE_NAME },
        model = model.trim().ifBlank { DEFAULT_MODEL },
        server = server.trim().lowercase().ifBlank { DEFAULT_SERVER }
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("mac", mac)
        put("did", did)
        put("tokenHex", tokenHex)
        put("bleKeyHex", bleKeyHex)
        put("deviceName", deviceName)
        put("model", model)
        put("server", server)
    }

    companion object {
        const val DEFAULT_DEVICE_NAME = "Cuktech 10 Ultra"
        const val DEFAULT_MODEL = "njcuk.plug.ad1204"
        const val DEFAULT_SERVER = "cn"

        fun normalizeMac(raw: String): String = raw.trim().uppercase()

        fun normalizeHex(raw: String): String = raw.trim().lowercase().replace(" ", "")

        fun fromJson(obj: JSONObject): ChargerProfile? {
            val mac = normalizeMac(obj.optString("mac"))
            if (mac.isBlank()) return null
            return ChargerProfile(
                mac = mac,
                did = obj.optString("did").trim(),
                tokenHex = normalizeHex(obj.optString("tokenHex")),
                bleKeyHex = normalizeHex(obj.optString("bleKeyHex")),
                deviceName = obj.optString("deviceName", DEFAULT_DEVICE_NAME).trim().ifBlank { DEFAULT_DEVICE_NAME },
                model = obj.optString("model", DEFAULT_MODEL).trim().ifBlank { DEFAULT_MODEL },
                server = obj.optString("server", DEFAULT_SERVER).trim().lowercase().ifBlank { DEFAULT_SERVER }
            )
        }
    }
}

data class SavedDeviceConfig(
    val mac: String = "",
    val did: String = "",
    val tokenHex: String = "",
    val bleKeyHex: String = "",
    val deviceName: String = ChargerProfile.DEFAULT_DEVICE_NAME,
    val model: String = ChargerProfile.DEFAULT_MODEL,
    val server: String = ChargerProfile.DEFAULT_SERVER,
    val chargers: List<ChargerProfile> = emptyList(),
    val userId: String = "",
    val ssecurity: String = "",
    val serviceToken: String = "",
    val autoConnect: Boolean = true,
    val keepBackground: Boolean = true,
    val refreshIntervalSec: Int = 1,
    val fullChargeCutoffEnabled: Boolean = true,
    val widgetGlassOpacity: Float = 0.45f,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val backgroundPreset: BackgroundPreset = BackgroundPreset.LIQUID_GLASS,
    val otaUpdateSource: String = DEFAULT_OTA_SOURCE,
    val otaAutoCheck: Boolean = true,
    val whLimitEnabled: Map<PortId, Boolean> = PortId.entries.associateWith { false },
    val whLimitValues: Map<PortId, Float> = PortId.entries.associateWith { 45f }
) {
    val isConfigured: Boolean
        get() = mac.isNotBlank()

    val hasBleAuth: Boolean
        get() = mac.isNotBlank() && tokenHex.length == 24

    val isMiSignedIn: Boolean
        get() = userId.isNotBlank()

    companion object {
        const val DEFAULT_OTA_SOURCE = "Thuan20Vnx/Cuktech10Ultra"
    }
}

class DevicePrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("cuktech_ultra_prefs", Context.MODE_PRIVATE)

    fun load(): SavedDeviceConfig {
        val whEnabled = PortId.entries.associateWith { port ->
            prefs.getBoolean("wh_enabled_${port.name}", false)
        }
        val whValues = PortId.entries.associateWith { port ->
            prefs.getFloat("wh_limit_${port.name}", 45f)
        }
        val mac = ChargerProfile.normalizeMac(prefs.getString(KEY_MAC, "").orEmpty())
        val did = prefs.getString(KEY_DID, "").orEmpty().trim()
        val tokenHex = ChargerProfile.normalizeHex(prefs.getString(KEY_TOKEN, "").orEmpty())
        val bleKeyHex = ChargerProfile.normalizeHex(prefs.getString(KEY_BLE_KEY, "").orEmpty())
        val deviceName = prefs.getString(KEY_NAME, ChargerProfile.DEFAULT_DEVICE_NAME)
            .orEmpty()
            .trim()
            .ifBlank { ChargerProfile.DEFAULT_DEVICE_NAME }
        val model = prefs.getString(KEY_MODEL, ChargerProfile.DEFAULT_MODEL)
            .orEmpty()
            .trim()
            .ifBlank { ChargerProfile.DEFAULT_MODEL }
        val server = prefs.getString(KEY_SERVER, ChargerProfile.DEFAULT_SERVER)
            .orEmpty()
            .trim()
            .lowercase()
            .ifBlank { ChargerProfile.DEFAULT_SERVER }

        val parsedChargers = parseChargers(prefs.getString(KEY_CHARGERS_JSON, null))
        val chargers = if (parsedChargers.isEmpty() && mac.isNotBlank()) {
            listOf(
                ChargerProfile(
                    mac = mac,
                    did = did,
                    tokenHex = tokenHex,
                    bleKeyHex = bleKeyHex,
                    deviceName = deviceName,
                    model = model,
                    server = server
                )
            )
        } else {
            parsedChargers
        }

        return SavedDeviceConfig(
            mac = mac,
            did = did,
            tokenHex = tokenHex,
            bleKeyHex = bleKeyHex,
            deviceName = deviceName,
            model = model,
            server = server,
            chargers = chargers,
            userId = prefs.getString(KEY_USER_ID, "").orEmpty().trim(),
            ssecurity = prefs.getString(KEY_SSECURITY, "").orEmpty().trim(),
            serviceToken = prefs.getString(KEY_SERVICE_TOKEN, "").orEmpty().trim(),
            autoConnect = prefs.getBoolean("auto_connect", true),
            keepBackground = prefs.getBoolean("keep_background", true),
            refreshIntervalSec = prefs.getInt("refresh_interval_sec", 1),
            fullChargeCutoffEnabled = prefs.getBoolean("full_charge_cutoff", true),
            widgetGlassOpacity = prefs.getFloat("widget_glass_opacity", 0.45f).coerceIn(0f, 1f),
            themeMode = AppThemeMode.fromCode(prefs.getString("theme_mode", "light")),
            backgroundPreset = BackgroundPreset.fromCode(prefs.getString("bg_preset", "liquid")),
            otaUpdateSource = prefs.getString("ota_update_source", SavedDeviceConfig.DEFAULT_OTA_SOURCE)
                .orEmpty()
                .ifBlank { SavedDeviceConfig.DEFAULT_OTA_SOURCE },
            otaAutoCheck = prefs.getBoolean("ota_auto_check", true),
            whLimitEnabled = whEnabled,
            whLimitValues = whValues
        )
    }

    fun saveCredentials(
        mac: String,
        tokenHex: String,
        bleKeyHex: String,
        deviceName: String? = null,
        did: String = "",
        model: String = ChargerProfile.DEFAULT_MODEL,
        server: String = ChargerProfile.DEFAULT_SERVER
    ) {
        val current = load()
        val cleanMac = ChargerProfile.normalizeMac(mac)
        if (cleanMac.isBlank()) {
            prefs.edit()
                .putString(KEY_TOKEN, ChargerProfile.normalizeHex(tokenHex))
                .putString(KEY_BLE_KEY, ChargerProfile.normalizeHex(bleKeyHex))
                .apply()
            return
        }
        val existing = current.chargers.firstOrNull { it.mac.equals(cleanMac, ignoreCase = true) }
        val profile = ChargerProfile(
            mac = cleanMac,
            did = did.trim().ifBlank { existing?.did.orEmpty() },
            tokenHex = ChargerProfile.normalizeHex(tokenHex).ifBlank { existing?.tokenHex.orEmpty() },
            bleKeyHex = ChargerProfile.normalizeHex(bleKeyHex).ifBlank { existing?.bleKeyHex.orEmpty() },
            deviceName = deviceName?.trim()?.takeIf { it.isNotBlank() }
                ?: existing?.deviceName
                ?: current.deviceName,
            model = model.trim().ifBlank { existing?.model ?: ChargerProfile.DEFAULT_MODEL },
            server = server.trim().lowercase().ifBlank { existing?.server ?: current.server }
        )
        upsertCharger(profile, setActive = true)
    }

    fun upsertCharger(profile: ChargerProfile, setActive: Boolean = true) {
        val clean = profile.normalized()
        if (clean.mac.isBlank()) return
        val current = load()
        val updatedList = current.chargers
            .filterNot { it.mac.equals(clean.mac, ignoreCase = true) }
            .toMutableList()
        val existingIdx = current.chargers.indexOfFirst { it.mac.equals(clean.mac, ignoreCase = true) }
        if (existingIdx in 0..updatedList.size) {
            updatedList.add(existingIdx, clean)
        } else {
            updatedList.add(clean)
        }

        prefs.edit().apply {
            putString(KEY_CHARGERS_JSON, encodeChargers(updatedList))
            if (setActive || current.mac.isBlank() || current.mac.equals(clean.mac, ignoreCase = true)) {
                writeActiveFields(this, clean)
            }
            apply()
        }
    }

    fun editCharger(oldMac: String, updated: ChargerProfile) {
        val cleanOld = ChargerProfile.normalizeMac(oldMac)
        val cleanNew = updated.normalized()
        if (cleanNew.mac.isBlank()) return
        val current = load()
        val idx = current.chargers.indexOfFirst { it.mac.equals(cleanOld, ignoreCase = true) }
        val withoutOldAndDup = current.chargers.filterNot {
            it.mac.equals(cleanOld, ignoreCase = true) || it.mac.equals(cleanNew.mac, ignoreCase = true)
        }.toMutableList()
        val insertIdx = if (idx in 0..withoutOldAndDup.size) idx else withoutOldAndDup.size
        withoutOldAndDup.add(insertIdx, cleanNew)

        val wasActive = current.mac.equals(cleanOld, ignoreCase = true) || current.mac.isBlank()
        prefs.edit().apply {
            putString(KEY_CHARGERS_JSON, encodeChargers(withoutOldAndDup))
            if (wasActive) {
                writeActiveFields(this, cleanNew)
            }
            apply()
        }
    }

    fun switchActiveCharger(mac: String): ChargerProfile? {
        val cleanMac = ChargerProfile.normalizeMac(mac)
        val current = load()
        val target = current.chargers.firstOrNull { it.mac.equals(cleanMac, ignoreCase = true) } ?: return null
        prefs.edit().apply {
            writeActiveFields(this, target)
            apply()
        }
        return target
    }

    fun renameCharger(mac: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return
        val cleanMac = ChargerProfile.normalizeMac(mac)
        val current = load()
        val updatedList = current.chargers.map { item ->
            if (item.mac.equals(cleanMac, ignoreCase = true)) item.copy(deviceName = cleanName) else item
        }
        prefs.edit().apply {
            putString(KEY_CHARGERS_JSON, encodeChargers(updatedList))
            if (current.mac.equals(cleanMac, ignoreCase = true) || current.mac.isBlank()) {
                putString(KEY_NAME, cleanName)
            }
            apply()
        }
    }

    fun removeCharger(mac: String) {
        val cleanMac = ChargerProfile.normalizeMac(mac)
        val current = load()
        val remaining = current.chargers.filterNot { it.mac.equals(cleanMac, ignoreCase = true) }
        prefs.edit().apply {
            putString(KEY_CHARGERS_JSON, encodeChargers(remaining))
            if (current.mac.equals(cleanMac, ignoreCase = true)) {
                val next = remaining.firstOrNull()
                if (next != null) {
                    writeActiveFields(this, next)
                } else {
                    clearActiveFields(this)
                }
            }
            apply()
        }
    }

    fun clearAllChargers() {
        prefs.edit().apply {
            putString(KEY_CHARGERS_JSON, "[]")
            clearActiveFields(this)
            apply()
        }
    }

    fun saveMiSession(userId: String, ssecurity: String, serviceToken: String, server: String) {
        prefs.edit()
            .putString(KEY_USER_ID, userId.trim())
            .putString(KEY_SSECURITY, ssecurity.trim())
            .putString(KEY_SERVICE_TOKEN, serviceToken.trim())
            .putString(KEY_SERVER, server.trim().lowercase().ifBlank { ChargerProfile.DEFAULT_SERVER })
            .apply()
    }

    fun clearMiSession() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_SSECURITY)
            .remove(KEY_SERVICE_TOKEN)
            .apply()
    }

    fun setDeviceName(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val current = load()
        if (current.mac.isNotBlank()) {
            renameCharger(current.mac, clean)
        } else {
            prefs.edit().putString(KEY_NAME, clean).apply()
        }
    }

    fun setAutoConnect(enabled: Boolean) {
        prefs.edit().putBoolean("auto_connect", enabled).apply()
    }

    fun setKeepBackground(enabled: Boolean) {
        prefs.edit().putBoolean("keep_background", enabled).apply()
    }

    fun setRefreshIntervalSec(seconds: Int) {
        prefs.edit().putInt("refresh_interval_sec", seconds).apply()
    }

    fun setFullChargeCutoff(enabled: Boolean) {
        prefs.edit().putBoolean("full_charge_cutoff", enabled).apply()
    }

    fun setWidgetGlassOpacity(opacity: Float) {
        prefs.edit().putFloat("widget_glass_opacity", opacity.coerceIn(0f, 1f)).apply()
    }

    fun getWidgetGlassOpacity(): Float =
        prefs.getFloat("widget_glass_opacity", 0.45f).coerceIn(0f, 1f)

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.code).apply()
    }

    fun setBackgroundPreset(preset: BackgroundPreset) {
        prefs.edit().putString("bg_preset", preset.code).apply()
    }

    fun setOtaConfig(source: String, autoCheck: Boolean) {
        prefs.edit()
            .putString("ota_update_source", source.trim().ifBlank { SavedDeviceConfig.DEFAULT_OTA_SOURCE })
            .putBoolean("ota_auto_check", autoCheck)
            .apply()
    }

    fun setWhLimit(port: PortId, enabled: Boolean, limitWh: Float) {
        prefs.edit()
            .putBoolean("wh_enabled_${port.name}", enabled)
            .putFloat("wh_limit_${port.name}", limitWh)
            .apply()
    }

    private fun writeActiveFields(editor: SharedPreferences.Editor, profile: ChargerProfile) {
        editor
            .putString(KEY_MAC, profile.mac)
            .putString(KEY_DID, profile.did)
            .putString(KEY_TOKEN, profile.tokenHex)
            .putString(KEY_BLE_KEY, profile.bleKeyHex)
            .putString(KEY_NAME, profile.deviceName)
            .putString(KEY_MODEL, profile.model)
            .putString(KEY_SERVER, profile.server)
    }

    private fun clearActiveFields(editor: SharedPreferences.Editor) {
        editor
            .putString(KEY_MAC, "")
            .putString(KEY_DID, "")
            .putString(KEY_TOKEN, "")
            .putString(KEY_BLE_KEY, "")
            .putString(KEY_NAME, ChargerProfile.DEFAULT_DEVICE_NAME)
            .putString(KEY_MODEL, ChargerProfile.DEFAULT_MODEL)
    }

    private fun encodeChargers(list: List<ChargerProfile>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        return arr.toString()
    }

    private fun parseChargers(raw: String?): List<ChargerProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    ChargerProfile.fromJson(obj)?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_MAC = "mac"
        private const val KEY_DID = "did"
        private const val KEY_TOKEN = "token_hex"
        private const val KEY_BLE_KEY = "ble_key_hex"
        private const val KEY_NAME = "device_name"
        private const val KEY_MODEL = "model"
        private const val KEY_SERVER = "server"
        private const val KEY_CHARGERS_JSON = "chargers_json"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_SSECURITY = "ssecurity"
        private const val KEY_SERVICE_TOKEN = "service_token"
    }
}
