package com.kdsmedia.cineprompt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kdsmedia.cineprompt.ui.components.ChipLabel
import com.kdsmedia.cineprompt.ui.components.ErrorDialog
import com.kdsmedia.cineprompt.ui.components.GenerationDialog
import com.kdsmedia.cineprompt.ui.theme.Amber400
import com.kdsmedia.cineprompt.ui.theme.Amber500
import com.kdsmedia.cineprompt.ui.theme.Zinc100
import com.kdsmedia.cineprompt.ui.theme.Zinc400
import com.kdsmedia.cineprompt.ui.theme.Zinc900
import com.kdsmedia.cineprompt.ui.theme.Zinc950

private data class Tab(val screen: Screen, val label: String, val icon: ImageVector)

@Composable
fun CinePromptApp(viewModel: CinePromptViewModel = viewModel()) {
    RequestRuntimePermissions()
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showChatAlto by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let { message ->
            snackbar.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    val tabs = remember {
        listOf(
            Tab(Screen.STUDIO, "Studio", Icons.Rounded.Movie),
            Tab(Screen.PROJECTS, "Proyek", Icons.Rounded.FolderOpen),
            Tab(Screen.SETTINGS, "Pengaturan", Icons.Rounded.Settings)
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Zinc950,
            topBar = { BrandTopBar() },
            bottomBar = {
                if (state.screen != Screen.RESULT) {
                    NavigationBar(containerColor = Zinc900, tonalElevation = 0.dp) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = state.screen == tab.screen,
                                onClick = { viewModel.openScreen(tab.screen) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Zinc950,
                                    selectedTextColor = Amber500,
                                    indicatorColor = Amber500,
                                    unselectedIconColor = Zinc400,
                                    unselectedTextColor = Zinc400
                                )
                            )
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (state.screen) {
                    Screen.STUDIO -> StudioScreen(state, viewModel)
                    Screen.RESULT -> ResultScreen(state, viewModel)
                    Screen.PROJECTS -> ProjectsScreen(state, viewModel)
                    Screen.SETTINGS -> SettingsScreen(state, viewModel)
                }
            }
        }

        if (state.screen != Screen.RESULT) {
            FloatingActionButton(
                onClick = { showChatAlto = true },
                containerColor = Amber500,
                contentColor = Zinc950,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 88.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Chat,
                    contentDescription = "Chat ALTO"
                )
            }
        }
    }

    if (showChatAlto) {
        ChatAltoDialog(onDismiss = { showChatAlto = false })
    }

    if (state.generation.running) {
        GenerationDialog(
            progress = state.generation,
            onCancel = viewModel::cancelGeneration
        )
    }

    state.error?.let { error ->
        val keyRelated = error.contains("API key", ignoreCase = true) ||
            error.contains("Provider", ignoreCase = true)
        ErrorDialog(
            message = error,
            onDismiss = viewModel::clearError,
            onOpenSettings = if (keyRelated) {
                {
                    viewModel.clearError()
                    viewModel.openScreen(Screen.SETTINGS)
                }
            } else {
                null
            }
        )
    }
}

@Composable
private fun RequestRuntimePermissions() {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}
    LaunchedEffect(Unit) {
        val needed = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    Manifest.permission.POST_NOTIFICATIONS
                } else {
                    null
                }
            }
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P -> {
                if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                } else {
                    null
                }
            }
            else -> null
        }
        needed?.let { launcher.launch(it) }
    }
}

@Composable
private fun BrandTopBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Zinc950)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(Amber500, Amber400))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = Zinc950,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CinePrompt AI",
                style = MaterialTheme.typography.titleMedium,
                color = Zinc100,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Studio naskah & visual film",
                style = MaterialTheme.typography.labelSmall,
                color = Zinc400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        ChipLabel("STUDIO PRO")
    }
}
