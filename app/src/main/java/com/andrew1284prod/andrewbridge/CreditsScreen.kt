package com.andrew1284prod.andrewbridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun CreditsScreen(
    appLang: AppLang,
    currentVersionName: String,
    currentBuild: Int,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(tr(appLang, "Авторы", "Credits"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            tr(appLang, "Люди, которые тащат этот проект", "The people behind this project"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CreditRow(role = tr(appLang, "Тестер", "Tester"), name = "Andrew1284prod")
        CreditRow(role = tr(appLang, "Двигатель прогресса", "Engine of progress"), name = "Andrew1284prod")
        CreditRow(role = tr(appLang, "Разработчик идей", "Idea developer"), name = "Andrew1284prod")
        CreditRow(role = tr(appLang, "Кодер", "Coder"), name = "AI")
        Text(
            tr(appLang, "Andrew's Bridge — телефон, ПК и одна локальная сеть. By andrew1284prod", "Andrew's Bridge — phone, PC and one local network. By andrew1284prod"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "$currentVersionName · build $currentBuild",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = FontFamily.Monospace
        )
    }
}
