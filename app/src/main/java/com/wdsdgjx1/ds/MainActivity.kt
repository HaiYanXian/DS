package com.wdsdgjx1.ds

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.rememberNavController
import com.wdsdgjx1.ds.core.common.AppInfo
import com.wdsdgjx1.ds.core.common.AppLog
import com.wdsdgjx1.ds.core.designsystem.tactileClick
import com.wdsdgjx1.ds.core.common.Route
import com.wdsdgjx1.ds.core.common.StartupStage
import com.wdsdgjx1.ds.core.designsystem.DsTheme
import com.wdsdgjx1.ds.core.designsystem.ThemePresets
import com.wdsdgjx1.ds.feature.ai.AiChatScreen
import com.wdsdgjx1.ds.feature.games.Game2048Screen
import com.wdsdgjx1.ds.feature.games.GamesHubScreen
import com.wdsdgjx1.ds.feature.games.GomokuScreen
import com.wdsdgjx1.ds.feature.games.MinesScreen
import com.wdsdgjx1.ds.feature.games.AircraftScreen
import com.wdsdgjx1.ds.feature.games.HuarongScreen
import com.wdsdgjx1.ds.feature.games.SnakeScreen
import com.wdsdgjx1.ds.feature.games.SudokuScreen
import com.wdsdgjx1.ds.feature.games.TetrisScreen
import com.wdsdgjx1.ds.feature.games.XiangqiScreen
import com.wdsdgjx1.ds.feature.home.CONTACT_EMAIL
import com.wdsdgjx1.ds.feature.home.CustomizationScreen
import com.wdsdgjx1.ds.feature.home.HomeScreen
import com.wdsdgjx1.ds.feature.home.imagePermissionGranted
import com.wdsdgjx1.ds.feature.home.SettingsScreen
import com.wdsdgjx1.ds.feature.home.StartupContent
import com.wdsdgjx1.ds.feature.home.AlbumBackground
import com.wdsdgjx1.ds.feature.home.CustomQuoteItem
import com.wdsdgjx1.ds.feature.home.StartupViewModel
import com.wdsdgjx1.ds.feature.music.MusicScreen
import com.wdsdgjx1.ds.feature.overlay.OverlayScreen
import com.wdsdgjx1.ds.feature.overlay.OverlayService
import com.wdsdgjx1.ds.feature.overlay.PetService
import com.wdsdgjx1.ds.feature.tools.CacheCleanerScreen
import com.wdsdgjx1.ds.feature.tools.CountdownScreen
import com.wdsdgjx1.ds.feature.tools.CalculatorScreen
import com.wdsdgjx1.ds.feature.tools.DictionaryScreen
import com.wdsdgjx1.ds.feature.tools.TranslateScreen
import com.wdsdgjx1.ds.feature.tools.ToolsHubScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DsApp
        setContent {
            val presetId by app.settings.themePreset.collectAsStateWithLifecycle(initialValue = "default")
            val darkMode by app.settings.darkMode.collectAsStateWithLifecycle(initialValue = 0)
            val logEnabled by app.settings.logEnabled.collectAsStateWithLifecycle(initialValue = true)
            val customPrimary by app.settings.customPrimary.collectAsStateWithLifecycle(initialValue = "")
            LaunchedEffect(logEnabled) { AppLog.enabled = logEnabled }
            val darkTheme = when (darkMode) {
                1 -> true
                2 -> false
                else -> isSystemInDarkTheme()
            }
            DsTheme(preset = ThemePresets.byId(presetId), darkTheme = darkTheme, customPrimaryHex = customPrimary) {
                AppRoot(app)
            }
        }
    }
}

@Composable
private fun AppRoot(app: DsApp) {
    val notes = remember { readUpdateNotes(app) }
    val vm: StartupViewModel = viewModel(factory = StartupViewModel.factory(app.settings, notes.versionCode))
    val stage by vm.stage.collectAsStateWithLifecycle()
    val edxLines by vm.edxLines.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()

    // 启动各阶段之间（尤其是 EDX 加载页 → 主页）用淡入淡出，不再硬切
    AnimatedContent(
        targetState = stage,
        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
        label = "appStage",
    ) { s ->
        when (s) {
            null -> Box(modifier = Modifier.fillMaxSize())
            StartupStage.HOME -> MainScaffold(app, notes)
            else -> StartupContent(
                stage = s,
                edxLines = edxLines,
                progress = progress,
                notesVersion = notes.versionCode,
                notesText = notes.zh,
                onAcceptDisclaimer = vm::acceptDisclaimer,
                onSubmitGate = vm::submitGate,
                onDismissNotes = vm::dismissNotes,
            )
        }
    }
}

/** 底部三个主页面之间的切换走轻量淡入淡出，其余路由走水平滑动。 */
private val TAB_ROUTES = setOf(Route.HOME, Route.OVERLAY_PANEL, Route.SETTINGS)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.route in TAB_ROUTES && targetState.destination.route in TAB_ROUTES

@Composable
private fun MainScaffold(app: DsApp, notes: UpdateNotes) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val presetId by app.settings.themePreset.collectAsStateWithLifecycle(initialValue = "default")
    val darkMode by app.settings.darkMode.collectAsStateWithLifecycle(initialValue = 0)
    val logEnabled by app.settings.logEnabled.collectAsStateWithLifecycle(initialValue = true)
    val subtitle by app.settings.homeSubtitle.collectAsStateWithLifecycle(initialValue = AppInfo.DEFAULT_HOME_SUBTITLE)
    val recommendOrder by app.settings.recommendOrder.collectAsStateWithLifecycle(initialValue = "")
    val orderLocked by app.settings.iconOrderLocked.collectAsStateWithLifecycle(initialValue = false)
    val fabAction by app.settings.fabAction.collectAsStateWithLifecycle(initialValue = AppInfo.FAB_ACTION_TOOLS)
    val bgColor by app.settings.backgroundColor.collectAsStateWithLifecycle(initialValue = "")
    val bgImage by app.settings.backgroundImage.collectAsStateWithLifecycle(initialValue = "")
    val miniCollapsed by app.settings.miniPlayerCollapsed.collectAsStateWithLifecycle(initialValue = false)
    val randomAlbum by app.settings.randomAlbumEnabled.collectAsStateWithLifecycle(initialValue = false)
    val randomPhotosText by app.settings.randomPhotos.collectAsStateWithLifecycle(initialValue = "")
    val randomPhotos = remember(randomPhotosText) { AlbumBackground.parsePhotoUris(randomPhotosText) }
    val overlayEnabled by app.settings.overlayEnabled.collectAsStateWithLifecycle(initialValue = true)
    val customPrimary by app.settings.customPrimary.collectAsStateWithLifecycle(initialValue = "")
    val customQuotes by app.quoteRepository.customQuotes.collectAsStateWithLifecycle(initialValue = emptyList())
    val lifecycleOwner = LocalLifecycleOwner.current
    var notifGranted by remember { mutableStateOf(notificationEnabled(context)) }
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var imagesGranted by remember { mutableStateOf(imagesGranted(context)) }
    var dateKey by remember { mutableStateOf(LocalDate.now().toString()) }
    var resumeTick by remember { mutableIntStateOf(0) }
    var albumUri by remember { mutableStateOf("") }
    fun refreshPermissions() {
        notifGranted = notificationEnabled(context)
        overlayGranted = Settings.canDrawOverlays(context)
        imagesGranted = imagesGranted(context)
        // 跨零点后回到前台要换新的一天，否则「每日一言」仍是昨天的缓存
        dateKey = LocalDate.now().toString()
        resumeTick += 1
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refreshPermissions() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // 随机照片：开启时每次回到前台重抽一张（优先用自定义随机照片，其次相册；抽不到就回退）
    LaunchedEffect(randomAlbum, imagesGranted, dateKey, resumeTick, randomPhotos) {
        albumUri = if (randomAlbum) {
            runCatching {
                AlbumBackground.pickRandom(context, seed = dateKey.hashCode() * 31 + resumeTick, customUris = randomPhotos)
            }.getOrNull().orEmpty()
        } else {
            ""
        }
    }

    // 悬浮窗功能总开关：关掉后立刻停掉正在跑的悬浮窗与桌宠；同时轮询真实服务状态给设置页显示
    var panelRunning by remember { mutableStateOf(false) }
    var petRunning by remember { mutableStateOf(false) }
    LaunchedEffect(overlayEnabled) {
        if (!overlayEnabled) {
            runCatching {
                context.startService(Intent(context, OverlayService::class.java).setAction(OverlayService.ACTION_STOP))
                context.stopService(Intent(context, OverlayService::class.java))
                context.startService(Intent(context, PetService::class.java).setAction(PetService.ACTION_STOP))
                context.stopService(Intent(context, PetService::class.java))
            }
        }
        while (true) {
            panelRunning = overlayEnabled && serviceRunning(context, OverlayService::class.java)
            petRunning = overlayEnabled && PetService.running
            delay(1_500L)
        }
    }

    var quoteText by remember { mutableStateOf("加载中…") }
    LaunchedEffect(dateKey) {
        quoteText = runCatching { app.quoteRepository.todayQuote(dateKey) }.getOrElse {
            AppLog.e("Home", "每日一言加载失败", it)
            "今日一言加载失败，点一下换一句"
        }
    }

    var showFabDialog by remember { mutableStateOf(false) }
    val navRoutes = listOf(Route.HOME, Route.OVERLAY_PANEL, Route.SETTINGS)
    val selectedIndex = navRoutes.indexOf(currentRoute).coerceAtLeast(0)
    val showBottomBar = currentRoute == Route.HOME || currentRoute == Route.OVERLAY_PANEL || currentRoute == Route.SETTINGS

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                Column {
                    MiniMusicBar(
                        collapsed = miniCollapsed,
                        onToggleCollapse = { scope.launch { app.settings.setMiniPlayerCollapsed(!miniCollapsed) } },
                        onOpenMusic = { navController.navigate(Route.MUSIC_HOME) { launchSingleTop = true } },
                    )
                    DsBottomNavBar(
                        selectedIndex = selectedIndex,
                        onSelect = { index ->
                            val target = navRoutes[index]
                            if (currentRoute != target) {
                                // tab 间切换统一回退到首页并保存/恢复各 tab 状态，避免返回栈无限增长
                                navController.navigate(target) {
                                    popUpTo(Route.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == Route.HOME) {
                FabButton(onClick = { showFabDialog = true })
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            NavHost(
                navController = navController,
                startDestination = Route.HOME,
                // 默认的导航过渡是 700ms 全屏淡入淡出，退出时像卡了一下；改成短促的滑出 + 淡出
                enterTransition = {
                    if (isTabSwitch()) fadeIn(tween(160))
                    else slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 8 } + fadeIn(tween(200))
                },
                exitTransition = {
                    if (isTabSwitch()) fadeOut(tween(140))
                    else fadeOut(tween(140))
                },
                popEnterTransition = {
                    if (isTabSwitch()) fadeIn(tween(160))
                    else slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 8 } + fadeIn(tween(200))
                },
                popExitTransition = {
                    if (isTabSwitch()) fadeOut(tween(140))
                    else slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(170))
                },
            ) {
                composable(Route.HOME) {
                    HomeScreen(
                        subtitle = subtitle,
                        quoteText = quoteText,
                        onNextQuote = { scope.launch { quoteText = runCatching { app.quoteRepository.nextQuote(dateKey) }.getOrElse { quoteText } } },
                        notesVersion = notes.versionCode,
                        notesText = notes.zh,
                        recommendOrder = recommendOrder,
                        orderLocked = orderLocked,
                        backgroundImageUri = albumUri.ifBlank { bgImage },
                        backgroundColorHex = bgColor,
                        onToggleOrderLock = { scope.launch { app.settings.setIconOrderLocked(!orderLocked) } },
                        onReorder = { order -> scope.launch { app.settings.setRecommendOrder(order) } },
                        onOpenRoute = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onOpenCustomization = { navController.navigate(Route.CUSTOMIZATION) { launchSingleTop = true } },
                        onOpenSuggestion = { openSuggestionMail(context) },
                    )
                }
                composable(Route.SETTINGS) {
                    SettingsScreen(
                        darkModeValue = darkMode,
                        onDarkModeChange = { v -> scope.launch { app.settings.setDarkMode(v) } },
                        logEnabled = logEnabled,
                        onLogEnabledChange = { v -> scope.launch { app.settings.setLogEnabled(v) } },
                        onResetStartup = {
                            scope.launch {
                                app.settings.setDisclaimerAccepted(false)
                                app.settings.setGatePassed(false)
                                app.settings.setUpdateNotesSeenVersion(0)
                            }
                        },
                        notificationGranted = notifGranted,
                        overlayGranted = overlayGranted,
                        imagesGranted = imagesGranted,
                        onRequestNotification = {
                            if (Build.VERSION.SDK_INT >= 33) notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else refreshPermissions()
                        },
                        onOpenOverlaySettings = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()))
                            }
                        },
                        onOpenCacheCleaner = { navController.navigate(Route.TOOL_CACHE) { launchSingleTop = true } },
                        overlayEnabled = overlayEnabled,
                        onOverlayEnabledChange = { v -> scope.launch { app.settings.setOverlayEnabled(v) } },
                        panelRunning = panelRunning,
                        onPanelToggle = { want ->
                            if (want) {
                                if (!Settings.canDrawOverlays(context)) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()),
                                        )
                                    }
                                } else {
                                    runCatching {
                                        context.startForegroundService(
                                            Intent(context, OverlayService::class.java).setAction(OverlayService.ACTION_START),
                                        )
                                    }
                                }
                            } else {
                                runCatching {
                                    context.startService(Intent(context, OverlayService::class.java).setAction(OverlayService.ACTION_STOP))
                                    context.stopService(Intent(context, OverlayService::class.java))
                                }
                            }
                        },
                        petRunning = petRunning,
                        onPetToggle = { want ->
                            if (want) {
                                if (!Settings.canDrawOverlays(context)) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()),
                                        )
                                    }
                                } else {
                                    runCatching {
                                        context.startForegroundService(
                                            Intent(context, PetService::class.java).setAction(PetService.ACTION_START),
                                        )
                                    }
                                }
                            } else {
                                runCatching {
                                    context.startService(Intent(context, PetService::class.java).setAction(PetService.ACTION_STOP))
                                    context.stopService(Intent(context, PetService::class.java))
                                }
                            }
                        },
                        presetName = ThemePresets.byId(presetId).let { "${it.nameZh} / ${it.nameEn}" },
                        customPrimary = customPrimary,
                        backgroundColor = bgColor,
                        randomPhotosEnabled = randomAlbum,
                        customPhotoCount = randomPhotos.size,
                        onOpenCustomization = { navController.navigate(Route.CUSTOMIZATION) { launchSingleTop = true } },
                    )
                }
                composable(Route.OVERLAY_PANEL) {
                    OverlayScreen(
                        overlayEnabled = overlayEnabled,
                        onOpenAi = { navController.navigate(Route.AI_CHAT) { launchSingleTop = true } },
                    )
                }
                composable(Route.CUSTOMIZATION) {
                    CustomizationScreen(
                        presetId = presetId,
                        subtitle = subtitle,
                        backgroundColor = bgColor,
                        backgroundImage = bgImage,
                        randomAlbumEnabled = randomAlbum,
                        randomPhotos = randomPhotos,
                        customPrimary = customPrimary,
                        customQuotes = customQuotes.map { CustomQuoteItem(id = it.id, text = it.content) },
                        onSelectPreset = { id -> scope.launch { app.settings.setThemePreset(id) } },
                        onRandomAlbumChange = { v -> scope.launch { app.settings.setRandomAlbumEnabled(v) } },
                        onRandomPhotosChange = { list ->
                            scope.launch { app.settings.setRandomPhotos(AlbumBackground.joinPhotoUris(list)) }
                        },
                        onSubtitleChange = { v -> scope.launch { app.settings.setHomeSubtitle(v) } },
                        onBackgroundColorChange = { v -> scope.launch { app.settings.setBackgroundColor(v) } },
                        onBackgroundImageChange = { v -> scope.launch { app.settings.setBackgroundImage(v) } },
                        onCustomPrimaryChange = { v -> scope.launch { app.settings.setCustomPrimary(v) } },
                        onAddQuote = { text -> scope.launch { runCatching { app.quoteRepository.addCustom(text) } } },
                        onRemoveQuote = { id -> scope.launch { runCatching { app.quoteRepository.removeCustom(id) } } },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Route.GAMES_HUB) {
                    GamesHubScreen(onOpen = { navController.navigate(it) })
                }
                composable(Route.GAME_2048) { Game2048Screen(dao = app.database.gameDao(), onBack = { navController.popBackStack() }) }
                composable(Route.TOOLS_HUB) {
                    ToolsHubScreen(onOpen = { navController.navigate(it) })
                }
                composable(Route.AI_CHAT) {
                    AiChatScreen(
                        settings = app.settings,
                        tokenUsageDao = app.database.tokenUsageDao(),
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Route.MUSIC_HOME) {
                    MusicScreen(onBack = { navController.popBackStack() })
                }
                // 占位路由（参数匹配用）
                composable("games_chess?mode={mode}&difficulty={difficulty}") {
                    XiangqiScreen(dao = app.database.gameDao(), onBack = { navController.popBackStack() })
                }
                composable("games_gomoku?mode={mode}&difficulty={difficulty}") {
                    GomokuScreen(dao = app.database.gameDao(), onBack = { navController.popBackStack() })
                }
                composable("games_sudoku?difficulty={difficulty}") {
                    SudokuScreen(dao = app.database.gameDao(), onBack = { navController.popBackStack() })
                }
                composable("games_mines?w={w}&h={h}&mines={mines}") {
                    MinesScreen(dao = app.database.gameDao(), onBack = { navController.popBackStack() })
                }
                composable(Route.GAME_TETRIS) {
                    TetrisScreen(dao = app.database.gameDao(), onBack = { navController.popBackStack() })
                }
                composable(Route.GAME_HUARONG) {
                    HuarongScreen(dao = app.database.gameDao(), onBack = { navController.popBackStack() })
                }
                composable(Route.GAME_SNAKE) {
                    SnakeScreen(dao = app.database.gameDao(), onBack = { navController.popBackStack() })
                }
                composable(Route.GAME_AIRCRAFT) {
                    AircraftScreen(dao = app.database.gameDao(), onBack = { navController.popBackStack() })
                }
                composable(Route.TOOL_CACHE) {
                    CacheCleanerScreen(onBack = { navController.popBackStack() })
                }
                composable(Route.TOOL_MATH) {
                    CalculatorScreen(onBack = { navController.popBackStack() })
                }
                composable(Route.TOOL_TRANSLATE) {
                    TranslateScreen(onBack = { navController.popBackStack() })
                }
                composable(Route.TOOL_DICTIONARY) {
                    DictionaryScreen(onBack = { navController.popBackStack() })
                }
                composable(Route.TOOL_COUNTDOWN) {
                    CountdownScreen(repo = app.countdownRepository, onBack = { navController.popBackStack() })
                }
            }
        }
    }

    if (showFabDialog) {
        val options = listOf(
            AppInfo.FAB_ACTION_OVERLAY to "悬浮窗",
            AppInfo.FAB_ACTION_MUSIC to "音乐",
            AppInfo.FAB_ACTION_TOOLS to "工具",
        )
        AlertDialog(
            onDismissRequest = { showFabDialog = false },
            title = { Text("快捷入口（<>）") },
            text = {
                Column {
                    Text("选择默认快捷入口并立即打开：", style = MaterialTheme.typography.bodySmall)
                    options.forEach { (action, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                scope.launch { app.settings.setFabAction(action) }
                                showFabDialog = false
                                val route = when (action) {
                                    AppInfo.FAB_ACTION_OVERLAY -> Route.OVERLAY_PANEL
                                    AppInfo.FAB_ACTION_MUSIC -> Route.MUSIC_HOME
                                    else -> Route.TOOLS_HUB
                                }
                                navController.navigate(route) { launchSingleTop = true }
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = fabAction == action, onClick = null)
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFabDialog = false }) { Text("关闭") }
            },
        )
    }
}

@Composable
private fun DsBottomNavBar(selectedIndex: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        "▦" to "功能",
        "◉" to "悬浮窗",
        "⚙" to "设置",
    )
    val primary = MaterialTheme.colorScheme.primary
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEachIndexed { index, (glyph, label) ->
                val selected = index == selectedIndex
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .tactileClick(role = Role.Tab) { onSelect(index) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(glyph, color = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = if (selected) onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMusicBar(collapsed: Boolean, onToggleCollapse: () -> Unit, onOpenMusic: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        color = primary.copy(alpha = 0.08f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (collapsed) 4.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("♪", color = primary, fontSize = 15.sp)
            if (!collapsed) {
                Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenMusic)) {
                    Text("迷你音乐播放条", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "点击进入音乐页（本地音频 / 通知栏控制）",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            Text(
                text = if (collapsed) "▲" else "▼",
                color = primary,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onToggleCollapse).padding(8.dp),
            )
        }
    }
}

@Composable
private fun FabButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("<>", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

private fun openSuggestionMail(context: Context) {
    runCatching {
        val intent = Intent(Intent.ACTION_SENDTO, "mailto:$CONTACT_EMAIL".toUri()).apply {
            putExtra(Intent.EXTRA_SUBJECT, "DS工具箱建议反馈")
        }
        context.startActivity(intent)
    }
}

private fun notificationEnabled(context: Context): Boolean =
    runCatching { context.getSystemService(NotificationManager::class.java).areNotificationsEnabled() }.getOrDefault(false)

private fun imagesGranted(context: Context): Boolean = imagePermissionGranted(context)

private fun serviceRunning(context: Context, cls: Class<*>): Boolean = runCatching {
    val cm = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    @Suppress("DEPRECATION")
    cm.getRunningServices(Int.MAX_VALUE).any { it.service.className == cls.name }
}.getOrDefault(false)
