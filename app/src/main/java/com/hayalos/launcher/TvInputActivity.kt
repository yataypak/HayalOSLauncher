package com.hayalos.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.media.tv.TvView
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * TV Input Center. Lists only inputs exposed by the device's Android TV Input Framework.
 * HDMI passthrough preview is attempted when the OEM exposes a compatible TvInputService.
 */
class TvInputActivity : Activity() {
    private var tvView: TvView? = null
    private var root: LinearLayout? = null
    private var status: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inputId = intent.getStringExtra("input_id")
        if (inputId.isNullOrBlank()) showInputList() else openInput(inputId)
    }

    private fun showInputList() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
            setBackgroundColor(Color.rgb(12, 20, 32))
        }
        root = page
        page.addView(TextView(this).apply {
            text = "HAYALOS • TV GİRİŞ MERKEZİ"
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        })
        page.addView(TextView(this).apply {
            text = "Cihazın Android TV sisteminin kullanıma açtığı TV ve HDMI kaynakları"
            setTextColor(Color.LTGRAY)
            textSize = 13f
            setPadding(0, 8, 0, 18)
        })
        status = TextView(this).apply {
            setTextColor(Color.rgb(130, 210, 255))
            textSize = 13f
            setPadding(0, 0, 0, 12)
        }
        page.addView(status)
        val list = runCatching {
            (getSystemService(TV_INPUT_SERVICE) as TvInputManager).tvInputList
        }.getOrDefault(emptyList())
        val visible = list.sortedWith(compareBy<TvInputInfo>({ if (it.type == TvInputInfo.TYPE_HDMI) 0 else 1 }, { it.loadLabel(this).toString() }))
        if (visible.isEmpty()) {
            status?.text = "Bu cihaz Android TV Input Framework üzerinden erişilebilir giriş bildirmiyor."
            page.addView(actionButton("TV'nin kendi giriş ayarlarını aç") { openSystemTvSettings() })
        } else {
            status?.text = "${visible.size} giriş bulundu. HDMI satırını seçerek destekleniyorsa önizlemeyi aç."
            visible.forEach { info ->
                val isHdmi = info.type == TvInputInfo.TYPE_HDMI
                val label = runCatching { info.loadLabel(this).toString() }.getOrDefault("TV girişi")
                page.addView(actionButton(
                    (if (isHdmi) "HDMI  •  " else "TV KAYNAĞI  •  ") + label,
                    if (isHdmi) Color.rgb(26, 74, 100) else Color.rgb(35, 48, 66)
                ) { openInput(info.id) })
            }
        }
        page.addView(actionButton("Sistem TV / Giriş ayarlarını aç", Color.rgb(54, 60, 72)) { openSystemTvSettings() })
        page.addView(actionButton("Yenile", Color.rgb(34, 84, 72)) { showInputList() })
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(page) }
        setContentView(scroll)
    }

    private fun actionButton(label: String, color: Int = Color.rgb(35, 48, 66), action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 14f
            isAllCaps = false
            isFocusable = true
            isFocusableInTouchMode = true
            setTextColor(Color.WHITE)
            setBackgroundColor(color)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(18, 10, 18, 10)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 10 }
            setOnClickListener { action() }
        }

    private fun openInput(inputId: String) {
        val manager = getSystemService(TV_INPUT_SERVICE) as? TvInputManager
        val info = runCatching { manager?.getTvInputInfo(inputId) }.getOrNull()
        val frame = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }
        status = TextView(this).apply {
            text = "Giriş açılıyor…"
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(20, 14, 20, 14)
        }
        frame.addView(status)
        val view = TvView(this)
        tvView = view
        frame.addView(view, LinearLayout.LayoutParams(-1, 0, 1f))
        frame.addView(actionButton("Giriş listesine dön", Color.rgb(35, 48, 66)) {
            view.reset()
            tvView = null
            showInputList()
        })
        setContentView(frame)

        runCatching {
            val uri = if (info?.type == TvInputInfo.TYPE_HDMI) {
                TvContract.buildChannelUriForPassthroughInput(inputId)
            } else {
                contentResolver.query(
                    TvContract.buildChannelsUriForInput(inputId),
                    arrayOf(TvContract.Channels._ID),
                    null, null,
                    TvContract.Channels._ID + " ASC"
                )?.use { cursor ->
                    if (cursor.moveToFirst()) TvContract.buildChannelUri(cursor.getLong(0)) else null
                }
            }
            if (uri != null) {
                view.tune(inputId, uri)
                status?.text = "Kaynak: ${info?.loadLabel(this) ?: inputId}"
            } else {
                status?.text = "Bu giriş için önizleme kanalı bulunamadı. Üretici ayarlarını açmayı deneyebilirsin."
                info?.createSetupIntent()?.let { setup ->
                    frame.addView(actionButton("Giriş kurulumunu aç") { startActivity(setup) })
                }
                frame.addView(actionButton("TV giriş ayarlarını aç") { openSystemTvSettings() })
            }
        }.onFailure { error ->
            status?.text = "Bu HDMI kaynağı uygulama içi önizlemeye izin vermiyor. TV'nin yerel giriş menüsü kullanılmalı. (${error.javaClass.simpleName})"
            frame.addView(actionButton("TV giriş ayarlarını aç") { openSystemTvSettings() })
        }
    }

    private fun openSystemTvSettings() {
        val candidates = listOf("android.settings.TV_SETTINGS", "android.settings.SETTINGS")
        for (action in candidates) {
            val launched = runCatching {
                startActivity(Intent(action))
                true
            }.getOrDefault(false)
            if (launched) return
        }
    }

    override fun onStop() {
        tvView?.reset()
        super.onStop()
    }

    override fun onDestroy() {
        tvView?.reset()
        tvView = null
        root = null
        super.onDestroy()
    }
}
