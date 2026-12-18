package com.hayalos.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.AudioRecord
import android.media.AudioFormat
import android.media.AudioAttributes
import android.media.AudioPlaybackCaptureConfiguration
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile

/**
 * User-consented screen recording for HayCast. Android's system capture prompt is
 * mandatory; protected/DRM windows may remain black by platform design.
 */
internal class HayCastCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var recorder: MediaRecorder? = null
    private var display: VirtualDisplay? = null
    private var outputFile: File? = null
    private var stopped = false
    @Volatile private var audioStop = false
    private var playbackAudioRecord: AudioRecord? = null
    private var playbackAudioFile: File? = null
    private var playbackAudioThread: Thread? = null

    override fun onCreate() {
        super.onCreate()
        HayTvPhoneRemote.configureTransferStore(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: cacheDir)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopCapture()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val resultData = intent.intentExtra(EXTRA_RESULT_DATA)
                if (resultData == null || resultCode == 0) {
                    stopCapture()
                    return START_NOT_STICKY
                }
                val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                projection = runCatching { manager.getMediaProjection(resultCode, resultData) }.getOrNull()
                if (projection == null) {
                    stopCapture()
                    return START_NOT_STICKY
                }
                startRecording(intent.getBooleanExtra(EXTRA_MICROPHONE, false), intent.getBooleanExtra(EXTRA_SYSTEM_AUDIO, false))
            }
        }
        return START_NOT_STICKY
    }

    private fun startRecording(includeMicrophone: Boolean, includeSystemAudio: Boolean) {
        try {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
            val scale = minOf(1f, 1920f / metrics.widthPixels.coerceAtLeast(1), 1080f / metrics.heightPixels.coerceAtLeast(1))
            val width = ((metrics.widthPixels * scale).toInt() / 2 * 2).coerceAtLeast(2)
            val height = ((metrics.heightPixels * scale).toInt() / 2 * 2).coerceAtLeast(2)
            val directory = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: filesDir, "HayCast").apply { mkdirs() }
            val file = File(directory, "HayCast_${System.currentTimeMillis()}.mp4")
            outputFile = file

            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder = mediaRecorder
            if (includeMicrophone) {
                if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    throw SecurityException("Mikrofon izni verilmedi.")
                }
                mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            }
            mediaRecorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            mediaRecorder.setVideoSize(width, height)
            mediaRecorder.setVideoFrameRate(25)
            mediaRecorder.setVideoEncodingBitRate(4_000_000)
            if (includeMicrophone) {
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                mediaRecorder.setAudioEncodingBitRate(128_000)
                mediaRecorder.setAudioSamplingRate(44_100)
            }
            mediaRecorder.setOutputFile(file.absolutePath)
            mediaRecorder.prepare()

            val activeProjection = projection ?: throw IllegalStateException("Ekran yakalama oturumu bulunamadı.")
            activeProjection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    stopCapture()
                }
            }, android.os.Handler(mainLooper))
            display = activeProjection.createVirtualDisplay(
                "HayCast Screen Capture",
                width,
                height,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                mediaRecorder.surface,
                null,
                null
            )
            mediaRecorder.start()
            if (includeSystemAudio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) startPlaybackAudioCapture(activeProjection, directory)
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_LAST_FILE, file.absolutePath)
                .putBoolean(KEY_RECORDING, true)
                .apply()
        } catch (error: Exception) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_RECORDING, false).apply()
            stopCapture()
            android.util.Log.e(TAG, "HayCast screen recording failed", error)
        }
    }


    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun startPlaybackAudioCapture(activeProjection: MediaProjection, directory: File) {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        try {
            val config = AudioPlaybackCaptureConfiguration.Builder(activeProjection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(48_000)
                .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                .build()
            val minBuffer = AudioRecord.getMinBufferSize(48_000, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            val bufferSize = minBuffer.coerceAtLeast(48_000)
            val capture = AudioRecord.Builder()
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .setAudioPlaybackCaptureConfig(config)
                .build()
            val file = File(directory, "HayCast_SystemAudio_" + System.currentTimeMillis() + ".wav")
            playbackAudioFile = file
            playbackAudioRecord = capture
            audioStop = false
            capture.startRecording()
            playbackAudioThread = Thread({
                var dataBytes = 0L
                try {
                    FileOutputStream(file).use { output ->
                        output.write(ByteArray(44))
                        val buffer = ByteArray(bufferSize)
                        while (!audioStop) {
                            val count = capture.read(buffer, 0, buffer.size)
                            if (count > 0) {
                                output.write(buffer, 0, count)
                                dataBytes += count
                            } else if (count < 0) break
                        }
                    }
                    if (dataBytes > 0L && file.exists()) {
                        RandomAccessFile(file, "rw").use { writeWavHeader(it, dataBytes) }
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("last_system_audio", file.absolutePath).apply()
                    } else file.delete()
                } catch (error: Exception) {
                    file.delete()
                    android.util.Log.w(TAG, "System playback capture ended", error)
                }
            }, "HayCast-System-Audio").apply { isDaemon = true; start() }
        } catch (error: Exception) {
            android.util.Log.w(TAG, "System audio capture unavailable or blocked by the source app", error)
        }
    }

    private fun writeWavHeader(file: RandomAccessFile, dataLength: Long) {
        val sampleRate = 48_000
        val channels = 2
        val bits = 16
        val byteRate = sampleRate * channels * bits / 8
        fun writeInt(value: Long) {
            file.write(value.toInt() and 0xff)
            file.write((value.toInt() shr 8) and 0xff)
            file.write((value.toInt() shr 16) and 0xff)
            file.write((value.toInt() shr 24) and 0xff)
        }
        fun writeShort(value: Int) {
            file.write(value and 0xff)
            file.write((value shr 8) and 0xff)
        }
        file.seek(0)
        file.write("RIFF".toByteArray(Charsets.US_ASCII)); writeInt(dataLength + 36)
        file.write("WAVEfmt ".toByteArray(Charsets.US_ASCII)); writeInt(16)
        writeShort(1); writeShort(channels); writeInt(sampleRate.toLong())
        writeInt(byteRate.toLong()); writeShort(channels * bits / 8); writeShort(bits)
        file.write("data".toByteArray(Charsets.US_ASCII)); writeInt(dataLength)
    }

    private fun stopCapture() {
        if (stopped) return
        stopped = true
        audioStop = true
        // AudioRecord.stop() should unblock a pending read before the WAV header is finalized.
        // Give the writer time to close its stream; releasing AudioRecord while it is still
        // being read can truncate the WAV or leave a background writer racing service teardown.
        val audioRecord = playbackAudioRecord
        val audioThread = playbackAudioThread
        runCatching { audioRecord?.stop() }
        if (audioThread != null && audioThread !== Thread.currentThread()) {
            runCatching { audioThread.join(4000) }
            if (audioThread.isAlive) {
                audioThread.interrupt()
                runCatching { audioThread.join(1000) }
            }
        }
        runCatching { audioRecord?.release() }
        playbackAudioRecord = null
        playbackAudioThread = null
        runCatching { display?.release() }
        display = null
        runCatching { recorder?.stop() }
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
        runCatching { projection?.stop() }
        projection = null
        val file = outputFile
        if (file != null && file.exists() && file.length() > 1024L) {
            HayTvPhoneRemote.publishGeneratedMedia(file)
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_LAST_FILE, file.absolutePath)
                .putBoolean(KEY_RECORDING, false)
                .apply()
        } else {
            file?.delete()
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_RECORDING, false).apply()
        }
        playbackAudioFile?.takeIf { it.exists() && it.length() > 44L }?.let { HayTvPhoneRemote.publishGeneratedMedia(it) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(): Notification {
        val channelId = "haycast_capture"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "HayCast ekran kaydı", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val stopIntent = Intent(this, HayCastCaptureService::class.java).setAction(ACTION_STOP)
        val pending = PendingIntent.getService(
            this, 70, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        )
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("HayCast ekran kaydı")
            .setContentText("TV ekranı kaydediliyor")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, "Kaydı durdur", pending)
            .build()
    }

    private fun Intent.intentExtra(name: String): Intent? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(name, Intent::class.java) else {
            @Suppress("DEPRECATION")
            getParcelableExtra(name)
        }

    companion object {
        private const val TAG = "HayCastCapture"
        private const val PREFS = "haycast_capture"
        private const val KEY_LAST_FILE = "last_file"
        private const val KEY_RECORDING = "recording"
        private const val NOTIFICATION_ID = 7301
        private const val ACTION_START = "com.hayalos.launcher.HAYCAST_CAPTURE_START"
        private const val ACTION_STOP = "com.hayalos.launcher.HAYCAST_CAPTURE_STOP"
        private const val EXTRA_RESULT_CODE = "result_code"
        private const val EXTRA_RESULT_DATA = "result_data"
        private const val EXTRA_MICROPHONE = "microphone"
        private const val EXTRA_SYSTEM_AUDIO = "system_audio"

        fun start(context: Context, resultCode: Int, resultData: Intent, microphone: Boolean, systemAudio: Boolean) {
            val intent = Intent(context, HayCastCaptureService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, resultData)
                .putExtra(EXTRA_MICROPHONE, microphone)
                .putExtra(EXTRA_SYSTEM_AUDIO, systemAudio)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, HayCastCaptureService::class.java).setAction(ACTION_STOP))
        }

        fun isRecording(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_RECORDING, false)

        fun lastRecording(context: Context): String =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LAST_FILE, "").orEmpty()
    }
}
