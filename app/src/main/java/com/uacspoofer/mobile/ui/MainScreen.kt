// SCD-COR Direct integration additions.
// Copyright (c) 2026 Floxu1 (behroozuac) - SCD-COR Direct contributions only.
// SPDX-License-Identifier: AGPL-3.0-only
// The license identifier and additional terms cover SCD-COR Direct contributions only.
// Additional terms: core/direct/NOTICE.md (repository root; AGPL-3.0 sections 7(b), 7(c)).
// Pre-existing and third-party authorship, rights, and licenses are preserved.

package com.uacspoofer.mobile.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import java.util.Locale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowDown
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material3.Icon
import com.uacspoofer.mobile.core.ConnectionState
import com.uacspoofer.mobile.core.VpnController
import com.uacspoofer.mobile.engine.EngineMode
import com.uacspoofer.mobile.engine.EngineModeStore
import com.uacspoofer.mobile.engine.pow.PowEngineStore
import com.uacspoofer.mobile.engine.direct.DirectEngineStore
import com.uacspoofer.mobile.engine.pow.PowRegions
import com.uacspoofer.mobile.engine.tor.TorEngineStore
import com.uacspoofer.mobile.engine.tor.TorExitCountry
import com.uacspoofer.mobile.profiles.ProfileStore
import com.uacspoofer.mobile.profiles.ProfileLatencyCache
import com.uacspoofer.mobile.profiles.CountryMetadata
import com.uacspoofer.mobile.profiles.ProfileCountryRepository
import com.uacspoofer.mobile.profiles.ProfileEndpoint
import com.uacspoofer.mobile.profiles.ProxyProfile
import com.uacspoofer.mobile.settings.AdvancedSettingsStore
import com.uacspoofer.mobile.settings.BatterySettingsStore
import com.uacspoofer.mobile.ui.theme.AppTheme
import com.uacspoofer.mobile.ui.theme.styleTokens
import com.uacspoofer.mobile.ui.theme.UacColors
import com.uacspoofer.mobile.ui.theme.UacSniSpooferTheme
import com.uacspoofer.mobile.ui.theme.colorsFor
import com.uacspoofer.mobile.ui.theme.neonDp
import com.uacspoofer.mobile.ui.theme.orDefault
import com.uacspoofer.mobile.update.AppRelease
import com.uacspoofer.mobile.update.AppUpdateManager
import com.uacspoofer.mobile.update.UpdateCheckResult
import com.uacspoofer.mobile.update.UpdateUiState
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun MainScreen(
    state: ConnectionState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onSwitchProfile: () -> Unit,
    onMinimize: () -> Unit,
    onCloseApp: () -> Unit,
) {
    val context = LocalContext.current
    val profileStore = remember(context) { ProfileStore(context) }
    val profileLatencyCache = remember(context) { ProfileLatencyCache(context) }
    val countryRepository = remember(context) { ProfileCountryRepository.get(context) }
    val advancedSettings = remember(context) { AdvancedSettingsStore(context) }
    val batteryStore = remember(context) { BatterySettingsStore.get(context) }
    val batterySettings by batteryStore.settings.collectAsStateWithLifecycle()
    val engineModeStore = remember(context) { EngineModeStore.get(context) }
    val engineMode by engineModeStore.mode.collectAsStateWithLifecycle()
    val torEngineStore = remember(context) { TorEngineStore.get(context) }
    val torSettings by torEngineStore.settings.collectAsStateWithLifecycle()
    val powEngineStore = remember(context) { PowEngineStore.get(context) }
    val powSettings by powEngineStore.settings.collectAsStateWithLifecycle()
    val sniMakerController = remember(context.applicationContext) { SniMakerController(context) }
    val routeSpeedTestController = remember(context.applicationContext) { RouteSpeedTestController.get(context) }
    val updateManager = remember(context.applicationContext) { AppUpdateManager(context.applicationContext) }
    var selectedDestination by rememberSaveable { mutableStateOf(DrawerDestination.HOME) }
    // Where Back from PoW settings returns: Settings when opened from there, else the dashboard.
    var powSettingsBack by rememberSaveable { mutableStateOf(DrawerDestination.SETTINGS) }
    var torSettingsBack by rememberSaveable { mutableStateOf(DrawerDestination.SETTINGS) }
    var directSettingsBack by rememberSaveable { mutableStateOf(DrawerDestination.SETTINGS) }
    var xraySettingsBack by rememberSaveable { mutableStateOf(DrawerDestination.SETTINGS) }
    var connectFlowVisible by remember { mutableStateOf(false) }
    var methodPageName by rememberSaveable { mutableStateOf<String?>(null) }
    val methodPage = methodPageName?.let { n -> EngineMode.entries.firstOrNull { it.name == n } }
    val languageStore = remember(context) { LanguageStore.get(context) }
    val selectedLanguage by languageStore.language.collectAsStateWithLifecycle()
    val settingsRevision by com.uacspoofer.mobile.settings.SettingsBackup.revision.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val homeRemoteFocus = remember { HomeRemoteFocus() }
    val drawerOpen = drawerState.currentValue == DrawerValue.Open ||
        drawerState.targetValue == DrawerValue.Open
    var drawerWidthPx by remember { mutableIntStateOf(0) }
    var homeMotionEnabled by remember { mutableStateOf(true) }
    var homeProfile by remember { mutableStateOf(profileStore.selectedProfile()) }
    var homeCountry by remember { mutableStateOf(homeProfile.country) }
    var homeConfigsVisible by remember { mutableStateOf(false) }
    var homeTorCountriesVisible by remember { mutableStateOf(false) }
    var homePowCountriesVisible by remember { mutableStateOf(false) }
    var directOptionsUnlocked by rememberSaveable { mutableStateOf(false) }
    var homeConfigsLibrary by remember { mutableStateOf(profileStore.snapshot()) }
    var homeConfigLatencies by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    var updateDialogVisible by remember { mutableStateOf(false) }
    var awaitingDownloadPermission by remember { mutableStateOf<AppRelease?>(null) }
    var backPromptVisible by remember { mutableStateOf(false) }
    var backPromptConnected by remember { mutableStateOf(false) }

    suspend fun performUpdateCheck() {
        updateState = UpdateUiState.Checking
        updateState = try {
            when (val result = updateManager.checkForUpdate()) {
                UpdateCheckResult.Current -> UpdateUiState.UpToDate
                is UpdateCheckResult.Available -> {
                    updateDialogVisible = true
                    UpdateUiState.Available(result.release)
                }
            }
        } catch (error: Throwable) {
            UpdateUiState.Error(error.message ?: "Could not check GitHub Releases")
        }
    }

    DisposableEffect(sniMakerController) {
        onDispose {
            sniMakerController.close()
        }
    }
    LaunchedEffect(updateManager) {
        performUpdateCheck()
    }
    val openDrawer: () -> Unit = { drawerScope.launch { drawerState.open() } }
    val closeDrawer: () -> Unit = { drawerScope.launch { drawerState.close() } }
    val checkForUpdates: () -> Unit = {
        if (updateState != UpdateUiState.Checking && updateState !is UpdateUiState.Downloading) {
            drawerScope.launch { performUpdateCheck() }
        }
    }
    fun downloadUpdate(release: AppRelease) {
        if (updateState !is UpdateUiState.Downloading) {
            drawerScope.launch {
                updateDialogVisible = true
                updateState = UpdateUiState.Downloading(release, 0)
                updateState = try {
                    val apkUri = updateManager.downloadUpdate(release) { progress ->
                        updateState = UpdateUiState.Downloading(release, progress)
                    }
                    UpdateUiState.Ready(
                        release,
                        apkUri,
                        "The APK was saved to Downloads. Tap Install to continue.",
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    UpdateUiState.Error(error.message ?: "The update could not be downloaded", release)
                }
            }
        }
    }
    val downloadPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val release = awaitingDownloadPermission
        awaitingDownloadPermission = null
        if (release != null) {
            if (granted) downloadUpdate(release)
            else updateState = UpdateUiState.Error("Allow storage access to save the APK in Downloads.", release)
        }
    }
    val beginUpdate: (AppRelease) -> Unit = { release ->
        if (awaitingDownloadPermission == null && updateState !is UpdateUiState.Downloading) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
            ) {
                awaitingDownloadPermission = release
                updateDialogVisible = true
                downloadPermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                downloadUpdate(release)
            }
        }
    }

    
    
    
    
    LaunchedEffect(drawerState, drawerWidthPx) {
        if (drawerWidthPx <= 0) return@LaunchedEffect
        var closedOffset = Float.NaN
        snapshotFlow {
            DrawerMotionSnapshot(
                offset = drawerState.currentOffset,
                currentValue = drawerState.currentValue,
                targetValue = drawerState.targetValue,
                animationRunning = drawerState.isAnimationRunning,
            )
        }.collect { snapshot ->
            if (!snapshot.offset.isFinite()) return@collect
            val semanticallyClosed =
                snapshot.currentValue == DrawerValue.Closed &&
                    snapshot.targetValue == DrawerValue.Closed &&
                    !snapshot.animationRunning
            if (closedOffset.isNaN() && semanticallyClosed) {
                closedOffset = snapshot.offset
            }
            val fullyClosed =
                semanticallyClosed &&
                    !closedOffset.isNaN() &&
                    abs(snapshot.offset - closedOffset) <= DRAWER_CLOSED_EPSILON_PX
            if (homeMotionEnabled != fullyClosed) homeMotionEnabled = fullyClosed
        }
    }

    LaunchedEffect(engineMode, selectedDestination) {
        if (!selectedDestination.visibleFor(engineMode)) {
            selectedDestination = when (selectedDestination) {
                DrawerDestination.ADVANCED_SETTINGS,
                DrawerDestination.POW_SETTINGS,
                DrawerDestination.TOR_SETTINGS,
                DrawerDestination.DIRECT_SETTINGS,
                DrawerDestination.FOXY_SETTINGS -> DrawerDestination.SETTINGS
                DrawerDestination.URNETWORK_SETTINGS -> DrawerDestination.SETTINGS
                else -> DrawerDestination.HOME
            }
        }
        if (engineMode.isXray) {
            homeTorCountriesVisible = false
            homePowCountriesVisible = false
        } else {
            homeConfigsVisible = false
            if (engineMode.isTor) homePowCountriesVisible = false else homeTorCountriesVisible = false
        }
    }
    BackHandler(enabled = drawerState.isOpen) { closeDrawer() }
    BackHandler(enabled = drawerState.isClosed && selectedDestination != DrawerDestination.HOME) {
        selectedDestination = if (
            selectedDestination == DrawerDestination.POW_SETTINGS
        ) {
            powSettingsBack
        } else if (selectedDestination == DrawerDestination.TOR_SETTINGS) {
            torSettingsBack
        } else if (selectedDestination == DrawerDestination.DIRECT_SETTINGS) {
            directSettingsBack
        } else if (selectedDestination == DrawerDestination.ADVANCED_SETTINGS) {
            xraySettingsBack
        } else {
            DrawerDestination.HOME
        }
    }
    BackHandler(enabled = drawerState.isClosed && selectedDestination == DrawerDestination.HOME && methodPage != null) {
        methodPageName = null
    }
    BackHandler(
        enabled = drawerState.isClosed &&
            selectedDestination == DrawerDestination.HOME &&
            !homeConfigsVisible &&
            !homeTorCountriesVisible &&
            !homePowCountriesVisible &&
            methodPage == null &&
            !updateDialogVisible,
    ) {
        val connected = state == ConnectionState.CONNECTED
        if (backPromptVisible && backPromptConnected == connected) {
            backPromptVisible = false
            if (connected) onMinimize() else onCloseApp()
        } else {
            backPromptConnected = connected
            backPromptVisible = true
        }
    }

    LaunchedEffect(backPromptVisible, backPromptConnected) {
        if (backPromptVisible) {
            delay(DOUBLE_BACK_WINDOW_MS)
            backPromptVisible = false
        }
    }

    LaunchedEffect(settingsRevision) {
        if (settingsRevision == 0) return@LaunchedEffect
        homeConfigsLibrary = profileStore.snapshot()
    }

    LaunchedEffect(selectedDestination, state, settingsRevision) {
        val nextProfile = if (state == ConnectionState.CONNECTED) {
            profileStore.activeProfile() ?: profileStore.selectedProfile()
        } else {
            profileStore.selectedProfile()
        }
        homeProfile = nextProfile
        homeCountry = nextProfile.country
        val settings = advancedSettings.snapshot().validated()
        val endpoint = if (state == ConnectionState.CONNECTED) {
            profileStore.activeEndpoint()
        } else {
            null
        } ?: ProfileEndpoint(settings.primaryAddress, settings.primaryPort)
        homeCountry = countryRepository.resolve(nextProfile, endpoint).country
    }

    LaunchedEffect(drawerState.currentValue, selectedDestination, engineMode) {
        if (drawerState.currentValue != DrawerValue.Closed) return@LaunchedEffect
        if (selectedDestination != DrawerDestination.HOME) return@LaunchedEffect
        if (!KeyboardNavigationState.value) return@LaunchedEffect
        val guide = HomeGuideStore.get(context)
        if (
            HomeGuide.step(
                engineSeen = guide.engineSeen(),
                countrySeen = guide.countrySeen(),
                torMode = engineMode.isTor || engineMode.isPow,
                drawerOpen = false,
            ) != null
        ) {
            return@LaunchedEffect
        }
        delay(80)
        runCatching { homeRemoteFocus.connect.requestFocus() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        scrimColor = Color.Black.copy(alpha = 0.66f * UacColors.DrawerSurface.orDefault(Color.Black).alpha),
        drawerContent = {
            AppDrawer(
                selectedDestination = selectedDestination,
                selectedLanguage = selectedLanguage,
                drawerOpen = drawerOpen,
                onDestinationSelected = {
                    if (it == DrawerDestination.POW_SETTINGS && selectedDestination != DrawerDestination.POW_SETTINGS) {
                        powSettingsBack = if (selectedDestination == DrawerDestination.SETTINGS) DrawerDestination.SETTINGS else DrawerDestination.HOME
                    }
                    if (it == DrawerDestination.ADVANCED_SETTINGS && selectedDestination != DrawerDestination.ADVANCED_SETTINGS) {
                        xraySettingsBack = if (selectedDestination == DrawerDestination.SETTINGS) DrawerDestination.SETTINGS else DrawerDestination.HOME
                    }
                    if (it == DrawerDestination.TOR_SETTINGS && selectedDestination != DrawerDestination.TOR_SETTINGS) {
                        torSettingsBack = if (selectedDestination == DrawerDestination.SETTINGS) DrawerDestination.SETTINGS else DrawerDestination.HOME
                    }
                    if (it == DrawerDestination.DIRECT_SETTINGS && selectedDestination != DrawerDestination.DIRECT_SETTINGS) {
                        directSettingsBack = if (selectedDestination == DrawerDestination.SETTINGS) DrawerDestination.SETTINGS else DrawerDestination.HOME
                    }
                    if (it == DrawerDestination.CONFIGS && engineMode.isDirect) {
                        selectedDestination = DrawerDestination.HOME
                        homePowCountriesVisible = true
                    } else {
                        selectedDestination = it
                    }
                    closeDrawer()
                },
                onLanguageSelected = { language ->
                    languageStore.set(language)
                },
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.80f)
                    .widthIn(max = 340.dp)
                    .onSizeChanged { size ->
                        if (drawerWidthPx != size.width) drawerWidthPx = size.width
                    }
                    .padding(start = 6.dp, top = 7.dp, bottom = 7.dp),
            )
        },
    ) {
        CompositionLocalProvider(
            LocalHomePersian provides (selectedLanguage == DrawerLanguage.PERSIAN),
            LocalHomeRemoteFocus provides homeRemoteFocus,
            LocalDrawerOpen provides drawerOpen,
            LocalWideShell provides rememberWideShell(),
        ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedDestination) {
                DrawerDestination.CONFIGS -> when {
                    engineMode.isTor -> TorCountryScreen(onMenuClick = openDrawer)
                    engineMode.isPow -> PowCountryScreen(onMenuClick = openDrawer)
                    else -> ConfigsScreen(
                        onMenuClick = openDrawer,
                        connectionState = state,
                        activeProfileId = if (state == ConnectionState.CONNECTED) profileStore.activeProfile()?.id else null,
                        activeEndpoint = if (state == ConnectionState.CONNECTED) profileStore.activeEndpoint() else null,
                        onSwitchProfile = onSwitchProfile,
                    )
                }
                DrawerDestination.SNI_SCANNER -> SniScannerScreen(engineMode, onMenuClick = openDrawer)
                DrawerDestination.SNI_MAKER -> SniMakerScreen(
                    onMenuClick = openDrawer,
                    controller = sniMakerController,
                )
                DrawerDestination.ROUTE_SPEED_TEST -> RouteSpeedTestScreen(
                    controller = routeSpeedTestController,
                    onBackClick = { selectedDestination = DrawerDestination.HOME },
                )
                DrawerDestination.ENGINE_PICKER -> EnginePickerScreen(onMenuClick = openDrawer, onOpenSettings = { selectedDestination = it })
                DrawerDestination.LIVE_LOGS -> LiveLogsScreen(onMenuClick = openDrawer)
                DrawerDestination.APP_BYPASS -> AppBypassScreen(onMenuClick = openDrawer)
                DrawerDestination.BATTERY -> BatteryManagementScreen(engineMode, onMenuClick = openDrawer)
                DrawerDestination.SETTINGS -> SettingsScreen(
                    onMenuClick = openDrawer,
                    onAdvancedSettingsClick = {
                        xraySettingsBack = DrawerDestination.SETTINGS
                        selectedDestination = DrawerDestination.ADVANCED_SETTINGS
                    },
                    onPowSettingsClick = {
                        powSettingsBack = DrawerDestination.SETTINGS
                        selectedDestination = DrawerDestination.POW_SETTINGS
                    },
                    onTorSettingsClick = {
                        torSettingsBack = DrawerDestination.SETTINGS
                        selectedDestination = DrawerDestination.TOR_SETTINGS
                    },
                    onDirectSettingsClick = {
                        directSettingsBack = DrawerDestination.SETTINGS
                        selectedDestination = DrawerDestination.DIRECT_SETTINGS
                    },
                )
                DrawerDestination.ADVANCED_SETTINGS -> XraySettingsScreen(
                    onBack = { selectedDestination = xraySettingsBack },
                )
                DrawerDestination.POW_SETTINGS -> PowSettingsScreen(
                    onBack = { selectedDestination = powSettingsBack },
                )
                DrawerDestination.TOR_SETTINGS -> TorSettingsScreen(
                    onBack = { selectedDestination = torSettingsBack },
                )
                DrawerDestination.FOXY_SETTINGS -> FoxySettingsScreen(onBack = { selectedDestination = DrawerDestination.HOME })
                DrawerDestination.URNETWORK_SETTINGS -> UrnetworkSettingsScreen(onMenuClick = openDrawer)
                DrawerDestination.DIRECT_SETTINGS -> DirectSettingsScreen(
                    onBack = { selectedDestination = directSettingsBack },
                    unlocked = directOptionsUnlocked,
                    onUnlock = { directOptionsUnlocked = true },
                )
                DrawerDestination.SUPPORT -> SupportScreen(
                    onMenuClick = openDrawer,
                    updateState = updateState,
                    onCheckForUpdate = checkForUpdates,
                    onUpdate = beginUpdate,
                )
                else -> {
                    val primary: () -> Unit = when (state) {
                        ConnectionState.CONNECTED -> onDisconnect
                        ConnectionState.CONNECTING -> onDisconnect
                        ConnectionState.DISCONNECTING -> ({})
                        ConnectionState.DISCONNECTED,
                        ConnectionState.ERROR -> onConnect
                    }
                    if (methodPage != null) {
                        MethodPage(
                            mode = methodPage,
                            state = state,
                            onConnect = onConnect,
                            onDisconnect = onDisconnect,
                            onBack = { methodPageName = null },
                            onOpenSettings = { selectedDestination = it },
                        )
                    } else {
                        LauncherHome(
                            state = state,
                            onPrimaryAction = primary,
                            onMenuClick = openDrawer,
                            onOpenMethod = { methodPageName = it.name },
                            onOpenDestination = { selectedDestination = it },
                        )
                    }
                }
            }
            if (selectedDestination == DrawerDestination.HOME) {
                ConnectProgressOverlay(
                    state = state,
                    engine = when {
                        engineMode.isTor -> ConnectOverlayEngine.TOR
                        engineMode.isPow -> ConnectOverlayEngine.POW
                        engineMode.isDirect -> ConnectOverlayEngine.DIRECT
                        engineMode.isFoxy -> ConnectOverlayEngine.FOXY
                        engineMode.isUrnetwork -> ConnectOverlayEngine.URNETWORK
                        else -> ConnectOverlayEngine.GENERIC
                    },
                    onOpenDetails = when {
                        engineMode.isTor -> ({ connectFlowVisible = true })
                        engineMode.isPow -> ({ connectFlowVisible = true })
                        engineMode.isXray -> ({ connectFlowVisible = true })
                        else -> null
                    },
                    onRetry = onConnect,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(WindowInsets.safeDrawing.asPaddingValues())
                        .padding(horizontal = 16.dp)
                        .padding(top = 58.dp)
                        .zIndex(30f),
                    directDetailsModifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(WindowInsets.safeDrawing.asPaddingValues())
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 10.dp)
                        .zIndex(29f),
                )
            }
            TorLiveFlowDialog(
                visible = connectFlowVisible && engineMode.isTor,
                onDismissRequest = { connectFlowVisible = false },
            )
            XrayLiveFlowDialog(
                visible = connectFlowVisible && engineMode.isXray,
                onDismissRequest = { connectFlowVisible = false },
            )
            PowLivePathDialog(
                visible = connectFlowVisible && engineMode.isPow,
                onDismissRequest = { connectFlowVisible = false },
            )
            if (engineMode.isXray) {
                ConnectRescueOverlay(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(WindowInsets.safeDrawing.asPaddingValues())
                        .padding(bottom = 12.dp)
                        .zIndex(20f),
                )
            }
            HomeConfigsDialog(
                visible = homeConfigsVisible && engineMode.isXray,
                library = homeConfigsLibrary,
                activeProfileId = if (state == ConnectionState.CONNECTED) profileStore.activeProfile()?.id else null,
                latencies = homeConfigLatencies,
                onSelect = { profile ->
                    val selectionChanged = homeConfigsLibrary.selectedId != profile.id
                    val activeChanged = profileStore.activeProfile()?.id != profile.id
                    if (selectionChanged) {
                        homeConfigsLibrary = profileStore.select(profile.id)
                        homeProfile = profile
                        homeCountry = profile.country
                    }
                    homeConfigsVisible = false
                    if (state == ConnectionState.CONNECTED && activeChanged) onSwitchProfile()
                },
                onManage = {
                    homeConfigsVisible = false
                    selectedDestination = DrawerDestination.CONFIGS
                },
                onDismissRequest = { homeConfigsVisible = false },
            )
            HomeTorCountryDialog(
                visible = homeTorCountriesVisible && engineMode.isTor,
                selectedCode = torSettings.exitCountryCode,
                connected = state == ConnectionState.CONNECTED,
                onSelect = { code ->
                    val next = torEngineStore.snapshot().copy(
                        exitCountryCode = code,
                        exitStrict = code.isNotEmpty(),
                    ).validated()
                    val changed = next.exitCountryCode != torSettings.exitCountryCode ||
                        next.exitStrict != torSettings.exitStrict
                    if (changed) {
                        torEngineStore.save(next)
                        if (
                            state == ConnectionState.CONNECTED ||
                            state == ConnectionState.CONNECTING
                        ) {
                            VpnController.applyTorExit(context)
                        }
                    }
                    homeTorCountriesVisible = false
                },
                onManage = {
                    homeTorCountriesVisible = false
                    selectedDestination = DrawerDestination.CONFIGS
                },
                onDismissRequest = { homeTorCountriesVisible = false },
            )
            val directStore = remember(context) { DirectEngineStore.get(context) }
            val directSettings by directStore.settings.collectAsStateWithLifecycle()
            val directStatus by com.uacspoofer.mobile.engine.direct.DirectStatusStore.status.collectAsStateWithLifecycle()
            val directExitActive = if (directSettings.openRung) {
                directStatus.openRung && (directSettings.openRungCountry.isEmpty() ||
                    directStatus.exitCountryCode.equals(directSettings.openRungCountry, ignoreCase = true))
            } else directStatus.usingWireGuard &&
                directStatus.exitCountryCode.equals(directSettings.requestedCountry, ignoreCase = true)
            HomePowCountryDialog(
                visible = homePowCountriesVisible && (engineMode.isPow || engineMode.isDirect),
                selectedCode = if (engineMode.isDirect) directSettings.requestedCountry else powSettings.exitCountryCode,
                connected = state == ConnectionState.CONNECTED && (!engineMode.isDirect || directExitActive),
                onSelect = { code ->
                    if (engineMode.isDirect) {
                        VpnController.selectDirectExit(context, code)
                    } else {
                        val next = powEngineStore.snapshot().copy(exitCountryCode = code)
                        if (next.exitCountryCode != powSettings.exitCountryCode) {
                            powEngineStore.save(next)
                            VpnController.applyPowExit(context)
                        }
                    }
                    homePowCountriesVisible = false
                },
                onManage = if (engineMode.isDirect) {
                    { homePowCountriesVisible = false; selectedDestination = DrawerDestination.DIRECT_SETTINGS }
                } else {
                    {
                        homePowCountriesVisible = false
                        selectedDestination = DrawerDestination.CONFIGS
                    }
                },
                onDismissRequest = { homePowCountriesVisible = false },
                direct = engineMode.isDirect,
                directProvider = directSettings.exitProvider,
                openRung = engineMode.isDirect && directSettings.openRung,
            )
            if (updateDialogVisible) {
                AppUpdateDialog(
                    state = updateState,
                    onUpdate = beginUpdate,
                    onInstall = { ready ->
                        runCatching { updateManager.openInstaller(ready.apkUri) }
                            .onFailure {
                                updateState = ready.copy(message = "The installer could not open this APK. Open it from Downloads.")
                            }
                    },
                    onDismiss = { updateDialogVisible = false },
                )
            }
            DoubleBackPrompt(
                visible = backPromptVisible,
                connected = backPromptConnected,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(100f),
            )
        }
        }
    }
}

@Composable
private fun DoubleBackPrompt(
    visible: Boolean,
    connected: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = if (connected) UacColors.ConnectedGreen else UacColors.DisconnectedBlue
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(170)) +
            scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.985f),
        exit = fadeOut(tween(140)) +
            scaleOut(tween(150), targetScale = 0.995f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB8040A11))
                .padding(WindowInsets.safeDrawing.asPaddingValues()),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 22.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .shadow(32.dp, RoundedCornerShape(22.dp), ambientColor = accent, spotColor = accent)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF07131F),
                                Color(0xFF0B232B),
                                Color(0xFF07131F),
                            ),
                        ),
                        RoundedCornerShape(22.dp),
                    )
                    .border(1.2.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 18.dp, vertical = 17.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(accent.copy(alpha = 0.18f), CircleShape)
                        .border(1.2.dp, accent.copy(alpha = 0.62f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (connected) {
                            Icons.Outlined.KeyboardDoubleArrowDown
                        } else {
                            Icons.Outlined.PowerSettingsNew
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.size(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (connected) "Keep VPN running" else "Close the app",
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = if (connected) {
                            "Press back again to minimize"
                        } else {
                            "Press back again to exit completely"
                        },
                        color = Color(0xFFB8C8D4),
                        fontSize = 12.5.sp,
                    )
                }
                Box(Modifier.size(8.dp).background(accent, CircleShape))
            }
        }
    }
}



@Composable
private fun SelectedProfileRow(
    profile: ProxyProfile,
    onClick: () -> Unit,
    maxWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val localizedFont = homeLocalizedFont()
    val context = LocalContext.current
    val engineMode = rememberDisplayedEngineMode()
    val torStore = remember(context) { TorEngineStore.get(context) }
    val torSettings by torStore.settings.collectAsStateWithLifecycle()
    val powStore = remember(context) { PowEngineStore.get(context) }
    val powSettings by powStore.settings.collectAsStateWithLifecycle()
    val directStore = remember(context) { DirectEngineStore.get(context) }
    val directSettings by directStore.settings.collectAsStateWithLifecycle()
    val foxyActive by com.uacspoofer.mobile.engine.foxy.FoxyStatusStore.country.collectAsStateWithLifecycle()
    val foxyContext = LocalContext.current
    val foxyChosen = if (engineMode.isFoxy) {
        com.uacspoofer.mobile.engine.foxy.FoxySettings.selectedCountryCode(foxyContext)
    } else null
    val foxyCountry = foxyActive.ifBlank {
        foxyChosen?.let { com.uacspoofer.mobile.engine.foxy.countryCodeToEmojiFlag(it) + " " + it.uppercase() }.orEmpty()
    }
    val isPersian = LocalHomePersian.current
    val neonRow = styleTokens()
    val nameLocale = if (isPersian) Locale("fa") else Locale.ENGLISH
    val selectedLabel = when {
        engineMode.isTor -> if (torSettings.exitCountryCode.isEmpty()) {
            homeText("Automatic", "خودکار")
        } else {
            TorExitCountry.displayName(torSettings.exitCountryCode, nameLocale)
        }
        engineMode.isPow -> if (powSettings.exitCountryCode.isEmpty()) {
            homeText("Automatic", "خودکار")
        } else {
            PowRegions.name(powSettings.exitCountryCode, nameLocale)
        }
        engineMode.isFoxy -> foxyCountry.ifBlank { homeText("Automatic", "خودکار") }
        engineMode.isDirect -> when {
            directSettings.openRung -> if (directSettings.openRungCountry.isEmpty()) {
                homeText("OpenDirect · Automatic", "OpenDirect · خودکار")
            } else PowRegions.name(directSettings.openRungCountry, nameLocale)
            !directSettings.wireGuardOverDirect -> homeText("Direct", "مستقیم")
            directSettings.requestedCountry.isEmpty() -> homeText("Automatic", "خودکار")
            else -> PowRegions.name(directSettings.requestedCountry, nameLocale)
        }
        else -> profile.name
    }
    val selectionKey = when {
        engineMode.isTor -> "tor:${torSettings.exitCountryCode}"
        engineMode.isPow -> "pow:${powSettings.exitCountryCode}"
        engineMode.isFoxy -> "foxy:$foxyCountry"
        engineMode.isDirect -> "direct:${directSettings.openRung}:${directSettings.wireGuardOverDirect}:${directSettings.requestedCountry}"
        else -> profile.id
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val guideSession = LocalHomeGuideSession.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val pressedOffset = remember(density) { with(density) { 2.dp.toPx() } }
    val slideDistancePx = remember(density) { with(density) { 4.dp.roundToPx() } }
    val chevronOffset by animateFloatAsState(
        targetValue = if (pressed) pressedOffset else 0f,
        animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
        label = "selected-config-chevron",
    )
    Row(
        modifier = modifier
            .widthIn(max = maxWidth)
            .height(neonRow?.rowHeight?.dp ?: 44.dp)
            .then(if (neonRow != null) Modifier.graphicsLayer { alpha = neonRow.rowAlpha } else Modifier)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .then(
                if (guideSession?.step == HomeGuideStep.Country) {
                    Modifier.guideTargetDpad(guideSession.gotIt)
                } else {
                    Modifier
                },
            )
            .trackHomeSlot(HomeRemoteSlot.Profile)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = (neonRow?.rowPadH ?: 12f).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(neonRow?.dotSize?.dp ?: 6.5.dp).background(
                neonRow?.dotColor ?: UacColors.DisconnectedBlue,
                CircleShape,
            ),
        )
        Spacer(Modifier.size(7.dp))
        Text(
            homeText("Selected", "انتخاب‌شده"),
            color = neonRow?.selectedLabelColor ?: UacColors.TextSecondary,
            fontSize = (neonRow?.selectedLabelSize ?: 11f).sp,
            fontFamily = localizedFont,
            fontWeight = if (neonRow != null) {
                FontWeight(if (isPersian) neonRow.selectedLabelWeightFa else neonRow.selectedLabelWeight)
            } else if (isPersian) {
                FontWeight.Medium
            } else {
                null
            },
        )
        Spacer(Modifier.size(9.dp))
        Box(Modifier.size(width = 1.dp, height = 16.dp).background(Color.White.copy(alpha = 0.13f)))
        Spacer(Modifier.size(9.dp))
        AnimatedContent(
            targetState = selectedLabel,
            modifier = Modifier.widthIn(max = (maxWidth - 128.dp).coerceAtLeast(88.dp)),
            contentAlignment = Alignment.CenterStart,
            transitionSpec = {
                (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { slideDistancePx })
                    .togetherWith(fadeOut(tween(120)))
                    .using(SizeTransform(clip = false))
            },
            contentKey = { selectionKey },
            label = "selected-config",
        ) { current ->
            Text(
                current,
                color = neonRow?.selectedValueColor ?: UacColors.DisconnectedBlue,
                fontSize = (neonRow?.selectedValueSize ?: 13.5f).sp,
                fontWeight = if (neonRow != null) FontWeight(neonRow.selectedValueWeight) else FontWeight.Medium,
                fontFamily = localizedFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.size(7.dp))
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = neonRow?.selectedValueColor ?: UacColors.DisconnectedBlue,
            modifier = Modifier
                .size((neonRow?.selectedChevron ?: 17f).dp)
                .graphicsLayer { translationX = chevronOffset },
        )
    }
}

private data class DrawerMotionSnapshot(
    val offset: Float,
    val currentValue: DrawerValue,
    val targetValue: DrawerValue,
    val animationRunning: Boolean,
)

private const val DRAWER_CLOSED_EPSILON_PX = 0.5f
private const val DOUBLE_BACK_WINDOW_MS = 2_200L


/** One tap: moves the Direct exit to a Gemini-friendly Psiphon (US) exit. Slightly slower. */
@androidx.compose.runtime.Composable
private fun GeminiHelpChip(
    accent: androidx.compose.ui.graphics.Color,
    engineMode: com.uacspoofer.mobile.engine.EngineMode,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isPersian = LocalHomePersian.current
    androidx.compose.material3.TextButton(onClick = {
        val message = when {
            engineMode.isDirect -> {
                VpnController.selectDirectProvider(context, com.uacspoofer.mobile.engine.direct.DirectExitProvider.PSIPHON)
                VpnController.selectDirectExit(context, "US")
                if (isPersian) "خروجی برای جمینای عوض شد (کمی کندتر)" else "Exit switched for Gemini (a bit slower)"
            }
            engineMode.isFoxy -> {
                com.uacspoofer.mobile.engine.foxy.FoxySettings.saveSelectedCountryCode(context, "US")
                if (isPersian) "کشور Foxy روی آمریکا تنظیم شد؛ یک بار قطع و دوباره وصل کن"
                else "Foxy country set to the US; disconnect and reconnect once"
            }
            else -> if (isPersian) "در این روش خروجی قابل تغییر نیست؛ برای جمینای روش Direct یا Foxy (آمریکا) را انتخاب کن"
            else "This method can't change its exit; use Direct or Foxy (US) for Gemini"
        }
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
    }) {
        Text(
            homeText("Gemini won't open? Tap here", "جمینای باز نمی‌شه؟ اینجا بزن"),
            color = accent,
            fontSize = 12.sp,
        )
    }
}
