package com.aftab.curioalarm.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aftab.curioalarm.Graph
import com.aftab.curioalarm.R
import com.aftab.curioalarm.alarm.AlarmService
import com.aftab.curioalarm.data.Alarm
import com.aftab.curioalarm.tools.StopwatchController
import com.aftab.curioalarm.tools.TimerController
import java.time.LocalTime
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val requestedTab = mutableIntStateOf(-1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedTab.intValue = tabExtra(intent)
        enableEdgeToEdge()
        setContent {
            val openTab = requestedTab.intValue
            // Theme choice is persisted; CurioTheme restyles everything (incl. system bars).
            var themeMode by remember { mutableStateOf(ThemePrefs.load(this@MainActivity)) }
            CurioTheme(themeMode) {
                CurioRoot(
                    themeMode = themeMode,
                    requestedTab = openTab,
                    onTabConsumed = { requestedTab.intValue = -1 },
                    onThemeChange = {
                        themeMode = it
                        ThemePrefs.save(this@MainActivity, it)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTab.intValue = tabExtra(intent)
    }

    override fun onResume() {
        super.onResume()
        // If an alarm is ringing, always bring the challenge screen back.
        if (AlarmService.ringing.value != null) openRingScreen()
    }

    private fun openRingScreen() {
        startActivity(
            Intent(this, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
    }

    companion object {
        const val EXTRA_TAB = "curio_tab"
        const val TAB_ALARMS = 0
        const val TAB_STOPWATCH = 1
        const val TAB_TIMER = 2

        fun tabExtra(intent: Intent?): Int = intent?.getIntExtra(EXTRA_TAB, -1) ?: -1
    }
}

@Composable
private fun CurioRoot(
    themeMode: ThemeMode,
    requestedTab: Int,
    onTabConsumed: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    vm: AlarmViewModel = viewModel()
) {
    val ctx = LocalContext.current
    val activity = ctx as ComponentActivity
    val alarms by vm.alarms.collectAsState()

    var perms by remember { mutableStateOf(Permissions.status(ctx)) }
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) perms = Permissions.status(ctx)
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    // Notification permission (Android 13+): ask once automatically; afterwards the
    // permission card on Home is the way in (no dialog spam on every launch).
    val prefs = remember { ctx.getSharedPreferences("curio_ui", Context.MODE_PRIVATE) }
    var openSettingsOnDeny by remember { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        perms = Permissions.status(ctx)
        if (!granted && openSettingsOnDeny) Permissions.open(ctx, PermissionKind.NOTIFICATIONS)
        openSettingsOnDeny = false
    }
    LaunchedEffect(Unit) {
        // Only after the consent step. First launch asks from the setup screen, not here.
        if (OnboardingPrefs.isDone(ctx) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !perms.notifications &&
            !prefs.getBoolean("notif_asked", false)
        ) {
            prefs.edit().putBoolean("notif_asked", true).apply()
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // If an alarm starts ringing while the app is open, jump straight to the challenge.
    val ringingId by AlarmService.ringing.collectAsState()
    LaunchedEffect(ringingId) {
        if (ringingId != null) {
            ctx.startActivity(
                Intent(ctx, AlarmActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        }
    }

    var intro by remember {
        mutableStateOf(if (OnboardingPrefs.isDone(ctx)) null else IntroMode.FIRST_RUN)
    }

    // Selected section: 0 = Alarms, 1 = Stopwatch, 2 = Timer, 3 = Settings. Survives process death.
    var tab by rememberSaveable { mutableIntStateOf(if (requestedTab in 0..3) requestedTab else 0) }
    LaunchedEffect(requestedTab) {
        if (requestedTab in 0..3) {
            tab = requestedTab
            onTabConsumed()
        }
    }

    // Editor state lives here so it survives process death:
    //  -1 = closed, 0 = new alarm, >0 = editing that stored alarm.
    var editorAlarmId by rememberSaveable { mutableIntStateOf(-1) }
    var editorSession by rememberSaveable { mutableIntStateOf(0) }
    var newHour by rememberSaveable { mutableIntStateOf(7) }
    var newMinute by rememberSaveable { mutableIntStateOf(0) }

    val editorInitial: Alarm? = when {
        editorAlarmId > 0 -> alarms.firstOrNull { it.id == editorAlarmId }
        editorAlarmId == 0 -> Alarm(hour = newHour, minute = newMinute)
        else -> null
    }
    val editorVisible = editorInitial != null

    // Keep the last shown alarm around so the exit animation animates the real content
    // instead of a blank surface.
    var lastShown by remember { mutableStateOf<Alarm?>(null) }
    LaunchedEffect(editorInitial) { if (editorInitial != null) lastShown = editorInitial }
    val displayAlarm = editorInitial ?: lastShown

    fun openEditor(alarm: Alarm) {
        if (alarm.id == 0) {
            newHour = alarm.hour
            newMinute = alarm.minute
            editorAlarmId = 0
        } else {
            editorAlarmId = alarm.id
        }
        editorSession++   // fresh editor state per opening, even for the same alarm
    }

    fun closeEditor() {
        editorAlarmId = -1
        vm.cleanupSounds()
    }

    BackHandler(enabled = editorVisible) { closeEditor() }
    BackHandler(enabled = !editorVisible && tab != 0) { tab = 0 }

    Box(Modifier.fillMaxSize()) {
        // One root Scaffold: the FAB floats above the navigation bar (never over the
        // footer, which now scrolls inside each tab's content).
        Scaffold(
            containerColor = Palette.Ink,
            bottomBar = {
                Column {
                    RunningStrip(currentTab = tab, onOpen = {
                        closeEditor()
                        tab = it
                    })
                    CurioBottomNav(selected = tab, onSelect = { tab = it })
                }
            },
            floatingActionButton = {
                if (tab == 0 && !editorVisible) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            val t = LocalTime.now().plusHours(1)
                            openEditor(Alarm(hour = t.hour, minute = 0, snoozeMinutes = 9, snoozeLimit = 1))
                        },
                        containerColor = Palette.Accent,
                        contentColor = Palette.OnAccent,
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("New alarm", fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp) }
                    )
                }
            }
        ) { inner ->
            when (tab) {
                0 -> HomeScreen(
                    alarms = alarms,
                    perms = perms,
                    onFix = { kind ->
                        if (kind == PermissionKind.NOTIFICATIONS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            openSettingsOnDeny = true
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            Permissions.open(ctx, kind)
                        }
                    },
                    onEdit = { openEditor(it) },
                    onToggle = { alarm, on -> vm.toggle(alarm, on) },
                    onQuick = { vm.quick(it) },
                    onRestorePresets = { vm.restorePresets() },
                    contentPadding = inner
                )
                1 -> StopwatchScreen(contentPadding = inner)
                2 -> TimerScreen(contentPadding = inner)
                else -> SettingsScreen(
                    themeMode = themeMode,
                    onThemeChange = onThemeChange,
                    onShowTour = { intro = IntroMode.TOUR },
                    onReviewPermissions = { intro = IntroMode.PERMISSIONS },
                    contentPadding = inner
                )
            }
        }

        AnimatedVisibility(
            visible = editorVisible,
            enter = slideInVertically(tween(320)) { it / 8 } + fadeIn(tween(280)),
            exit = slideOutVertically(tween(240)) { it / 8 } + fadeOut(tween(200))
        ) {
            displayAlarm?.let { alarm ->
                // key(): every editor opening gets its own state — fields from a previously
                // edited alarm can never leak into the next one.
                key(editorSession) {
                    AlarmEditor(
                        initial = alarm,
                        isNew = alarm.id == 0,
                        onSave = { vm.save(it); closeEditor() },
                        onDelete = { vm.delete(alarm.id); closeEditor() },
                        onClose = { closeEditor() }
                    )
                }
            }
        }

        if (intro != null && ringingId == null && !editorVisible) {
            WelcomeFlow(
                mode = intro ?: IntroMode.FIRST_RUN,
                perms = perms,
                themeMode = themeMode,
                onThemeChange = onThemeChange,
                onRequestNotifications = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        openSettingsOnDeny = true
                        prefs.edit().putBoolean("notif_asked", true).apply()
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        Permissions.open(ctx, PermissionKind.NOTIFICATIONS)
                    }
                },
                onOpenPermission = { Permissions.open(ctx, it) },
                onFinished = {
                    if (intro == IntroMode.FIRST_RUN) {
                        OnboardingPrefs.acceptConsent(ctx)
                        OnboardingPrefs.markDone(ctx)
                    }
                    intro = null
                }
            )
        }
    }
}

/**
 * The in-app version of the shade: a running timer or stopwatch stays visible on the
 * other tabs, and a tap opens that section. Hidden on the section that already shows it.
 */
@Composable
private fun RunningStrip(currentTab: Int, onOpen: (Int) -> Unit) {
    val timer by Graph.timer.state.collectAsState()
    val watch by Graph.stopwatch.state.collectAsState()
    val showTimer = timer.mode != TimerController.Mode.IDLE &&
        timer.mode != TimerController.Mode.RINGING &&
        currentTab != MainActivity.TAB_TIMER
    val showWatch = watch.mode != StopwatchController.Mode.IDLE &&
        currentTab != MainActivity.TAB_STOPWATCH
    if (!showTimer && !showWatch) return

    var tick by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val ticking = timer.mode == TimerController.Mode.RUNNING || watch.mode == StopwatchController.Mode.RUNNING
    LaunchedEffect(ticking, timer.endElapsed, watch.startElapsed) {
        if (!ticking) return@LaunchedEffect
        while (true) {
            tick = SystemClock.elapsedRealtime()
            delay(100)
        }
    }

    Column(Modifier.fillMaxWidth().background(Palette.Surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Outline))
        if (showTimer) {
            val remaining = if (timer.mode == TimerController.Mode.RUNNING) {
                (timer.endElapsed - tick).coerceAtLeast(0L)
            } else {
                timer.remainingMillis
            }
            val label = timer.label.ifBlank { "Timer" }
            val time = if (timer.mode == TimerController.Mode.PAUSED) {
                "Paused · " + Fmt.countdown(remaining)
            } else {
                Fmt.countdown(remaining)
            }
            StripRow(label, time) { onOpen(MainActivity.TAB_TIMER) }
        }
        if (showWatch) {
            val elapsed = if (watch.mode == StopwatchController.Mode.RUNNING) {
                watch.accumulated + (tick - watch.startElapsed).coerceAtLeast(0L)
            } else {
                watch.accumulated
            }
            val time = if (watch.mode == StopwatchController.Mode.PAUSED) {
                "Paused · " + Fmt.stopwatch(elapsed)
            } else {
                Fmt.stopwatch(elapsed)
            }
            StripRow("Stopwatch", time) { onOpen(MainActivity.TAB_STOPWATCH) }
        }
    }
}

@Composable
private fun StripRow(label: String, time: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(
            time,
            color = Palette.Text,
            fontSize = 16.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium
        )
    }
}

/** Four sections, each with its own screen: Alarms · Stopwatch · Timer · Settings. */
@Composable
private fun CurioBottomNav(selected: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        Triple("Alarms", R.drawable.ic_tab_alarms, 0),
        Triple("Stopwatch", R.drawable.ic_tab_stopwatch, 1),
        Triple("Timer", R.drawable.ic_tab_timer, 2),
        Triple("Settings", R.drawable.ic_tab_settings, 3)
    )
    NavigationBar(
        containerColor = Palette.Surface,
        contentColor = Palette.Muted,
        tonalElevation = 0.dp
    ) {
        items.forEach { (title, icon, index) ->
            NavigationBarItem(
                selected = selected == index,
                onClick = { onSelect(index) },
                icon = {
                    Icon(
                        painterResource(icon),
                        contentDescription = title,
                        modifier = Modifier.size(23.dp)
                    )
                },
                label = { Text(title, fontSize = 11.sp, letterSpacing = 0.3.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Palette.OnAccent,
                    selectedTextColor = Palette.Accent,
                    indicatorColor = Palette.Accent,
                    unselectedIconColor = Palette.Muted,
                    unselectedTextColor = Palette.Muted
                )
            )
        }
    }
}
