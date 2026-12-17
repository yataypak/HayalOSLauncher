package com.hayalos.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpSender
import org.webrtc.ScreenCapturerAndroid
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack

/**
 * Consent-gated TV screen broadcaster for a single paired HayCast phone.
 * MediaProjection is created only from the fresh result returned by Android's
 * system capture consent Activity. DRM/FLAG_SECURE windows remain protected.
 */
internal class HayCastWebRtcCaptureService : Service() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var phoneHash = ""
    private var egl: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var source: VideoSource? = null
    private var track: VideoTrack? = null
    private var videoSender: RtpSender? = null
    private var capturer: ScreenCapturerAndroid? = null
    private var textureHelper: SurfaceTextureHelper? = null
    private var peer: PeerConnection? = null
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()
    @Volatile private var remoteDescriptionSet = false
    @Volatile private var stopped = false
    @Volatile private var startGeneration = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopStreaming()
            return START_NOT_STICKY
        }
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val resultData = intent?.intentExtra(EXTRA_RESULT_DATA)
        phoneHash = intent?.getStringExtra(EXTRA_PHONE_HASH).orEmpty()
        if (resultCode == 0 || resultData == null || !phoneHash.matches(Regex("[a-f0-9]{64}"))) {
            stopStreaming()
            return START_NOT_STICKY
        }
        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            stopped = false
            val generation = ++startGeneration
            Thread({
                val iceServers = loadIceServers()
                mainHandler.post {
                    if (generation != startGeneration || stopped) return@post
                    try {
                        startBroadcaster(resultCode, resultData, iceServers)
                    } catch (error: Exception) {
                        android.util.Log.e(TAG, "Unable to start HayCast WebRTC broadcaster", error)
                        stopStreaming()
                    }
                }
            }, "HayCast-ICE-Config").apply { isDaemon = true; start() }
        } catch (error: Exception) {
            android.util.Log.e(TAG, "Unable to start HayCast WebRTC broadcaster", error)
            stopStreaming()
        }
        return START_NOT_STICKY
    }

    private fun loadIceServers(): List<PeerConnection.IceServer> {
        val result = mutableListOf<PeerConnection.IceServer>()
        val iceConfig = HayCastRelayClient.getIceServers()
        for (index in 0 until iceConfig.length()) {
            val entry = iceConfig.optJSONObject(index) ?: continue
            val urls = entry.optJSONArray("urls") ?: continue
            val username = entry.optString("username")
            val credential = entry.optString("credential")
            for (urlIndex in 0 until urls.length()) {
                val url = urls.optString(urlIndex).takeIf {
                    it.startsWith("stun:") || it.startsWith("turn:") || it.startsWith("turns:")
                } ?: continue
                val builder = PeerConnection.IceServer.builder(url)
                if (username.isNotBlank()) builder.setUsername(username)
                if (credential.isNotBlank()) builder.setPassword(credential)
                result.add(builder.createIceServer())
            }
        }
        if (result.isEmpty()) {
            result.add(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer())
        }
        return result
    }

    private fun startBroadcaster(
        resultCode: Int,
        resultData: Intent,
        iceServers: List<PeerConnection.IceServer>
    ) {
        stopped = false
        synchronized(FACTORY_LOCK) {
            if (!factoryInitialized) {
                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(applicationContext)
                        .createInitializationOptions()
                )
                factoryInitialized = true
            }
        }
        egl = EglBase.create()
        val eglContext = egl!!.eglBaseContext
        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglContext, true, false))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglContext))
            .createPeerConnectionFactory()

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val scale = minOf(1f, 1280f / metrics.widthPixels.coerceAtLeast(1), 720f / metrics.heightPixels.coerceAtLeast(1))
        val width = ((metrics.widthPixels * scale).toInt() / 2 * 2).coerceAtLeast(2)
        val height = ((metrics.heightPixels * scale).toInt() / 2 * 2).coerceAtLeast(2)

        source = factory!!.createVideoSource(false)
        textureHelper = SurfaceTextureHelper.create("HayCast-WebRTC-Capture", eglContext)
        capturer = ScreenCapturerAndroid(resultData, object : MediaProjection.Callback() {
            override fun onStop() {
                mainHandler.post { stopStreaming() }
            }
        })
        capturer!!.initialize(textureHelper, this, source!!.capturerObserver)
        capturer!!.startCapture(width, height, 24)
        track = factory!!.createVideoTrack("haycast-screen", source)

        val config = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        }
        peer = factory!!.createPeerConnection(config, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState) = Unit
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
                if (state == PeerConnection.IceConnectionState.FAILED || state == PeerConnection.IceConnectionState.CLOSED) {
                    mainHandler.post { stopStreaming() }
                }
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onConnectionChange(newState: PeerConnection.PeerConnectionState) {
                if (newState == PeerConnection.PeerConnectionState.FAILED ||
                    newState == PeerConnection.PeerConnectionState.DISCONNECTED ||
                    newState == PeerConnection.PeerConnectionState.CLOSED) {
                    mainHandler.post { stopStreaming() }
                }
            }
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) = Unit
            override fun onIceCandidate(candidate: IceCandidate?) {
                candidate ?: return
                sendSignal("ice", JSONObject()
                    .put("candidate", candidate.sdp)
                    .put("sdpMid", candidate.sdpMid)
                    .put("sdpMLineIndex", candidate.sdpMLineIndex))
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
            override fun onAddStream(stream: org.webrtc.MediaStream?) = Unit
            override fun onRemoveStream(stream: org.webrtc.MediaStream?) = Unit
            override fun onDataChannel(channel: org.webrtc.DataChannel?) = Unit
            override fun onRenegotiationNeeded() = Unit
            override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out org.webrtc.MediaStream>?) = Unit
        }) ?: throw IllegalStateException("WebRTC PeerConnection oluşturulamadı.")

        videoSender = peer!!.addTrack(track, listOf("haycast-screen-stream"))
        serviceScope.launch {
            HayTvPhoneRemote.relaySignals.collect { event ->
                if (stopped || event.optString("phoneHash") != phoneHash) return@collect
                val kind = event.optString("kind")
                val signal = event.optJSONObject("signal") ?: return@collect
                if (kind == "ice" && signal.optString("type") == "quality") {
                    mainHandler.post { applyVideoQuality(signal.optString("profile", "auto")) }
                } else if (kind == "ice" && signal.optString("type") == "viewer_disconnected") {
                    mainHandler.post { stopStreaming() }
                } else if (kind == "answer" && signal.optString("type") == "answer") {
                    mainHandler.post {
                        val description = SessionDescription(SessionDescription.Type.ANSWER, signal.optString("sdp"))
                        peer?.setRemoteDescription(object : SdpObserver {
                            override fun onCreateSuccess(description: SessionDescription?) = Unit
                            override fun onSetSuccess() {
                                remoteDescriptionSet = true
                                synchronized(pendingRemoteCandidates) {
                                    pendingRemoteCandidates.forEach { peer?.addIceCandidate(it) }
                                    pendingRemoteCandidates.clear()
                                }
                            }
                            override fun onCreateFailure(error: String?) { android.util.Log.w(TAG, "Answer create failure: $error") }
                            override fun onSetFailure(error: String?) { android.util.Log.w(TAG, "Answer rejected: $error") }
                        }, description)
                    }
                } else if (kind == "ice" && signal.has("candidate")) {
                    mainHandler.post {
                        val candidate = IceCandidate(
                            signal.optString("sdpMid"),
                            signal.optInt("sdpMLineIndex"),
                            signal.optString("candidate")
                        )
                        if (remoteDescriptionSet) {
                            peer?.addIceCandidate(candidate)
                        } else {
                            synchronized(pendingRemoteCandidates) { pendingRemoteCandidates.add(candidate) }
                        }
                    }
                }
            }
        }
        createOffer()
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putBoolean(KEY_ACTIVE, true)
            .putString(KEY_PHONE_HASH, phoneHash)
            .apply()
    }

    private fun applyVideoQuality(profile: String) {
        val sender = videoSender ?: return
        val parameters = sender.parameters
        val encoding = parameters.encodings.firstOrNull() ?: return
        val (bitrate, fps) = when (profile.lowercase()) {
            "low" -> 450_000 to 15
            "medium" -> 1_000_000 to 20
            "high" -> 2_500_000 to 24
            else -> 1_500_000 to 24
        }
        encoding.maxBitrateBps = bitrate
        encoding.maxFramerate = fps
        if (!sender.setParameters(parameters)) {
            android.util.Log.w(TAG, "Video quality profile could not be applied: $profile")
        } else {
            android.util.Log.i(TAG, "Video quality profile applied: $profile ($bitrate bps, $fps fps)")
        }
    }

    private fun createOffer() {
        val connection = peer ?: return
        connection.createOffer(object : SdpObserver {
            override fun onCreateSuccess(description: SessionDescription?) {
                if (description == null) {
                    stopStreaming()
                    return
                }
                connection.setLocalDescription(object : SdpObserver {
                    override fun onCreateSuccess(value: SessionDescription?) = Unit
                    override fun onSetSuccess() {
                        sendSignal("offer", JSONObject().put("type", "offer").put("sdp", description.description))
                    }
                    override fun onCreateFailure(error: String?) { android.util.Log.e(TAG, "Offer local create failed: $error") }
                    override fun onSetFailure(error: String?) { android.util.Log.e(TAG, "Offer local set failed: $error") }
                }, description)
            }
            override fun onSetSuccess() = Unit
            override fun onCreateFailure(error: String?) {
                android.util.Log.e(TAG, "WebRTC offer failed: $error")
                stopStreaming()
            }
            override fun onSetFailure(error: String?) = Unit
        }, MediaConstraints())
    }

    private fun sendSignal(kind: String, signal: JSONObject) {
        if (!HayCastRelayClient.sendWebRtcSignal(phoneHash, kind, signal)) {
            android.util.Log.w(TAG, "WebRTC signal could not be queued ($kind)")
        }
    }

    private fun stopStreaming() {
        if (stopped) return
        stopped = true
        startGeneration++
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_ACTIVE, false).remove(KEY_PHONE_HASH).apply()
        runCatching { capturer?.stopCapture() }
        runCatching { capturer?.dispose() }
        capturer = null
        runCatching { peer?.close() }
        runCatching { peer?.dispose() }
        peer = null
        remoteDescriptionSet = false
        synchronized(pendingRemoteCandidates) { pendingRemoteCandidates.clear() }
        runCatching { track?.dispose() }
        track = null
        videoSender = null
        runCatching { source?.dispose() }
        source = null
        runCatching { textureHelper?.dispose() }
        textureHelper = null
        runCatching { factory?.dispose() }
        factory = null
        runCatching { egl?.release() }
        egl = null
        serviceScope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopStreaming()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "HayCast canlı ekran aktarımı", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stop = Intent(this, HayCastWebRtcCaptureService::class.java).setAction(ACTION_STOP)
        val pending = PendingIntent.getService(
            this, 7312, stop,
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("HayCast canlı ekran aktarımı")
            .setContentText("TV ekranı eşleştirilmiş telefona aktarılıyor")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, "Aktarımı durdur", pending)
            .build()
    }

    private fun Intent.intentExtra(name: String): Intent? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(name, Intent::class.java) else {
            @Suppress("DEPRECATION")
            getParcelableExtra(name)
        }

    companion object {
        private const val TAG = "HayCastWebRTC"
        private const val PREFS = "haycast_webrtc_capture"
        private const val KEY_ACTIVE = "active"
        private const val KEY_PHONE_HASH = "phone_hash"
        private const val NOTIFICATION_ID = 7312
        private const val CHANNEL_ID = "haycast_webrtc_capture"
        private const val ACTION_START = "com.hayalos.launcher.HAYCAST_WEBRTC_START"
        private const val ACTION_STOP = "com.hayalos.launcher.HAYCAST_WEBRTC_STOP"
        private const val EXTRA_RESULT_CODE = "result_code"
        private const val EXTRA_RESULT_DATA = "result_data"
        private const val EXTRA_PHONE_HASH = "phone_hash"
        private val FACTORY_LOCK = Any()
        @Volatile private var factoryInitialized = false

        fun isStreaming(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ACTIVE, false)

        fun activePhoneHash(context: Context): String =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PHONE_HASH, "").orEmpty()

        fun start(context: Context, resultCode: Int, resultData: Intent, phoneHash: String) {
            val intent = Intent(context, HayCastWebRtcCaptureService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, resultData)
                .putExtra(EXTRA_PHONE_HASH, phoneHash)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, HayCastWebRtcCaptureService::class.java).setAction(ACTION_STOP))
        }
    }
}
