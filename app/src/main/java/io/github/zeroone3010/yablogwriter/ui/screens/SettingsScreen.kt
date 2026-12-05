package io.github.zeroone3010.yablogwriter.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.zeroone3010.yablogwriter.BuildConfig
import io.github.zeroone3010.yablogwriter.domain.AppTheme
import io.github.zeroone3010.yablogwriter.domain.AppUiState
import io.github.zeroone3010.yablogwriter.domain.TimestampFormat
import io.github.zeroone3010.yablogwriter.ui.AppViewModel
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// Add new releases at the top.
private val changelog = listOf(
    "0.1.4" to listOf(
        "Offer to embed pasted YouTube links",
        "Fix excess space above the keyboard"
    ),
    "0.1.3" to listOf(
        "Fix Micro.blog sign-in"
    ),
    "0.1.2" to listOf(
        "View release notes in Settings"
    ),
    "0.1.1" to listOf(
        "Signed updates preserve app data",
        "Paste copied links as Markdown",
        "Format text from editor menu",
        "Fix publishing edits to posts",
        "Keep keyboard clear of editor"
    )
)

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    vm: AppViewModel,
    focusAccountSection: Boolean = false,
    onStartSignIn: (String) -> Unit,
    onLogout: () -> Unit
) {
    val settings = uiState.settings

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsSection("Account") {
                AccountSection(
                    authState = uiState.auth,
                    defaultMe = uiState.auth.me.ifBlank { "https://micro.blog" },
                    onStartSignIn = onStartSignIn,
                    onLogout = onLogout,
                    autofocus = focusAccountSection,
                    showSectionTitle = false
                )
            }

            SettingsSection("Micro.blog") {
                DeferredSaveTextField(
                    value = settings.microblogApiBaseUrl,
                    label = "Micropub base URL",
                    onCommit = { vm.updateSettings { copy(microblogApiBaseUrl = it) } }
                )
                DeferredSaveTextField(
                    value = settings.microblogMediaEndpoint,
                    label = "Media endpoint (optional override)",
                    onCommit = { vm.updateSettings { copy(microblogMediaEndpoint = it) } }
                )
            }

            SettingsSection("Appearance") {
                ThemeRadioOption(
                    label = "System default",
                    selected = settings.theme == AppTheme.SYSTEM,
                    onClick = { vm.updateSettings { copy(theme = AppTheme.SYSTEM) } }
                )
                ThemeRadioOption(
                    label = "Light mode",
                    selected = settings.theme == AppTheme.LIGHT,
                    onClick = { vm.updateSettings { copy(theme = AppTheme.LIGHT) } }
                )
                ThemeRadioOption(
                    label = "Dark mode",
                    selected = settings.theme == AppTheme.DARK,
                    onClick = { vm.updateSettings { copy(theme = AppTheme.DARK) } }
                )
            }

            SettingsSection("Category reminder") {
                RowSwitch("Remind me to add categories", settings.categoryReminderEnabled) {
                    vm.updateSettings { copy(categoryReminderEnabled = it) }
                }
            }

            SettingsSection("Timestamp format") {
                ThemeRadioOption(
                    label = "YYYY-MM-DD HH:MM",
                    selected = settings.timestampFormat == TimestampFormat.ISO_24H,
                    onClick = { vm.updateSettings { copy(timestampFormat = TimestampFormat.ISO_24H) } }
                )
                ThemeRadioOption(
                    label = "D.M.Y HH:MM",
                    selected = settings.timestampFormat == TimestampFormat.DMY_24H,
                    onClick = { vm.updateSettings { copy(timestampFormat = TimestampFormat.DMY_24H) } }
                )
                ThemeRadioOption(
                    label = "M/D/Y h:MM a",
                    selected = settings.timestampFormat == TimestampFormat.MDY_12H,
                    onClick = { vm.updateSettings { copy(timestampFormat = TimestampFormat.MDY_12H) } }
                )
            }

            SettingsSection("AI settings") {
                var aiAdvancedExpanded by remember { mutableStateOf(false) }
                RowSwitch("Enable AI review", settings.aiEnabled) { vm.updateSettings { copy(aiEnabled = it) } }
                OutlinedButton(
                    onClick = { aiAdvancedExpanded = !aiAdvancedExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (aiAdvancedExpanded) "Hide advanced AI settings" else "Show advanced AI settings")
                }
                if (aiAdvancedExpanded) {
                    Text("Disclosure: Running AI review sends the current draft title/body to the configured AI provider.")
                    DeferredSaveTextField(
                        value = settings.aiProviderBaseUrl,
                        label = "AI provider base URL",
                        onCommit = { vm.updateSettings { copy(aiProviderBaseUrl = it) } }
                    )
                    DeferredSaveTextField(
                        value = settings.aiApiKey,
                        label = "Provider API key",
                        onCommit = { vm.updateSettings { copy(aiApiKey = it) } }
                    )
                }
            }

            SettingsSection("Draft storage") {
                Text("Drafts are stored locally on your device.")
                Text(
                    "/storage/emulated/0/Android/media/io.github.zeroone3010.yablogwriter",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SettingsSection("Changelog") {
                for ((version, changes) in changelog) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = version,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.semantics { heading() }
                        )
                        for (change in changes) {
                            Text("• $change", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            val buildTime = formatBuildTime(BuildConfig.BUILD_TIME_UTC)
            val commit = BuildConfig.GIT_COMMIT_SHORT.takeUnless { it.isBlank() || it == "null" } ?: "local"
            Text(
                text = "Build: $buildTime • $commit",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp)
            )
        }
    }
}

private fun formatBuildTime(rawBuildTime: String): String {
    if (rawBuildTime.isBlank() || rawBuildTime == "null") return "debug build"
    return runCatching {
        Instant.parse(rawBuildTime)
            .atOffset(ZoneOffset.UTC)
            .withSecond(0)
            .withNano(0)
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'"))
    }.getOrElse {
        rawBuildTime.substringBefore('.')
    }
}

@Composable
private fun DeferredSaveTextField(
    value: String,
    label: String,
    onCommit: (String) -> Unit
) {
    var localValue by remember(value) { mutableStateOf(value) }
    var hasFocus by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = localValue,
        onValueChange = { localValue = it },
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focusState ->
                val focusedNow = focusState.isFocused
                if (hasFocus && !focusedNow && localValue != value) {
                    onCommit(localValue)
                }
                hasFocus = focusedNow
            },
        label = { Text(label) }
    )
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = {
                Text(title, style = MaterialTheme.typography.titleMedium)
                content()
            }
        )
    }
}

@Composable
private fun RowSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ThemeRadioOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            ),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        RadioButton(selected = selected, onClick = onClick)
    }
}
