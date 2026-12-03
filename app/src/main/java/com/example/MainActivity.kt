package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.VoxTuneViewModel
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.RecordScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoxTuneTheme

const val ROUTE_RECORD = "record"
const val ROUTE_STUDIO = "studio"
const val ROUTE_LIBRARY = "library"

private data class VoxNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    VoxNavItem(
        route = ROUTE_RECORD,
        labelRes = R.string.nav_record,
        selectedIcon = Icons.Rounded.Mic,
        unselectedIcon = Icons.Outlined.Mic,
        testTag = "nav_record"
    ),
    VoxNavItem(
        route = ROUTE_STUDIO,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_studio"
    ),
    VoxNavItem(
        route = ROUTE_LIBRARY,
        labelRes = R.string.nav_library,
        selectedIcon = Icons.Rounded.FolderOpen,
        unselectedIcon = Icons.Outlined.FolderOpen,
        testTag = "nav_library"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoxTuneTheme {
                VoxTuneApp()
            }
        }
    }
}

@Composable
fun VoxTuneApp(
    viewModel: VoxTuneViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val telemetry by viewModel.recorderTelemetry.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(studioState.statusMessage, studioState.errorMessage) {
        val msg = studioState.errorMessage ?: studioState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeMessages()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = StudioBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            val activeColor = if (item.route == ROUTE_RECORD) CoralPrimary else CyanAccent
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = activeColor,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = activeColor.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(item.testTag)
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            val activeColor = if (item.route == ROUTE_RECORD) CoralPrimary else CyanAccent
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = activeColor,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = activeColor.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_RECORD,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    composable(ROUTE_RECORD) {
                        RecordScreen(
                            telemetry = telemetry,
                            onStartRecording = viewModel::startRecording,
                            onTogglePause = viewModel::togglePauseRecording,
                            onCancelRecording = viewModel::cancelRecording,
                            onFinishRecording = {
                                viewModel.finishRecording {
                                    navigateToTab(ROUTE_STUDIO)
                                }
                            },
                            onImportAudioUri = { uri ->
                                viewModel.importAudioUri(uri) {
                                    navigateToTab(ROUTE_STUDIO)
                                }
                            }
                        )
                    }

                    composable(ROUTE_STUDIO) {
                        StudioScreen(
                            studioState = studioState,
                            playbackState = playbackState,
                            customPresets = customPresets,
                            onGoToRecord = { navigateToTab(ROUTE_RECORD) },
                            onApplyPreset = viewModel::applyPreset,
                            onUpdateParams = viewModel::updateParams,
                            onResetParams = viewModel::resetToOriginal,
                            onTogglePlayPause = viewModel::toggleStudioPlayback,
                            onSeek = viewModel::seekStudio,
                            onToggleLoop = viewModel::toggleLoop,
                            onSetCompareOriginal = viewModel::setCompareOriginal,
                            onSaveTunedCopy = viewModel::saveTunedCopy,
                            onSaveCustomPreset = viewModel::saveCustomPreset,
                            onExportWavUri = viewModel::exportStudioAudioToUri,
                            onShareAudio = {
                                viewModel.shareStudioAudio { uri, title ->
                                    launchAudioShareIntent(context, uri, title)
                                }
                            }
                        )
                    }

                    composable(ROUTE_LIBRARY) {
                        LibraryScreen(
                            recordings = recordings,
                            customPresets = customPresets,
                            libraryPlayingId = studioState.libraryPlayingId,
                            playbackState = playbackState,
                            onTogglePlayRecording = viewModel::toggleLibraryPlayback,
                            onOpenInStudio = { rec ->
                                viewModel.openRecordingInStudio(rec) {
                                    navigateToTab(ROUTE_STUDIO)
                                }
                            },
                            onRenameRecording = viewModel::renameRecording,
                            onDeleteRecording = viewModel::deleteRecording,
                            onExportRecordingToUri = viewModel::exportRecordingToUri,
                            onShareRecording = { rec ->
                                viewModel.shareRecording(rec) { uri, title ->
                                    launchAudioShareIntent(context, uri, title)
                                }
                            },
                            onApplyCustomPreset = { preset ->
                                viewModel.applyPresetAndOpenStudio(preset) {
                                    navigateToTab(ROUTE_STUDIO)
                                }
                            },
                            onDeleteCustomPreset = viewModel::deleteCustomPreset
                        )
                    }
                }
            }
        }
    }
}

private fun launchAudioShareIntent(context: Context, uri: Uri, title: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/wav"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ âm thanh"))
}
