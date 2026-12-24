package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PackageType
import com.example.ui.components.KatroActionCard
import com.example.ui.components.KatroHeroHeader
import com.example.ui.components.KatroLogPanel
import com.example.ui.components.KatroPrimaryButton
import com.example.ui.components.RootRequiredBanner
import com.example.ui.state.InstallerUiState
import com.example.ui.theme.LocalKatroDesignSpec
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallerScreen(
    state: InstallerUiState,
    isRooted: Boolean,
    onInstallPackage: (android.net.Uri, PackageType) -> Unit,
    onForceLaunch: (String) -> Unit,
    onSelectApp: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalKatroDesignSpec.current
    var showAppPicker by remember { mutableStateOf(false) }

    val apkLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onInstallPackage(uri, PackageType.APK)
    }
    val xapkLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onInstallPackage(uri, PackageType.XAPK)
    }
    val apksLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onInstallPackage(uri, PackageType.APKS)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        KatroHeroHeader(
            icon = Icons.Rounded.Android,
            title = "APK / XAPK",
            subtitle = "Продвинутый Root-установщик приложений и игр",
        )

        AnimatedVisibility(visible = !isRooted) {
            Column {
                RootRequiredBanner()
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Primary 3 picker cards matching reference screen
        KatroActionCard(
            icon = Icons.Rounded.Folder,
            title = "Выбрать .apk",
            subtitle = "Установка одиночного APK",
            enabled = isRooted && !state.isInstalling,
            onClick = { apkLauncher.launch(arrayOf("*/*")) },
            testTag = "pick_apk_card",
        )
        Spacer(modifier = Modifier.height(10.dp))

        KatroActionCard(
            icon = Icons.Rounded.Inventory2,
            title = "Выбрать .xapk",
            subtitle = "Установка с OBB и сплитами",
            enabled = isRooted && !state.isInstalling,
            onClick = { xapkLauncher.launch(arrayOf("*/*")) },
            testTag = "pick_xapk_card",
        )
        Spacer(modifier = Modifier.height(10.dp))

        KatroActionCard(
            icon = Icons.Rounded.Extension,
            title = "Выбрать .apks",
            subtitle = "Установка мульти-пакета",
            enabled = isRooted && !state.isInstalling,
            onClick = { apksLauncher.launch(arrayOf("*/*")) },
            testTag = "pick_apks_card",
        )
        Spacer(modifier = Modifier.height(14.dp))

        // White contrast Force Launch button (matching reference bottom button)
        KatroPrimaryButton(
            text = "Запустить принудительно\n(Force Launch)",
            icon = Icons.Rounded.PlayArrow,
            enabled = isRooted && !state.isInstalling && state.lastInstalledPackage.isNotBlank(),
            onClick = { onForceLaunch(state.lastInstalledPackage) },
            testTag = "force_launch_button",
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Last installed target + searchable app picker trigger
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(spec.chipRadius))
                .clickable {
                    onRefreshApps()
                    showAppPicker = true
                }
                .testTag("open_force_launch_picker"),
            shape = RoundedCornerShape(spec.chipRadius),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.lastInstalledPackage.isNotBlank()) {
                            state.lastInstalledPackage
                        } else {
                            "Выбрать приложение для Force Launch"
                        },
                        style = MonoTextStyle,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Последний установленный или поиск по списку",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = {
                        onRefreshApps()
                        showAppPicker = true
                    },
                ) {
                    Text("Изменить", color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        AnimatedVisibility(visible = state.isInstalling) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.lastResultSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AnimatedVisibility(visible = !state.isInstalling && state.lastResultSummary.isNotBlank()) {
            val isOk = state.lastResultSuccess == true
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(spec.chipRadius),
                color = (if (isOk) StatusGreen else StatusRed).copy(alpha = 0.1f),
                border = BorderStroke(1.dp, (if (isOk) StatusGreen else StatusRed).copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (isOk) StatusGreen else StatusRed,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.lastResultSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        AnimatedVisibility(visible = state.forceLaunchFeedback.isNotBlank()) {
            Text(
                text = state.forceLaunchFeedback,
                style = MonoTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        AnimatedVisibility(visible = state.logs.isNotEmpty()) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                KatroLogPanel(
                    title = "Журнал установки (pm session)",
                    lines = state.logs,
                    onClear = onClearLogs,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    if (showAppPicker) {
        ForceLaunchPickerSheet(
            apps = state.installedApps,
            isLoading = state.isLoadingApps,
            selectedPackage = state.lastInstalledPackage,
            onDismiss = { showAppPicker = false },
            onSelectAndLaunch = { pkg ->
                onSelectApp(pkg)
                showAppPicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForceLaunchPickerSheet(
    apps: List<com.example.core.InstalledAppItem>,
    isLoading: Boolean,
    selectedPackage: String,
    onDismiss: () -> Unit,
    onSelectAndLaunch: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Выбор приложения (Force Launch)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск по имени или package...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("force_launch_search_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                if (query.isNotBlank() && filtered.none { it.packageName == query.trim() } && query.contains(".")) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectAndLaunch(query.trim()) }
                                .padding(vertical = 12.dp),
                        ) {
                            Text(
                                text = "Использовать вручную: ${query.trim()}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Запустить напрямую через cmd package resolve-activity",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                items(filtered, key = { it.packageName }) { item ->
                    val isSelected = item.packageName == selectedPackage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectAndLaunch(item.packageName) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.packageName,
                                style = MonoTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Выбрано",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}
