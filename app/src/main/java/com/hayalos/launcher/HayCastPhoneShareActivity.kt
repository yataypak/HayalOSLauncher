package com.hayalos.launcher

import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.SessionDescription
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack

/** Receives an explicitly shared phone screen and displays it on the TV. */
internal class HayCastPhoneShareActivity : ComponentActivity() {
    private var renderer: SurfaceViewRenderer? = null
    private var egl: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var peer: PeerConnection? = null
    private var phoneHash = ""
    private val pendingCandidates = mutableListOf<IceCandidate>()
    @Volatile private var remoteDescriptionReady = false
    private var closed = false
    @Volatile private var offerInProgress = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        synchronized(ACTIVE_LOCK) { active = true }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        phoneHash = intent.getStringExtra(EXTRA_PHONE_HASH).orEmpty()
        val offer = intent.getStringExtra(EXTRA_OFFER).orEmpty()
        if (!phoneHash.matches(Regex("[a-f0-9]{64}")) || offer.isBlank()) { finish(); return }
        val root = FrameLayout(this).apply { setBackgroundColor(android.graphics.Color.BLACK) }
        val video = SurfaceViewRenderer(this)
        renderer = video
        val label = TextView(this).apply {
            text = "HayCast • Telefondan ekran paylaşımı\nÇıkmak için Geri tuşuna basın"
            textSize = 14f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(18, 12, 18, 12)
            setBackgroundColor(0x99000000.toInt())
        }
        root.addView(video, FrameLayout.LayoutParams(-1, -1))
        root.addView(label, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))
        setContentView(root)
        try {
            egl = EglBase.create()
            video.init(egl!!.eglBaseContext, null)
            video.setEnableHardwareScaler(true)
            video.setMirror(false)
            createPeer(JSONObject(offer))
        } catch (error: Exception) {
            android.util.Log.e(TAG, "Phone screen receiver setup failed", error)
            finish()
        }
    }

    private fun createPeer(offer: JSONObject) {
        synchronized(FACTORY_LOCK) {
            if (!factoryInitialized) {
                PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(applicationContext).createInitializationOptions())
                factoryInitialized = true
            }
        }
        val context = egl!!.eglBaseContext
        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(context, true, false))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(context))
            .createPeerConnectionFactory()
        val iceServers = mutableListOf<PeerConnection.IceServer>()
        val config = HayCastRelayClient.getIceServers()
        for (i in 0 until config.length()) {
            val entry = config.optJSONObject(i) ?: continue
            val urls = entry.optJSONArray("urls") ?: continue
            for (j in 0 until urls.length()) {
                val url = urls.optString(j).takeIf { it.startsWith("stun:") || it.startsWith("turn:") || it.startsWith("turns:") } ?: continue
                val builder = PeerConnection.IceServer.builder(url)
                val username = entry.optString("username")
                val credential = entry.optString("credential")
                if (username.isNotBlank()) builder.setUsername(username)
                if (credential.isNotBlank()) builder.setPassword(credential)
                iceServers += builder.createIceServer()
            }
        }
        if (iceServers.isEmpty()) iceServers += PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
        val connection = factory!!.createPeerConnection(PeerConnection.RTCConfiguration(iceServers), object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState) = Unit
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
                if (state == PeerConnection.IceConnectionState.CLOSED) runOnUiThread { finish() }
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onConnectionChange(state: PeerConnection.PeerConnectionState) {
                if (state == PeerConnection.PeerConnectionState.CLOSED) runOnUiThread { finish() }
            }
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) = Unit
            override fun onIceCandidate(candidate: IceCandidate?) {
                candidate ?: return
                HayCastRelayClient.sendWebRtcSignal(phoneHash, "ice", JSONObject().put("candidate", candidate.sdp).put("sdpMid", candidate.sdpMid).put("sdpMLineIndex", candidate.sdpMLineIndex))
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
            override fun onAddStream(stream: org.webrtc.MediaStream?) { stream?.videoTracks?.firstOrNull()?.let(::showTrack) }
            override fun onRemoveStream(stream: org.webrtc.MediaStream?) = Unit
            override fun onDataChannel(channel: org.webrtc.DataChannel?) = Unit
            override fun onRenegotiationNeeded() = Unit
            override fun onAddTrack(receiver: org.webrtc.RtpReceiver?, mediaStreams: Array<out org.webrtc.MediaStream>?) {
                (receiver?.track() as? VideoTrack)?.let(::showTrack)
            }
        }) ?: throw IllegalStateException("TV alıcı WebRTC bağlantısı kurulamadı.")
        peer = connection
        handlePhoneOffer(connection, offer)
        lifecycleScope.launch {
            relayEvents.collect { event ->
                if (event.optString("phoneHash") != phoneHash || closed) return@collect
                val signal = event.optJSONObject("signal") ?: return@collect
                when {
                    event.optString("kind") == "offer" && signal.optString("type") == "offer" ->
                        handlePhoneOffer(connection, signal)
                    event.optString("kind") == "ice" && signal.has("candidate") -> {
                        val candidate = IceCandidate(signal.optString("sdpMid"), signal.optInt("sdpMLineIndex"), signal.optString("candidate"))
                        if (remoteDescriptionReady) connection.addIceCandidate(candidate)
                        else synchronized(pendingCandidates) { if (pendingCandidates.size < 128) pendingCandidates.add(candidate) }
                    }
                    event.optString("kind") == "ice" && signal.optString("type") in setOf("phone_share_stopped", "viewer_disconnected") ->
                        runOnUiThread { finish() }
                }
            }
        }
    }

    private fun handlePhoneOffer(connection: PeerConnection, offer: JSONObject) {
        if (closed || offerInProgress) return
        offerInProgress = true
        remoteDescriptionReady = false
        synchronized(pendingCandidates) { pendingCandidates.clear() }
        val description = SessionDescription(SessionDescription.Type.OFFER, offer.optString("sdp"))
        connection.setRemoteDescription(object : org.webrtc.SdpObserver {
            override fun onCreateSuccess(value: SessionDescription?) = Unit
            override fun onSetSuccess() {
                remoteDescriptionReady = true
                synchronized(pendingCandidates) { pendingCandidates.forEach { connection.addIceCandidate(it) }; pendingCandidates.clear() }
                connection.createAnswer(object : org.webrtc.SdpObserver {
                    override fun onCreateSuccess(answer: SessionDescription?) {
                        if (answer == null) { offerInProgress = false; runOnUiThread { finish() }; return }
                        connection.setLocalDescription(object : org.webrtc.SdpObserver {
                            override fun onCreateSuccess(value: SessionDescription?) = Unit
                            override fun onSetSuccess() {
                                offerInProgress = false
                                if (!HayCastRelayClient.sendWebRtcSignal(phoneHash, "answer", JSONObject().put("type", "answer").put("sdp", answer.description))) android.util.Log.w(TAG, "WebRTC answer could not be sent")
                            }
                            override fun onCreateFailure(error: String?) { offerInProgress = false; android.util.Log.e(TAG, "Answer local create failed: $error") }
                            override fun onSetFailure(error: String?) { offerInProgress = false; android.util.Log.e(TAG, "Answer local set failed: $error") }
                        }, answer)
                    }
                    override fun onSetSuccess() = Unit
                    override fun onCreateFailure(error: String?) { offerInProgress = false; android.util.Log.e(TAG, "Answer creation failed: $error") }
                    override fun onSetFailure(error: String?) { offerInProgress = false; android.util.Log.e(TAG, "Answer creation set failed: $error") }
                }, org.webrtc.MediaConstraints())
            }
            override fun onCreateFailure(error: String?) { offerInProgress = false; android.util.Log.e(TAG, "Remote offer creation failed: $error") }
            override fun onSetFailure(error: String?) { offerInProgress = false; android.util.Log.e(TAG, "Phone offer rejected: $error") }
        }, description)
    }

    private fun showTrack(track: VideoTrack) { runOnUiThread { renderer?.let(track::addSink) } }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun onDestroy() {
        closed = true
        synchronized(ACTIVE_LOCK) { active = false; activePhoneHash = ""; relayEvents.resetReplayCache() }
        if (phoneHash.matches(Regex("[a-f0-9]{64}"))) HayCastRelayClient.sendWebRtcSignal(phoneHash, "ice", JSONObject().put("type", "viewer_disconnected"))
        runCatching { peer?.close() }; runCatching { peer?.dispose() }; peer = null
        runCatching { factory?.dispose() }; factory = null
        runCatching { renderer?.release() }; renderer = null
        runCatching { egl?.release() }; egl = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "HayCastPhoneShare"
        private const val EXTRA_PHONE_HASH = "phone_hash"
        private const val EXTRA_OFFER = "offer"
        private val FACTORY_LOCK = Any()
        private val ACTIVE_LOCK = Any()
        private val relayEvents = kotlinx.coroutines.flow.MutableSharedFlow<JSONObject>(replay = 64, extraBufferCapacity = 64)
        @Volatile private var active = false
        @Volatile private var activePhoneHash = ""
        @Volatile private var factoryInitialized = false
        fun isActive(): Boolean = active
        fun isActiveFor(phoneHash: String): Boolean = active && activePhoneHash == phoneHash
        fun deliverSignal(event: JSONObject) {
            if (!active || event.optString("phoneHash") != activePhoneHash) return
            relayEvents.tryEmit(JSONObject(event.toString()))
        }

        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        fun open(context: android.content.Context, phoneHash: String, offer: JSONObject) {
            if (!phoneHash.matches(Regex("[a-f0-9]{64}")) || offer.optString("type") != "offer" || offer.optString("sdp").isBlank()) return
            synchronized(ACTIVE_LOCK) {
                if (active) return
                relayEvents.resetReplayCache()
                activePhoneHash = phoneHash
                active = true
            }
            val intent = android.content.Intent(context, HayCastPhoneShareActivity::class.java)
                .putExtra(EXTRA_PHONE_HASH, phoneHash).putExtra(EXTRA_OFFER, offer.toString())
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
            } catch (error: Exception) {
                synchronized(ACTIVE_LOCK) { active = false; activePhoneHash = ""; relayEvents.resetReplayCache() }
                throw error
            }
        }
    }
}
