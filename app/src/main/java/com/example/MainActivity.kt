package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.LiquidMeshBackground
import com.example.ui.theme.LocalIsDarkGlass
import com.example.ui.theme.VanFlowTheme
import com.example.ui.theme.liquidGlassSurface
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

    LiquidMeshBackground(darkTheme = settings.darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        FloatingGlassBottomDock(
                            destinations = destinations,
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        FloatingGlassSideDock(
                            destinations = destinations,
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it }
                        )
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
}

@Composable
private fun FloatingGlassBottomDock(
    destinations: List<NavDestination>,
    currentTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val isDark = LocalIsDarkGlass.current
    val dockShape = RoundedCornerShape(32.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .shadow(18.dp, dockShape, ambientColor = CyanElectric.copy(alpha = 0.16f))
                .liquidGlassSurface(
                    shape = dockShape,
                    tintColor = if (isDark) Color(0xBD0D1426) else Color(0xD9FFFFFF),
                    borderWidth = 1.dp
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEachIndexed { index, dest ->
                val selected = currentTab == index
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "dock_item_scale"
                )
                val pillFill by animateColorAsState(
                    targetValue = if (selected) {
                        if (isDark) Color(0x28FFFFFF) else Color(0x330284C7)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dock_pill_fill"
                )
                val pillShape = RoundedCornerShape(26.dp)
                val labelText = stringResource(dest.labelRes)
                val activeColor = if (isDark) CyanElectric else MaterialTheme.colorScheme.primary
                val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(pillShape)
                        .background(pillFill)
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 1.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.45f),
                                            activeColor.copy(alpha = 0.30f),
                                            Color.White.copy(alpha = 0.08f)
                                        )
                                    ),
                                    shape = pillShape
                                )
                            } else Modifier
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(index) }
                        )
                        .testTag(dest.tag)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = labelText,
                        tint = if (selected) activeColor else inactiveColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = labelText,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else inactiveColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingGlassSideDock(
    destinations: List<NavDestination>,
    currentTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val isDark = LocalIsDarkGlass.current
    val railShape = RoundedCornerShape(30.dp)
    Column(
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .width(84.dp)
            .fillMaxHeight()
            .liquidGlassSurface(
                shape = railShape,
                tintColor = if (isDark) Color(0xBD0D1426) else Color(0xD9FFFFFF)
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        destinations.forEachIndexed { index, dest ->
            val selected = currentTab == index
            val labelText = stringResource(dest.labelRes)
            val activeColor = if (isDark) CyanElectric else MaterialTheme.colorScheme.primary
            val pillShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clip(pillShape)
                    .background(if (selected) Color(0x26FFFFFF) else Color.Transparent)
                    .then(
                        if (selected) {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.38f), pillShape)
                        } else Modifier
                    )
                    .clickable { onSelectTab(index) }
                    .testTag(dest.tag)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = labelText,
                    tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = labelText,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
