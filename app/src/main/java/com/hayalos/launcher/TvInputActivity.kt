package com.hayalos.launcher

import android.app.Activity
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputManager
import android.media.tv.TvView
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.TextView

/** TV input preview. OEM izinleri ve kanal sağlayıcısı izin verirse HDMI kaynağını uygulama içinde açar. */
class TvInputActivity : Activity() {
    private var tvView: TvView? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inputId = intent.getStringExtra("input_id")
        if (inputId.isNullOrBlank()) { finish(); return }
        val frame = FrameLayout(this)
        val view = TvView(this)
        tvView = view
        frame.addView(view, FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)
        window.decorView.keepScreenOn = true
        runCatching {
            val uri = contentResolver.query(
                TvContract.buildChannelsUriForInput(inputId),
                arrayOf(TvContract.Channels._ID),
                null, null,
                TvContract.Channels._ID + " ASC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) TvContract.buildChannelUri(cursor.getLong(0)) else null
            }
            if (uri != null) {
                view.tune(inputId, uri)
            } else {
                val manager = getSystemService(TV_INPUT_SERVICE) as TvInputManager
                manager.getTvInputInfo(inputId)?.createSetupIntent()?.let { startActivity(it) }
                finish()
            }
        }.onFailure {
            val message = TextView(this).apply {
                text = "Bu HDMI girişi üretici TV Input servisi tarafından uygulama içinde açılmaya izin vermiyor. TV'nin kendi giriş menüsünü kullanın."
                setPadding(32, 32, 32, 32)
            }
            frame.removeAllViews()
            frame.addView(message, FrameLayout.LayoutParams(-1, -1))
        }
    }

    override fun onStop() {
        // Release the tuner when the preview is no longer visible (including app backgrounding).
        tvView?.reset()
        super.onStop()
    }

    override fun onDestroy() {
        tvView?.reset()
        tvView = null
        super.onDestroy()
    }
}
