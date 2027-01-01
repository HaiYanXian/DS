package com.wdsdgjx1.ds.feature.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.wdsdgjx1.ds.core.data.db.OverlayDao
import com.wdsdgjx1.ds.core.data.db.OverlayPositionEntity
import com.wdsdgjx1.ds.feature.music.MusicService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import com.wdsdgjx1.ds.core.common.AppLog
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking

/** 供 app 层注入的依赖（Room DAO / Token 统计）。 */
object OverlayDeps {
    @Volatile
    var overlayDao: OverlayDao? = null
    @Volatile
    var tokenTotalProvider: (suspend () -> Int)? = null
}

/**
 * 悬浮窗迷你控制面板（specialUse 前台服务）：系统授权后由用户主动开启；
 * 支持拖拽贴边、位置记忆（Room overlay_position）、迷你菜单、音乐播放/暂停、Token 卡片；
 * 关闭后 onDestroy 立即移除视图并释放 MediaController（5 秒内）。
 */
class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var panel: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var controller: MediaController? = null
    private var tokenText: TextView? = null
    private var musicBtn: TextView? = null
    private var rootView: LinearLayout? = null
    private var titleView: TextView? = null
    private var toggleBtn: TextView? = null
    private var bodyView: LinearLayout? = null
    private var resizeHandle: TextView? = null
    private var collapsed = false
    private var expandedW = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val persistQueue = Channel<OverlayPositionEntity>(Channel.CONFLATED)
    @Volatile private var pendingPersist: OverlayPositionEntity? = null

    override fun onCreate() {
        super.onCreate()
        // 先 startForeground 再校验权限：Android 8+ 上 startForegroundService 后 5 秒内不 startForeground 会抛 RemoteServiceException
        showForegroundNotification()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(WindowManager::class.java)
        showPanel()
        connectMusicController()
        scope.launch {
            // 串行写库，只落最新一份，避免旧状态覆盖新状态
            launch {
                for (entity in persistQueue) {
                    withContext(Dispatchers.IO) {
                        runCatching { OverlayDeps.overlayDao?.upsert(entity) }
                            .onFailure { AppLog.e(TAG, "悬浮窗位置写入失败", it) }
                    }
                    if (pendingPersist === entity) pendingPersist = null
                }
            }
            loadSavedState()
            loadTokenUsage()
            while (isActive) {
                val c = controller
                val label = if (c?.isPlaying == true) "♪ 暂停音乐" else "♪ 播放音乐"
                if (musicBtn?.text?.toString() != label) musicBtn?.text = label
                delay(600)
            }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun showForegroundNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "悬浮窗", NotificationManager.IMPORTANCE_LOW))
        }
        val closeIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("DS 悬浮窗运行中")
            .setContentText("点此面板可关闭悬浮窗与释放服务")
            .setOngoing(true)
            .addAction(0, "关闭悬浮窗", closeIntent)
            .build()
        runCatching {
            ServiceCompat.startForeground(this, NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        }.onFailure {
            runCatching { startForeground(NOTIF_ID, notif) }
        }
    }

    private fun makeButton(text: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(Color.parseColor("#212529"))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(12), dp(10), dp(12))
            minHeight = dp(48)
            setOnClickListener { onClick() }
        }

    private fun showPanel() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#F5FFFFFF"))
                setStroke(dp(1), Color.parseColor("#33000000"))
            }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleView = TextView(this).apply {
            text = "DS 悬浮窗"
            textSize = 13f
            setTextColor(Color.parseColor("#3B6EF5"))
            setTypeface(typeface, Typeface.BOLD)
        }
        toggleBtn = TextView(this).apply {
            text = "收起"
            textSize = 12f
            setTextColor(Color.parseColor("#3B6EF5"))
            gravity = Gravity.CENTER
            setOnClickListener { setCollapsed(!collapsed) }
        }
        header.addView(titleView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        header.addView(toggleBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })

        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tokenText = TextView(this).apply {
            text = "Token：加载中…"
            textSize = 11f
            setTextColor(Color.parseColor("#495057"))
            setPadding(0, dp(2), 0, dp(4))
        }
        musicBtn = makeButton("♪ 播放音乐") { toggleMusic() }
        val openBtn = makeButton("▦ 打开工具箱") { openApp() }
        val closeBtn = makeButton("✕ 关闭悬浮窗") { stopSelf() }
        body.addView(tokenText)
        body.addView(musicBtn)
        body.addView(openBtn)
        body.addView(closeBtn)
        bodyView = body

        // 拖动右下角可调大小
        resizeHandle = TextView(this).apply {
            text = "◢"
            textSize = 12f
            setTextColor(Color.parseColor("#803B6EF5"))
            gravity = Gravity.CENTER
            contentDescription = "拖动调整悬浮窗大小"
        }

        rootView = root
        root.addView(header)
        root.addView(body)
        root.addView(
            resizeHandle,
            LinearLayout.LayoutParams(dp(24), dp(24)).apply { gravity = Gravity.END },
        )

        expandedW = dp(DEFAULT_WIDTH_DP)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(8)
            y = dp(160)
        }
        params = lp
        attachDrag(root)
        attachDrag(header)
        resizeHandle?.let { attachResize(it) }
        runCatching { windowManager.addView(root, lp) }.onFailure { stopSelf(); return }
        panel = root
        applyLayout(animate = false)
    }

    /** 收起/展开：收起后只剩一个小胶囊（标题 + 展开按钮），展开后恢复上次尺寸。 */
    private fun setCollapsed(value: Boolean) {
        if (collapsed == value) return
        collapsed = value
        applyLayout(animate = true)
        persistState()
    }

    private fun applyLayout(animate: Boolean) {
        val v = panel ?: return
        val lp = params ?: return
        bodyView?.visibility = if (collapsed) View.GONE else View.VISIBLE
        resizeHandle?.visibility = if (collapsed) View.GONE else View.VISIBLE
        titleView?.text = if (collapsed) "DS" else "DS 悬浮窗"
        toggleBtn?.text = if (collapsed) "展开" else "收起"
        toggleBtn?.contentDescription = if (collapsed) "展开悬浮窗" else "收起悬浮窗"
        // 收起态用紧凑内边距与字号，胶囊明显变小，且两段文字各自留白不重叠
        rootView?.setPadding(
            if (collapsed) dp(8) else dp(12),
            if (collapsed) dp(4) else dp(10),
            if (collapsed) dp(8) else dp(12),
            if (collapsed) dp(4) else dp(6),
        )
        titleView?.textSize = if (collapsed) 11f else 13f
        toggleBtn?.textSize = if (collapsed) 10f else 12f
        toggleBtn?.setPadding(
            if (collapsed) dp(5) else dp(8),
            if (collapsed) dp(2) else dp(6),
            if (collapsed) dp(5) else dp(8),
            if (collapsed) dp(2) else dp(6),
        )
        toggleBtn?.minWidth = if (collapsed) dp(30) else dp(44)
        toggleBtn?.minHeight = if (collapsed) dp(24) else dp(36)
        (toggleBtn?.layoutParams as? LinearLayout.LayoutParams)?.let { lpBtn ->
            lpBtn.marginStart = if (collapsed) dp(6) else dp(8)
            toggleBtn?.layoutParams = lpBtn
        }
        toggleBtn?.background = GradientDrawable().apply {
            cornerRadius = dp(if (collapsed) 8 else 10).toFloat()
            setColor(Color.parseColor("#1F3B6EF5"))
        }
        lp.width = when {
            collapsed -> WindowManager.LayoutParams.WRAP_CONTENT
            expandedW > 0 -> expandedW
            else -> dp(DEFAULT_WIDTH_DP)
        }
        // 高度始终自适应内容（旧版本存过的矮高度会把下面两个按钮裁掉）
        lp.height = WindowManager.LayoutParams.WRAP_CONTENT
        clampToScreen(lp)
        runCatching { windowManager.updateViewLayout(v, lp) }
        if (animate) {
            v.animate().cancel()
            v.alpha = 0.82f
            v.animate().alpha(1f).setDuration(160).start()
        }
    }

    private fun clampToScreen(lp: WindowManager.LayoutParams) {
        val m = resources.displayMetrics
        val w = if (lp.width > 0) lp.width else dp(MIN_WIDTH_DP)
        val h = if (lp.height > 0) lp.height else dp(MIN_HEIGHT_DP)
        lp.x = lp.x.coerceIn(0, (m.widthPixels - w).coerceAtLeast(0))
        lp.y = lp.y.coerceIn(0, (m.heightPixels - h).coerceAtLeast(0))
    }

    /** 右下角拖拽手柄：改变展开态尺寸，限幅后写入 Room。 */
    private fun attachResize(handle: View) {
        var downX = 0f
        var startW = 0
        handle.setOnTouchListener { _, e ->
            val v = panel ?: return@setOnTouchListener false
            val lp = params ?: return@setOnTouchListener false
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    startW = if (lp.width > 0) lp.width else v.width.coerceAtLeast(dp(MIN_WIDTH_DP))
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val m = resources.displayMetrics
                    val maxW = (m.widthPixels - dp(8)).coerceAtLeast(dp(MIN_WIDTH_DP))
                    val newW = (startW + (e.rawX - downX)).toInt().coerceIn(dp(MIN_WIDTH_DP), maxW)
                    lp.width = newW
                    expandedW = newW
                    runCatching { windowManager.updateViewLayout(v, lp) }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    clampToScreen(lp)
                    runCatching { windowManager.updateViewLayout(v, lp) }
                    persistState()
                    true
                }
                else -> false
            }
        }
    }

    private fun attachDrag(view: View) {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        view.setOnTouchListener { v, e ->
            val lp = params ?: return@setOnTouchListener false
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    startX = lp.x
                    startY = lp.y
                    moved = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                    if (moved) {
                        lp.x = startX + dx.toInt()
                        lp.y = (startY + dy.toInt()).coerceAtLeast(0)
                        runCatching { windowManager.updateViewLayout(v, lp) }
                    }
                    moved
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (moved) {
                        snapToEdge()
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    private fun snapToEdge() {
        val v = panel ?: return
        val lp = params ?: return
        val metrics = resources.displayMetrics
        val w = v.width.coerceAtLeast(dp(120))
        val h = v.height.coerceAtLeast(dp(120))
        val edge = if (lp.x + w / 2 < metrics.widthPixels / 2) "left" else "right"
        lp.x = if (edge == "left") 0 else (metrics.widthPixels - w).coerceAtLeast(0)
        lp.y = lp.y.coerceIn(0, (metrics.heightPixels - h).coerceAtLeast(0))
        runCatching { windowManager.updateViewLayout(v, lp) }
        persistState()
    }

    private fun persistState() {
        val v = panel ?: return
        val lp = params ?: return
        val metrics = resources.displayMetrics
        val w = v.width.coerceAtLeast(dp(120))
        val edge = if (lp.x + w / 2 < metrics.widthPixels / 2) "left" else "right"
        val entity = OverlayPositionEntity(
            x = lp.x,
            y = lp.y,
            edge = edge,
            width = expandedW,
            height = 0,
            collapsed = collapsed,
        )
        pendingPersist = entity
        persistQueue.trySend(entity)
    }

    private suspend fun loadSavedState() {
        val saved = withContext(Dispatchers.IO) { runCatching { OverlayDeps.overlayDao?.get() }.getOrNull() } ?: return
        val lp = params ?: return
        val metrics = resources.displayMetrics
        val maxW = (metrics.widthPixels - dp(8)).coerceAtLeast(dp(MIN_WIDTH_DP))
        collapsed = saved.collapsed
        expandedW = if (saved.width > 0) saved.width.coerceIn(dp(MIN_WIDTH_DP), maxW) else dp(DEFAULT_WIDTH_DP)
        lp.x = saved.x
        lp.y = saved.y
        applyLayout(animate = false)
    }

    private suspend fun loadTokenUsage() {
        val total = withContext(Dispatchers.IO) {
            runCatching { OverlayDeps.tokenTotalProvider?.invoke() }.getOrNull() ?: 0
        }
        tokenText?.text = if (total > 0) "Token：$total" else "Token：0（暂无本应用 AI 调用）"
    }

    private fun connectMusicController() {
        runCatching {
            val token = SessionToken(this, ComponentName(this, MusicService::class.java))
            val future = MediaController.Builder(this, token).buildAsync()
            future.addListener(
                { runCatching { controller = future.get() } },
                { it.run() },
            )
        }
    }

    private fun toggleMusic() {
        val c = controller
        if (c == null) {
            musicBtn?.text = "♪ 音乐服务未连接"
            return
        }
        if (c.isPlaying) {
            c.pause()
        } else if (c.mediaItemCount == 0) {
            musicBtn?.text = "♪ 请先在音乐页选择曲目"
        } else {
            c.play()
        }
    }

    private fun openApp() {
        runCatching {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        panel?.let { v -> runCatching { windowManager.removeView(v) } }
        panel = null
        runCatching { controller?.release() }
        controller = null
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        scope.cancel()
        // 消费者协程已被取消，用 NonCancellable 把最后一次拖拽/缩放的位置同步落库
        val pending = pendingPersist
        pendingPersist = null
        if (pending != null) {
            runCatching {
                runBlocking {
                    withContext(NonCancellable + Dispatchers.IO) { OverlayDeps.overlayDao?.upsert(pending) }
                }
            }
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.wdsdgjx1.ds.action.OVERLAY_START"
        const val ACTION_STOP = "com.wdsdgjx1.ds.action.OVERLAY_STOP"
        const val CHANNEL_ID = "ds_overlay"
        const val NOTIF_ID = 1002
        private const val TAG = "Overlay"
        private const val DEFAULT_WIDTH_DP = 200
        private const val MIN_WIDTH_DP = 140
        private const val MIN_HEIGHT_DP = 110
    }
}
