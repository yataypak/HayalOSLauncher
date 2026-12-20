package com.hayalos.launcher

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Shows Android's mandatory, user-visible MediaProjection consent prompt on the TV.
 * The capture service is never started without a successful system result.
 */
internal class HayCastCapturePermissionActivity : ComponentActivity() {
    private val captureConsent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val streamPhoneHash = intent.getStringExtra(EXTRA_STREAM_PHONE_HASH).orEmpty()
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            runCatching {
                if (streamPhoneHash.matches(Regex("[a-f0-9]{64}"))) {
                    HayCastWebRtcCaptureService.start(this, result.resultCode, result.data!!, streamPhoneHash)
                } else {
                    val canCapturePlayback = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q &&
                        checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    HayCastCaptureService.start(this, result.resultCode, result.data!!, microphone = false, systemAudio = canCapturePlayback)
                }
            }.onSuccess {
                Toast.makeText(this, if (streamPhoneHash.isNotBlank()) "HayCast canlı ekran aktarımı başlatıldı." else "HayCast ekran kaydı başlatıldı.", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(this, it.message ?: "Ekran yakalama başlatılamadı.", Toast.LENGTH_LONG).show()
            }
        } else {
            if (streamPhoneHash.matches(Regex("[a-f0-9]{64}"))) {
                HayCastRelayClient.sendWebRtcSignal(streamPhoneHash, "ice", org.json.JSONObject().put("type", "permission_denied"))
            }
            Toast.makeText(this, "Ekran yakalama izni verilmedi.", Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getStringExtra(EXTRA_STREAM_PHONE_HASH).isNullOrBlank() && HayCastCaptureService.isRecording(this)) {
            Toast.makeText(this, "HayCast ekran kaydı zaten çalışıyor.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(TextView(this).apply {
            text = "HayCast ekran kaydı\nAndroid izin penceresini onaylayın."
            textSize = 18f
            setPadding(32, 32, 32, 32)
            setTextColor(android.graphics.Color.WHITE)
            setBackgroundColor(android.graphics.Color.rgb(12, 20, 30))
        })
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        captureConsent.launch(manager.createScreenCaptureIntent())
    }

    companion object {
        private const val EXTRA_STREAM_PHONE_HASH = "haycast_stream_phone_hash"

        fun requestLiveStreamConsent(context: android.content.Context, phoneHash: String) {
            if (!phoneHash.matches(Regex("[a-f0-9]{64}"))) return
            val intent = Intent(context, HayCastCapturePermissionActivity::class.java)
                .putExtra(EXTRA_STREAM_PHONE_HASH, phoneHash)
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
