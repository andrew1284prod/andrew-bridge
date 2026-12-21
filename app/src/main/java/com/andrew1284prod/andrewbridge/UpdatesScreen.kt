package com.andrew1284prod.andrewbridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun UpdatesScreen(
    appLang: AppLang,
    currentVersionName: String,
    currentBuild: Int,
    updateState: UpdateUiState,
    updatesServerInfo: PcInfo?,
    updateCheckEnabled: Boolean,
    onRecheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        UpdatesSection(
            appLang = appLang,
            currentVersion = currentVersionName,
            currentBuild = currentBuild,
            state = updateState,
            serverInfo = updatesServerInfo,
            checkEnabled = updateCheckEnabled,
            onRecheck = onRecheck,
            onDownload = onDownload,
            onInstall = onInstall,
            onOpenSettings = onOpenSettings
        )
    }
}
