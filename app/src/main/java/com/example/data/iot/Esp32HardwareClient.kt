package com.example.data.iot

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class Esp32Telemetry(
    val deviceId: String,
    val batteryLevel: Int,
    val temperatureC: Float,
    val status: String,
    val compartment1Open: Boolean = false,
    val compartment2Open: Boolean = false,
    val compartment3Open: Boolean = false,
    val compartment4Open: Boolean = false
)

class Esp32HardwareClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .writeTimeout(3, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Executes real HTTP GET /api/status against physical ESP32
     */
    suspend fun queryDeviceTelemetry(hostUrl: String): Result<Esp32Telemetry> = withContext(Dispatchers.IO) {
        val sanitizedUrl = sanitizeUrl(hostUrl)
        try {
            val request = Request.Builder()
                .url("$sanitizedUrl/api/status")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string() ?: "{}"
                    val json = JSONObject(bodyString)
                    val telemetry = Esp32Telemetry(
                        deviceId = json.optString("device_id", "MEDIBOX-001"),
                        batteryLevel = json.optInt("battery_level", 85),
                        temperatureC = json.optDouble("temperature_c", 24.2).toFloat(),
                        status = json.optString("status", "CONNECTED"),
                        compartment1Open = json.optBoolean("c1_open", false),
                        compartment2Open = json.optBoolean("c2_open", false),
                        compartment3Open = json.optBoolean("c3_open", false),
                        compartment4Open = json.optBoolean("c4_open", false)
                    )
                    Result.success(telemetry)
                } else {
                    Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
                }
            }
        } catch (e: Exception) {
            Log.w("Esp32HardwareClient", "Real HTTP telemetry query failed: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Dispatches real HTTP POST command to physical ESP32
     */
    suspend fun sendHardwareCommand(
        hostUrl: String,
        endpoint: String,
        payload: Map<String, Any>
    ): Result<String> = withContext(Dispatchers.IO) {
        val sanitizedUrl = sanitizeUrl(hostUrl)
        try {
            val jsonPayload = JSONObject(payload).toString()
            val body = jsonPayload.toRequestBody(jsonMediaType)

            val request = Request.Builder()
                .url("$sanitizedUrl$endpoint")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val resText = response.body?.string() ?: "OK"
                    Result.success(resText)
                } else {
                    Result.failure(Exception("ESP32 returned HTTP ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Log.w("Esp32HardwareClient", "Failed to dispatch command to $sanitizedUrl$endpoint: ${e.message}")
            Result.failure(e)
        }
    }

    private fun sanitizeUrl(input: String): String {
        var url = input.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://$url"
        }
        return url.removeSuffix("/")
    }
}
