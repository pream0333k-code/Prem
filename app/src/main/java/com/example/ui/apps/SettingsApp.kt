package com.example.ui.apps

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.RegionFormatter
import com.example.data.UserDeviceProfile
import com.example.ui.shell.VirtualApp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState

@Composable
fun SettingsApp(
    viewModel: ProEduViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val publicIp by viewModel.publicIpInfo.collectAsStateWithLifecycle()
    val notesUi by viewModel.notesState.collectAsStateWithLifecycle()
    val contactsUi by viewModel.contactsState.collectAsStateWithLifecycle()
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val exportedBackup by viewModel.exportedBackupJson.collectAsStateWithLifecycle()
    val virtualRootEnabled by viewModel.virtualRootEnabled.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data ?: UserDeviceProfile()
    val nowMs = remember { System.currentTimeMillis() }

    val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val locationGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.developer_credit), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }

        // 1. Dedicated Device Region & Locale Settings
        item {
            SettingsCard(title = "Device Region & Locale Settings", icon = Icons.Default.Public) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.region_disclaimer),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))

                Text("Quick Regional Presets", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    items(RegionFormatter.presets) { preset ->
                        FilterChip(
                            selected = profile.timeZoneId == preset.timeZoneId && profile.country == preset.country,
                            onClick = { viewModel.applyRegionPreset(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                SettingsDropdownRow(
                    label = "Country",
                    value = profile.country,
                    options = RegionFormatter.supportedCountries,
                    onSelect = { viewModel.updateProfileSetting("country", it) }
                )
                SettingsDropdownRow(
                    label = "Language",
                    value = profile.language,
                    options = RegionFormatter.supportedLanguages,
                    onSelect = { viewModel.updateProfileSetting("language", it) }
                )
                SettingsDropdownRow(
                    label = "Time Zone",
                    value = profile.timeZoneId,
                    options = RegionFormatter.supportedTimeZones,
                    onSelect = { viewModel.updateProfileSetting("timeZoneId", it) }
                )
                SettingsDropdownRow(
                    label = "Date Format",
                    value = profile.dateFormat,
                    options = RegionFormatter.supportedDateFormats,
                    onSelect = { viewModel.updateProfileSetting("dateFormat", it) }
                )
                SettingsDropdownRow(
                    label = "Currency",
                    value = profile.currencyCode,
                    options = RegionFormatter.supportedCurrencies,
                    onSelect = { viewModel.updateProfileSetting("currencyCode", it) }
                )
                SettingsDropdownRow(
                    label = "Temperature",
                    value = profile.tempUnit,
                    options = listOf("Fahrenheit", "Celsius"),
                    onSelect = { viewModel.updateProfileSetting("tempUnit", it) }
                )
                SettingsDropdownRow(
                    label = "Number Format",
                    value = profile.numberFormat,
                    options = RegionFormatter.supportedNumberFormats,
                    onSelect = { viewModel.updateProfileSetting("numberFormat", it) }
                )

                SettingsSwitchRow(
                    label = "24-Hour Clock Format",
                    checked = profile.use24Hour,
                    onCheckedChange = { viewModel.updateProfileSetting("use24Hour", it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text(
                    text = "Live Format Preview: ${RegionFormatter.formatDate(nowMs, profile.timeZoneId, profile.dateFormat)} • " +
                        "${RegionFormatter.formatTime(nowMs, profile.timeZoneId, profile.use24Hour)} • " +
                        "${RegionFormatter.formatCurrencyPreview(1234.56, profile.currencyCode, profile.numberFormat)} • " +
                        RegionFormatter.formatTempFromCelsius(22.0, profile.tempUnit),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = ElectricCyan
                )
            }
        }

        // 2. Display, Theme & Custom Wallpapers
        item {
            SettingsCard(title = "Display & Wallpapers", icon = Icons.Default.Smartphone) {
                val wallpapers = listOf(
                    Triple("aurora", "Aurora Glass", R.drawable.img_wallpaper_aurora_1795664082751),
                    Triple("sydney", "Sydney Twilight", R.drawable.img_wallpaper_sydney_1795664072408),
                    Triple("obsidian", "Obsidian Carbon", R.drawable.img_wallpaper_obsidian_1795664079349)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    wallpapers.forEach { (id, title, resId) ->
                        val selected = profile.wallpaperId == id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.updateProfileSetting("wallpaperId", id) }
                                .testTag("wallpaper_choice_$id")
                        ) {
                            Image(
                                painter = painterResource(resId),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) ElectricCyan else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(title, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                SettingsSwitchRow(
                    label = "Dark Mode Theme",
                    checked = profile.darkMode,
                    onCheckedChange = { viewModel.updateProfileSetting("darkMode", it) }
                )
                SettingsSwitchRow(
                    label = "Virtual Smartphone Bezel Frame",
                    checked = profile.frameMode,
                    onCheckedChange = { viewModel.updateProfileSetting("frameMode", it) }
                )
                SettingsSwitchRow(
                    label = "System Touch Sounds",
                    checked = profile.soundEnabled,
                    onCheckedChange = { viewModel.updateProfileSetting("soundEnabled", it) }
                )
            }
        }

        // 3. Network & Real Public IP Status
        item {
            SettingsCard(title = "Network, VPN & IP Verification", icon = Icons.Default.MonitorHeart) {
                Text("Real Public IP: ${publicIp.ipAddress}", style = MaterialTheme.typography.bodyLarge, fontFamily = MonoFontFamily)
                Text("Real Exit Location: ${publicIp.city}, ${publicIp.country} (${publicIp.countryCode})", style = MaterialTheme.typography.bodyMedium)
                Text("ISP: ${publicIp.isp} • VPN Active: ${if (publicIp.isVpnActive) "Yes" else "No"}", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { viewModel.launchApp(VirtualApp.DIAGNOSTICS) }) {
                    Text("Open Full Diagnostics Center")
                }
            }
        }

        // 3.5 Virtual Device Root & Superuser Access
        item {
            SettingsCard(title = "Developer & Virtual Root Access (su)", icon = Icons.Default.AdminPanelSettings) {
                SettingsSwitchRow(
                    label = "Enable Virtual Device Root (uid=0)",
                    checked = virtualRootEnabled,
                    onCheckedChange = viewModel::toggleVirtualRoot
                )
                Text(
                    text = if (virtualRootEnabled) "Virtual Superuser active inside Pro Edu OS." else "Virtual Superuser locked.",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (virtualRootEnabled) EmeraldSignal else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { viewModel.launchApp(VirtualApp.ROOT_MANAGER) },
                    modifier = Modifier.testTag("settings_open_root_manager")
                ) {
                    Text("Open Root Manager & Shell #")
                }
            }
        }

        // 4. Accounts, Cloud Backup & Storage
        item {
            SettingsCard(title = "Google Account, Backup & Storage", icon = Icons.Default.Security) {
                Text("Signed in: ${viewModel.userEmail ?: "Google Account"}", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Cloud Records: ${(notesUi as? UiState.Success)?.data?.size ?: 0} notes • " +
                        "${(contactsUi as? UiState.Success)?.data?.size ?: 0} contacts • " +
                        "${(bookmarksUi as? UiState.Success)?.data?.size ?: 0} bookmarks",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.generateBackupExport() },
                        modifier = Modifier.testTag("settings_export_backup")
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Backup JSON")
                    }
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("settings_sign_out_button")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        // 5. Privacy, Permissions & About Device
        item {
            SettingsCard(title = "Permissions & About Virtual Device", icon = Icons.Default.Smartphone) {
                Text("Camera Permission: ${if (cameraGranted) "Granted" else "Not Requested / Denied"}", style = MaterialTheme.typography.bodyMedium, color = if (cameraGranted) EmeraldSignal else MaterialTheme.colorScheme.onSurfaceVariant)
                Text("GPS Location Permission: ${if (locationGranted) "Granted" else "Not Requested / Denied"}", style = MaterialTheme.typography.bodyMedium, color = if (locationGranted) EmeraldSignal else MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Media Import: Android Zero-Permission Photo Picker & SAF", style = MaterialTheme.typography.labelSmall)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("OS Name: Pro Edu Virtual Smartphone Simulator", style = MaterialTheme.typography.bodyMedium)
                Text("Developer: Pro Edu (Developed by Pro Edu)", style = MaterialTheme.typography.bodyMedium)
                Text("Host Runtime: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.MODEL}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    if (exportedBackup != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearExportedBackup() },
            title = { Text("Cloud Backup Snapshot (JSON)") },
            text = {
                Text(
                    text = exportedBackup!!.take(1600),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearExportedBackup() }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsDropdownRow(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = true }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Box {
            Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
