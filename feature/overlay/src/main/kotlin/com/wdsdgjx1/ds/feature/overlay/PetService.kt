package com.wdsdgjx1.ds.feature.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.wdsdgjx1.ds.core.common.AppLog
import java.io.File

/**
 * 桌宠（specialUse 前台服务）：在系统授权悬浮窗后，由用户在「悬浮窗」页主动开启。
 * 窗口里是一个 Canvas 画的桌宠：拖动可移动（位置存本机文件），单击抚摸、双击喂食；
 * 状态（等级/饱食/心情）按小时衰减并存到 filesDir/pet_state.txt。
 */
class PetService : Service() {

    private lateinit var windowManager: WindowManager
    private var petView: PetView? = null
    private var params: WindowManager.LayoutParams? = null
    private var state: PetState = PetState.INITIAL
    private val handler = Handler(Looper.getMainLooper())
    private var posX = 0
    private var posY = 300
    private var lastTapAt = 0L
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var moved = false

    private val ticker = object : Runnable {
        override fun run() {
            state = state.decayedTo(System.currentTimeMillis())
            saveState()
            petView?.state = state
            updateNotification()
            handler.postDelayed(this, 60_000L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        state = PetState.decode(readFile(STATE_FILE)).decayedTo(System.currentTimeMillis())
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_FEED -> interact(feed = true)
            ACTION_PAT -> interact(feed = false)
            else -> {
                startForegroundCompat()
                if (!showPet()) {
                    AppLog.w("Pet", "桌宠启动失败：无悬浮窗权限或窗口添加失败")
                    stopSelf()
                    return START_NOT_STICKY
                }
                handler.removeCallbacks(ticker)
                handler.postDelayed(ticker, 60_000L)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        petView?.let { v -> runCatching { windowManager.removeView(v) } }
        petView = null
        savePosition()
        state = state.copy(updatedAtMs = System.currentTimeMillis())
        saveState()
        running = false
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun showPet(): Boolean {
        if (!Settings.canDrawOverlays(this)) return false
        if (petView != null) return true
        val size = (104f * resources.displayMetrics.density).toInt()
        val view = PetView(this).apply { state = this@PetService.state }
        val lp = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            readPosition()
            x = posX
            y = posY
        }
        view.setOnTouchListener { _, ev -> onTouch(ev) }
        return runCatching {
            windowManager.addView(view, lp)
            petView = view
            params = lp
            running = true
            true
        }.onFailure { AppLog.e("Pet", "桌宠窗口添加失败", it) }.getOrDefault(false)
    }

    private fun onTouch(ev: MotionEvent): Boolean {
        val lp = params ?: return false
        val view = petView ?: return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.rawX
                downY = ev.rawY
                downTime = System.currentTimeMillis()
                moved = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.rawX - downX
                val dy = ev.rawY - downY
                if (moved || kotlin.math.abs(dx) > 12f || kotlin.math.abs(dy) > 12f) {
                    moved = true
                    lp.x = posX + dx.toInt()
                    lp.y = posY + dy.toInt()
                    runCatching { windowManager.updateViewLayout(view, lp) }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (moved) {
                    posX = lp.x
                    posY = lp.y
                    savePosition()
                } else if (System.currentTimeMillis() - downTime <= 320L) {
                    val now = System.currentTimeMillis()
                    if (now - lastTapAt <= 420L) {
                        interact(feed = true)
                        lastTapAt = 0L
                    } else {
                        interact(feed = false)
                        lastTapAt = now
                    }
                }
            }
            else -> Unit
        }
        return true
    }

    private fun interact(feed: Boolean) {
        val now = System.currentTimeMillis()
        state = (if (feed) state.fed() else state.patted()).copy(updatedAtMs = now)
        saveState()
        petView?.state = state
        petView?.react(if (feed) "好吃！" else "摸摸~")
        updateNotification()
    }

    private fun createChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "桌宠", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "桌宠运行时的常驻通知"
                    setShowBadge(false)
                },
            )
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("桌宠运行中")
            .setContentText("Lv.${state.level} · ${state.moodLabel()}")
            .setOngoing(true)
            .setSilent(true)
            .build()

    private fun updateNotification() {
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, buildNotification())
        }
    }

    private fun file(name: String): File = File(filesDir, name)

    private fun readFile(name: String): String? = runCatching {
        val f = file(name)
        if (f.exists()) f.readText() else null
    }.getOrNull()

    private fun saveState() {
        runCatching { file(STATE_FILE).writeText(state.encode()) }
    }

    private fun readPosition() {
        val parts = readFile(POS_FILE)?.split(",")
        posX = parts?.getOrNull(0)?.trim()?.toIntOrNull() ?: 0
        posY = parts?.getOrNull(1)?.trim()?.toIntOrNull() ?: 300
    }

    private fun savePosition() {
        runCatching { file(POS_FILE).writeText("$posX,$posY") }
    }

    companion object {
        const val ACTION_START = "com.wdsdgjx1.ds.pet.START"
        const val ACTION_STOP = "com.wdsdgjx1.ds.pet.STOP"
        const val ACTION_FEED = "com.wdsdgjx1.ds.pet.FEED"
        const val ACTION_PAT = "com.wdsdgjx1.ds.pet.PAT"
        private const val CHANNEL_ID = "ds_pet"
        private const val NOTIF_ID = 4202
        private const val STATE_FILE = "pet_state.txt"
        private const val POS_FILE = "pet_pos.txt"

        /** 服务是否在运行（仅进程内有效，重启后以实际服务状态为准）。 */
        @Volatile
        var running: Boolean = false
            private set

        /** 读取持久化的桌宠状态（已按经过的时间衰减），用于页面展示。 */
        fun readState(context: Context): PetState {
            val text = runCatching {
                val f = File(context.filesDir, STATE_FILE)
                if (f.exists()) f.readText() else null
            }.getOrNull()
            return PetState.decode(text).decayedTo(System.currentTimeMillis())
        }
    }
}
