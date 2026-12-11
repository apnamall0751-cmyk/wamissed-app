package in.avsmedworks.missedcall

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Api {
    const val SERVER_URL =
        "https://script.google.com/macros/s/AKfycbxMHly4esc43k_fF66HIHuKXWdS-MjSJmNHgfnh9umtwefz7G6qN3pO-GthycgWsKei/exec"

    fun post(token: String, action: String, deviceId: String, extra: JSONObject = JSONObject()): String {
        val payload = JSONObject()
            .put("token", token)
            .put("action", action)
            .put("deviceId", deviceId)

        val keys = extra.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            payload.put(key, extra.get(key))
        }

        val connection = (URL(SERVER_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 15000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }

        return try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            stream?.bufferedReader()?.use { it.readText() } ?: "HTTP ${connection.responseCode}"
        } finally {
            connection.disconnect()
        }
    }
}
