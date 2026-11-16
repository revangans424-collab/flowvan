package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.service.VanFlowOverlayService
import com.example.ui.screens.AboutDeveloperScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.CockpitScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.ToolsVaultScreen
import com.example.ui.theme.VanFlowTheme
import com.example.ui.viewmodel.VanFlowViewModel

private data class NavDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {

    private var initialRouteExtra: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)
        initialRouteExtra = intent?.getStringExtra(VanFlowOverlayService.EXTRA_START_ROUTE)

        enableEdgeToEdge()
        setContent {
            val viewModel: VanFlowViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            VanFlowTheme(darkTheme = settings.darkTheme) {
                VanFlowAppRoot(
                    viewModel = viewModel,
                    initialRoute = initialRouteExtra
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        initialRouteExtra = intent.getStringExtra(VanFlowOverlayService.EXTRA_START_ROUTE)
    }
}

@Composable
private fun VanFlowAppRoot(
    viewModel: VanFlowViewModel,
    initialRoute: String?
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val isOverlayRunning by viewModel.isOverlayRunning.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val attachedBitmap by viewModel.attachedChatBitmap.collectAsStateWithLifecycle()
    val translateState by viewModel.translateState.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val swatches by viewModel.swatches.collectAsStateWithLifecycle()
    val scans by viewModel.scans.collectAsStateWithLifecycle()
    val clickerProfiles by viewModel.clickerProfiles.collectAsStateWithLifecycle()
    val summarizingScanId by viewModel.summarizingScanId.collectAsStateWithLifecycle()

    var currentTab by remember(initialRoute) {
        mutableIntStateOf(
            when (initialRoute) {
                "scanner" -> 2
                "developer" -> 4
                else -> 0
            }
        )
    }
    var aiSubTab by remember { mutableIntStateOf(0) }
    var toolsSubTab by remember { mutableIntStateOf(0) }

    BackHandler(enabled = currentTab != 0) {
        currentTab = 0
    }

    val destinations = listOf(
        NavDestination(R.string.nav_cockpit, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_cockpit"),
        NavDestination(R.string.nav_ai, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai"),
        NavDestination(R.string.nav_tools, Icons.Rounded.Build, Icons.Outlined.Build, "nav_tools"),
        NavDestination(R.string.nav_customize, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_customize"),
        NavDestination(R.string.nav_developer, Icons.Rounded.Person, Icons.Outlined.Person, "nav_developer")
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(modifier = Modifier.navigationBarsPadding()) {
                        destinations.forEachIndexed { index, dest ->
                            NavigationBarItem(
                                selected = currentTab == index,
                                onClick = { currentTab = index },
                                modifier = Modifier.testTag(dest.tag),
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == index) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        destinations.forEachIndexed { index, dest ->
                            NavigationRailItem(
                                selected = currentTab == index,
                                onClick = { currentTab = index },
                                modifier = Modifier.testTag(dest.tag),
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == index) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        0 -> CockpitScreen(
                            permissions = permissions,
                            isOverlayRunning = isOverlayRunning,
                            onRefreshPermissions = viewModel::refreshPermissions,
                            onNavigateToAi = { sub ->
                                aiSubTab = sub
                                currentTab = 1
                            },
                            onNavigateToToolTab = { sub ->
                                toolsSubTab = sub
                                currentTab = 2
                            }
                        )

                        1 -> AiStudioScreen(
                            initialSubTab = aiSubTab,
                            chatMessages = chatMessages,
                            aiChatState = aiChatState,
                            attachedBitmap = attachedBitmap,
                            translateState = translateState,
                            defaultLanguage = settings.targetLanguage,
                            overlayGranted = permissions.overlayGranted,
                            onAttachImageUri = viewModel::attachBitmapFromUri,
                            onClearAttachedBitmap = viewModel::clearAttachedBitmap,
                            onSendPrompt = viewModel::sendAiPrompt,
                            onClearChat = viewModel::clearChatHistory,
                            onTranslateText = viewModel::translateText,
                            onTranslateImageUri = viewModel::translateImageUri,
                            onChangeTargetLanguage = viewModel::setTargetLanguage,
                            onSaveAiNote = { title, body -> viewModel.saveNote(title, body) }
                        )

                        2 -> ToolsVaultScreen(
                            initialSubTab = toolsSubTab,
                            cameraGranted = permissions.cameraGranted,
                            overlayGranted = permissions.overlayGranted,
                            notes = notes,
                            swatches = swatches,
                            scans = scans,
                            clickerProfiles = clickerProfiles,
                            summarizingScanId = summarizingScanId,
                            onRefreshPermissions = viewModel::refreshPermissions,
                            onSaveNote = { t, c -> viewModel.saveNote(t, c) },
                            onTogglePinNote = viewModel::togglePinNote,
                            onDeleteNote = viewModel::deleteNote,
                            onSaveSwatch = viewModel::saveSwatch,
                            onDeleteSwatch = viewModel::deleteSwatch,
                            onQrDetected = viewModel::saveQrScan,
                            onCaptureDocument = viewModel::saveScannedDocument,
                            onPickDocumentUri = viewModel::saveDocumentFromUri,
                            onDeleteScan = viewModel::deleteScan,
                            onSaveClickerProfile = viewModel::saveClickerProfile,
                            onDeleteClickerProfile = viewModel::deleteClickerProfile
                        )

                        3 -> CustomizeScreen(
                            settings = settings,
                            permissions = permissions,
                            onBubbleSizeChange = viewModel::setBubbleSize,
                            onBubbleOpacityChange = viewModel::setBubbleOpacity,
                            onSnapToEdgeChange = viewModel::setSnapToEdge,
                            onAccentHexChange = viewModel::setAccentHex,
                            onBubbleStyleChange = viewModel::setBubbleStyle,
                            onEdgeWidthChange = viewModel::setEdgeWidth,
                            onEdgeHeightChange = viewModel::setEdgeHeight,
                            onDoubleTapActionChange = viewModel::setBubbleDoubleTapAction,
                            onLongPressActionChange = viewModel::setBubbleLongPressAction,
                            onTogglePinnedApp = viewModel::togglePinnedPackage,
                            onDarkThemeChange = viewModel::setDarkTheme,
                            onOpenDeveloper = { currentTab = 4 }
                        )

                        4 -> AboutDeveloperScreen()
                    }
                }
            }
        }
    }
}
