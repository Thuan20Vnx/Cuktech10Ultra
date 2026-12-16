package com.cuktech.ultra.cloud

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.cuktech.ultra.crypto.MiotCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.CookieHandler
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.random.Random

data class QrSession(
    val qrBitmap: Bitmap,
    val longPollingUrl: String,
    val loginUrl: String,
    val timeoutSec: Int
)

data class XiaomiDeviceCredential(
    val did: String,
    val mac: String,
    val tokenHex: String,
    val bleKeyHex: String,
    val name: String,
    val model: String
) {
    val isCuktech10Ultra: Boolean
        get() {
            val m = model.lowercase()
            val n = name.lowercase()
            return m.contains("ad1204") || m.contains("njcuk") || n.contains("cuktech") || n.contains("10 ultra")
        }
}

data class XiaomiLoginResult(
    val userId: String,
    val ssecurity: String,
    val serviceToken: String,
    val server: String,
    val devices: List<XiaomiDeviceCredential>
)

/**
 * Lightweight zero-dependency Xiaomi Cloud QR login client.
 * Supports China ("cn", default for AD1204U) and Vietnam / Global ("sg").
 * Fetches MAC, 12-byte Device Token, and 16-byte BLE Bind Key over HTTPS.
 */
class XiaomiQrCloudClient {

    private val cookieManager = CookieManager(null, CookiePolicy.ACCEPT_ALL)
    private val agent = generateAgent()

    private var userId: String? = null
    private var ssecurity: String? = null
    private var location: String? = null
    private var serviceToken: String? = null

    init {
        CookieHandler.setDefault(cookieManager)
    }

    fun restoreSession(uid: String, ssec: String, stoken: String) {
        userId = uid
        ssecurity = ssec
        serviceToken = stoken
    }

    suspend fun startQrLogin(): QrSession = withContext(Dispatchers.IO) {
        val ts = System.currentTimeMillis()
        val url = "https://account.xiaomi.com/longPolling/loginUrl" +
            "?_qrsize=480" +
            "&qs=%253Fsid%253Dxiaomiio%2526_json%253Dtrue" +
            "&callback=${URLEncoder.encode("https://sts.api.io.mi.com/sts", "UTF-8")}" +
            "&_hasLogo=false" +
            "&sid=xiaomiio" +
            "&serviceParam=" +
            "&_locale=vi_VN" +
            "&_dc=$ts"

        val body = httpGetText(url)
        val json = parseXiaomiJson(body)
        val qrImageUrl = json.optString("qr")
        val lpUrl = json.optString("lp")
        val loginUrl = json.optString("loginUrl")
        val timeoutSec = json.optInt("timeout", 300)

        require(qrImageUrl.isNotBlank() && lpUrl.isNotBlank()) {
            "Máy chủ Xiaomi không trả về mã QR"
        }

        val qrBytes = httpGetBytes(qrImageUrl)
        val bmp = BitmapFactory.decodeByteArray(qrBytes, 0, qrBytes.size)
            ?: error("Không giải mã được ảnh QR")

        QrSession(
            qrBitmap = bmp,
            longPollingUrl = lpUrl,
            loginUrl = loginUrl,
            timeoutSec = timeoutSec
        )
    }

    /**
     * Polls Xiaomi's long-polling endpoint until user confirms on Mi Home app.
     * Then fetches serviceToken and all devices + BLE beacon keys for the chosen server.
     */
    suspend fun awaitQrAndFetchDevices(
        longPollingUrl: String,
        timeoutSec: Int,
        server: String = "cn"
    ): XiaomiLoginResult = withContext(Dispatchers.IO) {
        val deadline = System.currentTimeMillis() + timeoutSec * 1000L
        while (System.currentTimeMillis() < deadline) {
            val conn = (URL(longPollingUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 10000
                setRequestProperty("User-Agent", agent)
            }
            try {
                val code = conn.responseCode
                if (code == 200) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = parseXiaomiJson(text)
                    userId = json.optString("userId")
                    ssecurity = json.optString("ssecurity")
                    location = json.optString("location")
                    if (!ssecurity.isNullOrBlank() && !location.isNullOrBlank()) {
                        break
                    }
                }
            } catch (_: java.net.SocketTimeoutException) {
                // Expected while waiting for scan
            } finally {
                conn.disconnect()
            }
            delay(500)
        }

        val loc = location ?: error("Mã QR đã hết hạn hoặc chưa xác nhận")
        val uid = userId?.takeIf { it.isNotBlank() } ?: error("Không nhận được userId từ Xiaomi")
        val ssec = ssecurity?.takeIf { it.isNotBlank() } ?: error("Không nhận được khóa ssecurity từ Xiaomi")

        // Follow one-time location URL to capture serviceToken cookie
        val locConn = (URL(loc).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 12000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", agent)
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        try {
            locConn.responseCode
            locConn.inputStream?.bufferedReader()?.use { it.readText() }
        } finally {
            locConn.disconnect()
        }

        val tokenCookie = cookieManager.cookieStore.cookies
            .firstOrNull { it.name == "serviceToken" }?.value
        require(!tokenCookie.isNullOrBlank()) { "Không lấy được serviceToken từ Xiaomi" }
        serviceToken = tokenCookie

        val cleanServer = server.trim().lowercase().ifBlank { "cn" }
        val devices = fetchDevices(cleanServer)
        XiaomiLoginResult(
            userId = uid,
            ssecurity = ssec,
            serviceToken = tokenCookie,
            server = cleanServer,
            devices = devices
        )
    }

    suspend fun fetchDevicesAsync(server: String): List<XiaomiDeviceCredential> =
        withContext(Dispatchers.IO) { fetchDevices(server) }

    fun fetchDevices(server: String): List<XiaomiDeviceCredential> {
        val cleanServer = server.trim().lowercase().ifBlank { "cn" }
        val baseUrl = serverBaseUrl(cleanServer)
        val homes = apiCall(
            "$baseUrl/v2/homeroom/gethome",
            mapOf("data" to """{"fg":true,"fetch_share":true,"fetch_share_dev":true,"limit":300,"app_ver":7}""")
        ) ?: error("Không gọi được danh sách nhà Xiaomi (${cleanServer.uppercase()})")

        if (homes.optInt("code", -1) != 0) {
            error("Xiaomi gethome lỗi code=${homes.optInt("code")}")
        }

        val homelist = homes.optJSONObject("result")?.optJSONArray("homelist") ?: return emptyList()
        val found = mutableListOf<XiaomiDeviceCredential>()
        val seenKeys = mutableSetOf<String>()

        for (i in 0 until homelist.length()) {
            val home = homelist.getJSONObject(i)
            val homeId = home.optLong("id")
            val ownerId = home.optLong("uid", userId?.toLongOrNull() ?: 0L)

            val payload = JSONObject().apply {
                put("home_owner", ownerId)
                put("home_id", homeId)
                put("limit", 200)
                put("get_split_device", true)
                put("support_smart_home", true)
            }.toString()

            val devResp = apiCall("$baseUrl/v2/home/home_device_list", mapOf("data" to payload)) ?: continue
            if (devResp.optInt("code", -1) != 0) continue

            val resultObj = devResp.optJSONObject("result") ?: continue
            val arr = resultObj.optJSONArray("device_info")
                ?: resultObj.optJSONArray("list")
                ?: continue

            for (j in 0 until arr.length()) {
                val dev = arr.getJSONObject(j)
                val token = dev.optString("token", "")
                val mac = dev.optString("mac", "").trim().uppercase()
                val did = dev.optString("did", "").trim()
                val name = dev.optString("name", "")
                val model = dev.optString("model", "")
                val dedupKey = did.ifBlank { mac }
                if (token.isNotBlank() && mac.isNotBlank() && seenKeys.add(dedupKey)) {
                    val bleKey = if (did.isNotBlank()) fetchBeaconKey(baseUrl, did) else ""
                    found += XiaomiDeviceCredential(
                        did = did,
                        mac = mac,
                        tokenHex = token.lowercase(),
                        bleKeyHex = bleKey.lowercase(),
                        name = name,
                        model = model
                    )
                }
            }
        }

        return found.sortedByDescending { it.isCuktech10Ultra }
    }

    private fun serverBaseUrl(server: String): String {
        val s = server.trim().lowercase()
        return if (s == "cn" || s.isBlank()) {
            "https://api.io.mi.com/app"
        } else {
            "https://$s.api.io.mi.com/app"
        }
    }

    private fun fetchBeaconKey(baseUrl: String, did: String): String {
        val payload = JSONObject().apply {
            put("did", did)
            put("pdid", 1)
        }.toString()
        val resp = apiCall("$baseUrl/v2/device/blt_get_beaconkey", mapOf("data" to payload)) ?: return ""
        if (resp.optInt("code", -1) != 0) return ""
        val res = resp.optJSONObject("result") ?: return ""
        return res.optString("beaconkey").ifBlank { res.optString("key", "") }
    }

    private fun apiCall(url: String, params: Map<String, String>): JSONObject? {
        val ssec = ssecurity ?: return null
        val uid = userId ?: return null
        val stoken = serviceToken ?: return null

        val nonce = generateNonce(System.currentTimeMillis())
        val signedNonce = signedNonce(ssec, nonce)

        val encParams = LinkedHashMap<String, String>(params)
        encParams["rc4_hash__"] = generateEncSignature(url, "POST", signedNonce, encParams)
        for ((k, v) in encParams.toMap()) {
            encParams[k] = encryptRc4Base64(signedNonce, v)
        }
        encParams["signature"] = generateEncSignature(url, "POST", signedNonce, encParams)
        encParams["ssecurity"] = ssec
        encParams["_nonce"] = nonce

        val query = encParams.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val fullUrl = "$url?$query"
        val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 6000
            readTimeout = 15000
            doOutput = true
            setRequestProperty("Accept-Encoding", "identity")
            setRequestProperty("User-Agent", agent)
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("x-xiaomi-protocal-flag-cli", "PROTOCAL-HTTP2")
            setRequestProperty("MIOT-ENCRYPT-ALGORITHM", "ENCRYPT-RC4")
            setRequestProperty(
                "Cookie",
                "userId=$uid; yetAnotherServiceToken=$stoken; serviceToken=$stoken; " +
                    "locale=vi_VN; timezone=GMT+07:00; channel=MI_APP_STORE"
            )
        }

        return try {
            conn.outputStream.use { it.write(ByteArray(0)) }
            if (conn.responseCode == 200) {
                val rawResp = conn.inputStream.bufferedReader().use { it.readText() }
                val decKey = signedNonce(ssec, nonce)
                val decBytes = MiotCrypto.rc4Drop1024(
                    Base64.decode(decKey, Base64.DEFAULT),
                    Base64.decode(rawResp, Base64.DEFAULT)
                )
                JSONObject(String(decBytes, StandardCharsets.UTF_8))
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGetText(url: String): String {
        val bytes = httpGetBytes(url)
        return String(bytes, StandardCharsets.UTF_8)
    }

    private fun httpGetBytes(url: String): ByteArray {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 12000
            setRequestProperty("User-Agent", agent)
        }
        return try {
            val input = conn.inputStream
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } finally {
            conn.disconnect()
        }
    }

    private fun parseXiaomiJson(text: String): JSONObject {
        val clean = text.replace("&&&START&&&", "").trim()
        return JSONObject(clean)
    }

    private fun generateNonce(millis: Long): String {
        val randomBytes = ByteArray(8)
        SecureRandom().nextBytes(randomBytes)
        val minute = millis / 60000L
        val timeBytes = byteArrayOf(
            ((minute ushr 24) and 0xFF).toByte(),
            ((minute ushr 16) and 0xFF).toByte(),
            ((minute ushr 8) and 0xFF).toByte(),
            (minute and 0xFF).toByte()
        )
        return Base64.encodeToString(randomBytes + timeBytes, Base64.NO_WRAP)
    }

    private fun signedNonce(ssecurityB64: String, nonceB64: String): String {
        val combined = Base64.decode(ssecurityB64, Base64.DEFAULT) + Base64.decode(nonceB64, Base64.DEFAULT)
        val digest = MessageDigest.getInstance("SHA-256").digest(combined)
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    private fun encryptRc4Base64(keyB64: String, payload: String): String {
        val key = Base64.decode(keyB64, Base64.DEFAULT)
        val enc = MiotCrypto.rc4Drop1024(key, payload.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(enc, Base64.NO_WRAP)
    }

    private fun generateEncSignature(
        url: String,
        method: String,
        signedNonce: String,
        params: Map<String, String>
    ): String {
        val path = url.substringAfter("com").replace("/app/", "/")
        val parts = mutableListOf(method.uppercase(), path)
        for ((k, v) in params) {
            parts.add("$k=$v")
        }
        parts.add(signedNonce)
        val sigStr = parts.joinToString("&")
        val sha1 = MessageDigest.getInstance("SHA-1").digest(sigStr.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(sha1, Base64.NO_WRAP)
    }

    private fun generateAgent(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val r1 = (1..11).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        val r2 = (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "Android-7.1.1-1.0.0-ONEPLUS A3010-136-$r1 MIIO/$r2"
    }
}
