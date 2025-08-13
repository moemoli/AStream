package moe.imoli.astream.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import moe.imoli.astream.moe.imoli.astream.server.HLSVideo
import moe.imoli.astream.moe.imoli.astream.server.HLServer
import java.io.File

class MediaRecoderService : Service() {
    private var dpi: Int = 0
    private var height: Int = 0
    private var width: Int = 0
    private lateinit var virtualDisplay: VirtualDisplay
    private val server = HLServer(targetDuration = 2)
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        // 启动服务器
        server.start(wait = false)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotify()


        val code = intent!!.getIntExtra("code", -1)
        this.width = intent.getIntExtra("width", 0)
        this.height = intent.getIntExtra("height", 0)
        this.dpi = intent.getIntExtra("dpi", 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val data = intent.getParcelableExtra("data", Intent::class.java)
            val mediaProjectionManager = getSystemService(MediaProjectionManager::class.java)
            val mediaProjection = mediaProjectionManager.getMediaProjection(code, data!!)
            mediaProjection.registerCallback(object : MediaProjection.Callback() {
            }, handler)
            this.virtualDisplay = mediaProjection.createVirtualDisplay(
                "AStream",
                width,
                height,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                null, object : VirtualDisplay.Callback() {}, handler
            )
            recode(mediaProjection)
        }
        return START_STICKY
    }

    private fun recode(
        mediaProjection: MediaProjection,
    ) {

        val mediaRecorder = MediaRecorder()
        val file = setupRecoder(mediaRecorder)
        mediaRecorder.prepare()

        this.virtualDisplay.surface = mediaRecorder.surface
        Log.i("MediaRecoderService", "start")
        mediaRecorder.start()
        handler.postDelayed({
            mediaRecorder.stop()
            server.push(HLSVideo(2.0, "screen-${server.getSequence()}", file.readBytes()))
            file.delete()
            mediaRecorder.release()
            recode(mediaProjection)
        }, 2000)
    }

    private fun createNotify() {
        val notificationManager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(
                    "astream",
                    "AStream",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )

        }
        val notification = NotificationCompat.Builder(this, "astream")
            .setContentTitle("AStream")
            .setContentText("AStream 正在捕捉您的屏幕")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT) // 设置优先级
            .setAutoCancel(false)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(1, notification)
        }
    }

    private fun setupRecoder(recoder: MediaRecorder): File {
        val file = File(getExternalFilesDir("m3u8"), "screen-${server.getSequence()}.ts")
        recoder.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Log.i("MediaRecoderService", "setups")
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_2_TS)
                setOutputFile(file.absolutePath)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                setVideoSize(width, height)
                Log.i("MediaRecoderService", "try record to $file")
            }

        }
        return file
    }

}