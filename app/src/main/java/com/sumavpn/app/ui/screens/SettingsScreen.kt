package com.sumavpn.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumavpn.app.R
import com.sumavpn.app.data.model.AppSettings
import com.sumavpn.app.ui.MainUiState
import com.sumavpn.app.ui.components.AuraGlassCard
import com.sumavpn.app.ui.components.ContactCreatorSheet
import com.sumavpn.app.ui.theme.SumaColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onSelectLanguage: (String) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    val settings = uiState.settings
    var showLogsSheet by remember { mutableStateOf(false) }
    var showContactSheet by remember { mutableStateOf(false) }

    val isBatteryUnrestricted = remember(context) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineMedium,
            color = SumaColors.TextPrimary
        )

        // Language Selection Card (English / Russian)
        AuraGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = SumaColors.CyanAccent
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.settings_language_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = SumaColors.TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_language_desc),
                            fontSize = 12.sp,
                            color = SumaColors.TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LanguageOptionButton(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.lang_english),
                        selected = settings.languageCode == "en",
                        onClick = { onSelectLanguage("en") }
                    )
                    LanguageOptionButton(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.lang_russian),
                        selected = settings.languageCode == "ru",
                        onClick = { onSelectLanguage("ru") }
                    )
                }
            }
        }

        // Background Execution & Battery Optimization
        AuraGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_background_title),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SumaColors.CyanAccent,
                    letterSpacing = 0.6.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SumaColors.BgCard)
                        .clickable {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = if (isBatteryUnrestricted) SumaColors.EmeraldConnected else SumaColors.AmberConnecting
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_battery_title),
                            color = SumaColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (isBatteryUnrestricted) {
                                stringResource(R.string.settings_battery_unrestricted)
                            } else {
                                stringResource(R.string.settings_battery_optimized)
                            },
                            color = if (isBatteryUnrestricted) SumaColors.EmeraldConnected else SumaColors.AmberConnecting,
                            fontSize = 12.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = SumaColors.TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_autoconnect_title),
                    subtitle = stringResource(R.string.settings_autoconnect_desc),
                    checked = settings.autoConnectOnBoot,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(autoConnectOnBoot = enabled) }
                    }
                )
            }
        }

        // Network & Routing Settings
        AuraGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_network_title),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SumaColors.CyanAccent,
                    letterSpacing = 0.6.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dns,
                        contentDescription = null,
                        tint = SumaColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_dns_title),
                        color = SumaColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("1.1.1.1" to "Cloudflare", "8.8.8.8" to "Google", "9.9.9.9" to "Quad9").forEach { (ip, label) ->
                        FilterChip(
                            selected = settings.dnsServer == ip,
                            onClick = { onUpdateSettings { it.copy(dnsServer = ip) } },
                            label = { Text("$ip ($label)", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SumaColors.CyanAccent.copy(alpha = 0.2f),
                                selectedLabelColor = SumaColors.CyanAccent
                            )
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = SumaColors.BorderSubtle
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_bypass_lan),
                    subtitle = stringResource(R.string.settings_bypass_lan_desc),
                    checked = settings.bypassLan,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(bypassLan = enabled) }
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = SumaColors.BorderSubtle
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_ipv6),
                    subtitle = null,
                    checked = settings.enableIpv6,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(enableIpv6 = enabled) }
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = SumaColors.BorderSubtle
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_insecure_tls),
                    subtitle = null,
                    checked = settings.allowInsecure,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(allowInsecure = enabled) }
                    }
                )
            }
        }

        // Go Core Diagnostics Card
        AuraGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = if (uiState.isGoCoreLoaded) SumaColors.EmeraldConnected else SumaColors.AmberConnecting
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_core_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = SumaColors.TextPrimary
                        )
                        Text(
                            text = if (uiState.isGoCoreLoaded) {
                                stringResource(R.string.settings_core_loaded)
                            } else {
                                stringResource(R.string.settings_core_missing)
                            },
                            fontSize = 12.sp,
                            color = SumaColors.TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    onClick = { showLogsSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    color = SumaColors.BgCard,
                    border = BorderStroke(1.dp, SumaColors.BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = SumaColors.CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_view_logs),
                                color = SumaColors.TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "${uiState.logs.size}",
                            color = SumaColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Contact VPN Creator Card
        AuraGlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showContactSheet = true },
            borderColor = SumaColors.IndigoAccent.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = null,
                    tint = SumaColors.CyanAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.contact_creator_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = SumaColors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.contact_creator_desc),
                        fontSize = 12.sp,
                        color = SumaColors.TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = SumaColors.TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showContactSheet) {
        ContactCreatorSheet(onDismiss = { showContactSheet = false })
    }

    if (showLogsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLogsSheet = false },
            containerColor = SumaColors.BgElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.logs_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = SumaColors.TextPrimary
                    )
                    TextButton(onClick = onClearLogs) {
                        Text(stringResource(R.string.logs_clear))
                    }
                }

                if (uiState.logs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.logs_empty), color = SumaColors.TextMuted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(uiState.logs.reversed()) { entry ->
                            val levelColor = when (entry.level) {
                                "ERROR" -> SumaColors.RedError
                                "WARN" -> SumaColors.AmberConnecting
                                else -> SumaColors.CyanAccent
                            }
                            Text(
                                text = "[${entry.timestamp}] [${entry.level}] ${entry.message}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = levelColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionButton(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SumaColors.CyanAccent.copy(alpha = 0.16f) else SumaColors.BgCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) SumaColors.CyanAccent else SumaColors.BorderSubtle
        )
    ) {
        Box(
            modifier = Modifier.padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) SumaColors.CyanAccent else SumaColors.TextPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = SumaColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = SumaColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SumaColors.CyanAccent
            )
        )
    }
}
