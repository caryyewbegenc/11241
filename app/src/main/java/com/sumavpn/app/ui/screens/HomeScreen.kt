package com.sumavpn.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumavpn.app.R
import com.sumavpn.app.data.model.VpnStatus
import com.sumavpn.app.ui.MainUiState
import com.sumavpn.app.ui.components.AuraGlassCard
import com.sumavpn.app.ui.components.ContactCreatorSheet
import com.sumavpn.app.ui.components.LatencyPill
import com.sumavpn.app.ui.components.ProtocolBadge
import com.sumavpn.app.ui.components.SumaLogoBadge
import com.sumavpn.app.ui.theme.SumaColors
import com.sumavpn.app.util.Formatters

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onToggleConnection: () -> Unit,
    onOpenServers: () -> Unit,
    onQuickPaste: (String) -> Unit,
    onEmptyClipboard: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val vpn = uiState.vpn
    var showContactSheet by remember { mutableStateOf(false) }

    val accentColor by animateColorAsState(
        targetValue = when (vpn.status) {
            VpnStatus.CONNECTED -> SumaColors.EmeraldConnected
            VpnStatus.CONNECTING, VpnStatus.DISCONNECTING -> SumaColors.AmberConnecting
            VpnStatus.ERROR -> SumaColors.RedError
            VpnStatus.DISCONNECTED -> SumaColors.CyanAccent
        },
        label = "accentColor"
    )

    val statusText = when (vpn.status) {
        VpnStatus.CONNECTED -> stringResource(R.string.status_connected)
        VpnStatus.CONNECTING -> stringResource(R.string.status_connecting)
        VpnStatus.DISCONNECTING -> stringResource(R.string.status_disconnecting)
        VpnStatus.ERROR -> stringResource(R.string.status_error)
        VpnStatus.DISCONNECTED -> stringResource(R.string.status_disconnected)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SumaLogoBadge(size = 40.dp)
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = SumaColors.TextPrimary
                    )
                    Text(
                        text = if (uiState.isGoCoreLoaded) {
                            stringResource(R.string.go_core_active)
                        } else {
                            stringResource(R.string.go_core_standby)
                        },
                        fontSize = 11.sp,
                        color = if (uiState.isGoCoreLoaded) SumaColors.EmeraldConnected else SumaColors.TextSecondary
                    )
                }
            }

            // Quick EN / RU Language Switcher Pill
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(50),
                color = SumaColors.BgCard,
                border = BorderStroke(1.dp, SumaColors.BorderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = SumaColors.CyanAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (uiState.settings.languageCode == "ru") "RU" else "EN",
                        color = SumaColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Animated Connection Orb
        ConnectionOrb(
            status = vpn.status,
            accentColor = accentColor,
            onClick = onToggleConnection
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = statusText,
            style = MaterialTheme.typography.headlineMedium,
            color = accentColor
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = when {
                vpn.status == VpnStatus.CONNECTED -> Formatters.formatDuration(vpn.uptimeSec)
                vpn.status == VpnStatus.ERROR && !vpn.errorMessage.isNullOrBlank() -> vpn.errorMessage
                vpn.status == VpnStatus.DISCONNECTED -> stringResource(R.string.tap_to_connect)
                else -> stringResource(R.string.tap_to_disconnect)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (vpn.status == VpnStatus.ERROR) SumaColors.RedError else SumaColors.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Active Server Card
        AuraGlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenServers,
            borderColor = if (vpn.status == VpnStatus.CONNECTED) {
                SumaColors.EmeraldConnected.copy(alpha = 0.5f)
            } else {
                SumaColors.BorderSubtle
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SumaColors.BgCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = SumaColors.CyanAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                val node = uiState.selectedNode
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.selected_server),
                        fontSize = 11.sp,
                        color = SumaColors.TextMuted
                    )
                    if (node != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = node.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = SumaColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            ProtocolBadge(protocol = node.protocol)
                        }
                        Text(
                            text = "${node.host}:${node.port}",
                            fontSize = 12.sp,
                            color = SumaColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.no_server_selected),
                            style = MaterialTheme.typography.titleMedium,
                            color = SumaColors.TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.no_server_hint),
                            fontSize = 12.sp,
                            color = SumaColors.TextSecondary
                        )
                    }
                }

                if (node != null && node.latencyMs >= 0L) {
                    LatencyPill(latencyMs = node.latencyMs)
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = SumaColors.TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Active Subscription Users Card (only for the currently selected subscription)
        val activeSub = uiState.selectedSubscription
        if (activeSub != null) {
            AuraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            tint = SumaColors.CyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.active_users_label),
                                fontSize = 11.sp,
                                color = SumaColors.TextMuted
                            )
                            Text(
                                text = activeSub.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = SumaColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    val usersText = when {
                        activeSub.activeUsersCount >= 0 && activeSub.maxUsersLimit > 0 ->
                            stringResource(R.string.active_users_with_limit, activeSub.activeUsersCount, activeSub.maxUsersLimit)
                        activeSub.activeUsersCount >= 0 ->
                            stringResource(R.string.active_users_count, activeSub.activeUsersCount)
                        else ->
                            stringResource(R.string.active_users_not_reported)
                    }
                    Text(
                        text = usersText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeSub.activeUsersCount >= 0) SumaColors.EmeraldConnected else SumaColors.TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        // Live Speed & Traffic Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TelemetryCard(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.download_label),
                speed = Formatters.formatSpeed(vpn.rxSpeed),
                total = "${stringResource(R.string.total_label)}: ${Formatters.formatBytes(vpn.rxBytes)}",
                icon = Icons.Rounded.ArrowDownward,
                accent = SumaColors.EmeraldConnected
            )
            TelemetryCard(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.upload_label),
                speed = Formatters.formatSpeed(vpn.txSpeed),
                total = "${stringResource(R.string.total_label)}: ${Formatters.formatBytes(vpn.txBytes)}",
                icon = Icons.Rounded.ArrowUpward,
                accent = SumaColors.CyanAccent
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Happ / Subscription Clipboard Paste Banner
        AuraGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SumaColors.BgCard,
            onClick = {
                val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                if (clip.isNotEmpty()) {
                    onQuickPaste(clip)
                } else {
                    onEmptyClipboard()
                }
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    tint = SumaColors.CyanAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.paste_from_clipboard),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SumaColors.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Contact VPN Creator Card
        AuraGlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showContactSheet = true },
            borderColor = SumaColors.IndigoAccent.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = null,
                    tint = SumaColors.CyanAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.contact_creator_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SumaColors.TextPrimary
                    )
                    Text(
                        text = "Telegram • WhatsApp • Link Messenger",
                        fontSize = 11.sp,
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
    }

    if (showContactSheet) {
        ContactCreatorSheet(onDismiss = { showContactSheet = false })
    }
}

@Composable
private fun ConnectionOrb(
    status: VpnStatus,
    accentColor: Color,
    onClick: () -> Unit
) {
    val isActive = status == VpnStatus.CONNECTED || status == VpnStatus.CONNECTING
    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isActive) 1.18f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (status == VpnStatus.CONNECTING) 900 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier.size(210.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer diffused glow ring
        Box(
            modifier = Modifier
                .size(196.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isActive) 0.28f else 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Middle border ring
        Surface(
            modifier = Modifier.size(156.dp),
            shape = CircleShape,
            color = SumaColors.BgElevated,
            border = BorderStroke(2.dp, accentColor.copy(alpha = if (isActive) 0.8f else 0.35f))
        ) {}

        // Inner interactive power button
        Box(
            modifier = Modifier
                .size(128.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isActive) 0.32f else 0.16f),
                            SumaColors.BgCard
                        )
                    )
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PowerSettingsNew,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(54.dp)
            )
        }
    }
}

@Composable
private fun TelemetryCard(
    modifier: Modifier = Modifier,
    title: String,
    speed: String,
    total: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color
) {
    AuraGlassCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = SumaColors.TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = speed,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SumaColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = total,
                fontSize = 11.sp,
                color = SumaColors.TextMuted
            )
        }
    }
}
