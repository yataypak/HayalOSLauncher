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
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val canCapturePlayback = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q &&
                checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
            runCatching {
                HayCastCaptureService.start(
                    this,
                    result.resultCode,
                    result.data!!,
                    microphone = false,
                    systemAudio = canCapturePlayback
                )
            }.onSuccess {
                Toast.makeText(this, "HayCast ekran kaydı başlatıldı.", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(this, it.message ?: "Ekran kaydı başlatılamadı.", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(this, "Ekran kaydı izni verilmedi.", Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (HayCastCaptureService.isRecording(this)) {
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
}
