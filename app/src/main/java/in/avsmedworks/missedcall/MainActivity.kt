package in.avsmedworks.missedcall

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var deviceInput: EditText
    private lateinit var tokenInput: EditText
    private lateinit var statusText: TextView

    private val permissions = arrayOf(
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.SEND_SMS,
        Manifest.permission.POST_NOTIFICATIONS
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 36, 32, 24)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val heading = TextView(this).apply {
            text = "AVS Missed Call Assistant"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
        }
        layout.addView(heading)

        val sub = TextView(this).apply {
            text = "AVS Medworks"
            textSize = 16f
            setPadding(0, 6, 0, 24)
        }
        layout.addView(sub)

        deviceInput = EditText(this).apply {
            hint = "Device ID"
            setText("AVS-VIVEK-001")
            singleLine = true
        }
        layout.addView(deviceInput, matchWidth())

        tokenInput = EditText(this).apply {
            hint = "API Token"
            singleLine = true
        }
        layout.addView(tokenInput, matchWidth())

        val verifyButton = Button(this).apply {
            text = "Verify Device"
            setOnClickListener { verifyDevice() }
        }
        layout.addView(verifyButton, matchWidth())

        val permissionButton = Button(this).apply {
            text = "Allow Required Permissions"
            setOnClickListener { requestNeededPermissions() }
        }
        layout.addView(permissionButton, matchWidth())

        statusText = TextView(this).apply {
            text = "पहले API Token भरें और Verify Device दबाएँ।"
            textSize = 15f
            setPadding(0, 18, 0, 0)
        }
        layout.addView(statusText)

        setContentView(layout)
        requestNeededPermissions()
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun requestNeededPermissions() {
        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 100)
        }
    }

    private fun verifyDevice() {
        val deviceId = deviceInput.text.toString().trim()
        val token = tokenInput.text.toString().trim()
        if (deviceId.isEmpty() || token.isEmpty()) {
            Toast.makeText(this, "Device ID और API Token भरें।", Toast.LENGTH_LONG).show()
            return
        }

        statusText.text = "Server से जाँच हो रही है..."
        getSharedPreferences("avs_config", MODE_PRIVATE).edit()
            .putString("deviceId", deviceId)
            .putString("apiToken", token)
            .apply()

        thread {
            try {
                val response = Api.post(token, "verify", deviceId, JSONObject())
                runOnUiThread {
                    statusText.text = "Server response: $response"
                    Toast.makeText(this, "Server से जवाब मिल गया।", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    statusText.text = "Connection error: ${e.message}"
                }
            }
        }
    }
}
