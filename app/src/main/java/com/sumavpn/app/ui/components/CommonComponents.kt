package com.sumavpn.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumavpn.app.R
import com.sumavpn.app.ui.theme.SumaColors

@Composable
fun SumaLogoBadge(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0D1B2A), Color(0xFF132238))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(size * 1.15f)
        )
    }
}

@Composable
fun AuraGlassCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SumaColors.BgElevated,
    borderColor: Color = SumaColors.BorderSubtle,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun ProtocolBadge(protocol: String, modifier: Modifier = Modifier) {
    val accent = when (protocol.lowercase()) {
        "vless" -> SumaColors.CyanAccent
        "happ" -> SumaColors.IndigoAccent
        "trojan" -> Color(0xFFEC4899)
        "vmess" -> Color(0xFF8B5CF6)
        "hysteria2", "hy2" -> SumaColors.AmberConnecting
        else -> SumaColors.EmeraldConnected
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = protocol.uppercase(),
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun LatencyPill(latencyMs: Long, modifier: Modifier = Modifier) {
    val (label, color) = when {
        latencyMs < 0L -> "-- ms" to SumaColors.TextMuted
        latencyMs < 120L -> "${latencyMs} ms" to SumaColors.EmeraldConnected
        latencyMs < 280L -> "${latencyMs} ms" to SumaColors.AmberConnecting
        else -> "${latencyMs} ms" to SumaColors.RedError
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactCreatorSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SumaColors.BgElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SumaLogoBadge(size = 42.dp)
                Column {
                    Text(
                        text = stringResource(R.string.contact_creator_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = SumaColors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.contact_creator_desc),
                        fontSize = 12.sp,
                        color = SumaColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            MessengerActionRow(
                title = stringResource(R.string.contact_telegram),
                handle = "@sudo_604",
                icon = Icons.Rounded.Send,
                accent = Color(0xFF26A5E4),
                onClick = {
                    openMessengerProfile(
                        context = context,
                        handle = "@sudo_604",
                        primaryUri = "tg://resolve?domain=sudo_604",
                        fallbackUri = "https://t.me/sudo_604",
                        targetPackage = null
                    )
                }
            )

            MessengerActionRow(
                title = stringResource(R.string.contact_whatsapp),
                handle = "@sudo604",
                icon = Icons.Rounded.Chat,
                accent = Color(0xFF25D366),
                onClick = {
                    openMessengerProfile(
                        context = context,
                        handle = "@sudo604",
                        primaryUri = "https://wa.me/sudo604",
                        fallbackUri = "https://wa.me/sudo604",
                        targetPackage = "com.whatsapp"
                    )
                }
            )

            MessengerActionRow(
                title = stringResource(R.string.contact_link_messenger),
                handle = "@sudo604",
                icon = Icons.Rounded.Forum,
                accent = Color(0xFF6366F1),
                onClick = {
                    openMessengerProfile(
                        context = context,
                        handle = "@sudo604",
                        primaryUri = "https://linkmessenger.me/sudo604",
                        fallbackUri = "https://linkmessenger.me/sudo604",
                        targetPackage = "org.linkmessenger.me"
                    )
                }
            )
        }
    }
}

@Composable
private fun MessengerActionRow(
    title: String,
    handle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SumaColors.BgCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SumaColors.TextPrimary
                )
                Text(
                    text = handle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = accent
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = SumaColors.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun openMessengerProfile(
    context: Context,
    handle: String,
    primaryUri: String,
    fallbackUri: String,
    targetPackage: String?
) {
    // Copy username handle to clipboard so it can also be pasted immediately if needed.
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Suma VPN Contact", handle))
        Toast.makeText(
            context,
            context.getString(R.string.contact_handle_copied, handle),
            Toast.LENGTH_SHORT
        ).show()
    }

    // 1. Try direct deep link inside target messenger package if specified.
    if (!targetPackage.isNullOrBlank()) {
        val pkgDeepLink = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(primaryUri)).apply {
                setPackage(targetPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
        if (pkgDeepLink.isSuccess) return

        // 2. Fallback: launch the messenger app directly so the user can paste @handle immediately.
        val launchApp = runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(targetPackage)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null) {
                context.startActivity(launchIntent)
                return
            }
        }
        if (launchApp.isSuccess) return
    }

    // 3. Try primary URI via default handler, then fallback web URL.
    val primaryAttempt = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(primaryUri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
    if (primaryAttempt.isFailure) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
