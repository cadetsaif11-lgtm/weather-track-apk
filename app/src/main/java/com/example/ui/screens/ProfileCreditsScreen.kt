package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.LocalIsDarkTheme

private const val APK_DOWNLOAD_URL =
    "https://github.com/cadetsaif11-lgtm/weather-track-apk/releases/latest/download/WeatherTrack.apk"

@Composable
fun ProfileCreditsScreen(
    displayName: String,
    email: String?,
    themeMode: ThemeMode,
    useCelsius: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectUnit: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 110.dp)
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryInk = if (isDark) Color.White else Color(0xFF0F172A)
    val secondaryInk = if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF334155)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = bottomContentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Account & Credits",
                    style = MaterialTheme.typography.headlineLarge,
                    color = primaryInk
                )
            }

            // Signed-In Google Account Card
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = 20.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LiquidGlassCard(
                                shape = CircleShape,
                                contentPadding = 14.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "User profile",
                                    tint = primaryInk,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName.ifBlank { "WeatherTrack User" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = primaryInk
                                )
                                if (!email.isNullOrBlank()) {
                                    Text(
                                        text = email,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = secondaryInk
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Google Cloud Sync Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF38BDF8)
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryInk),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sign Out",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Appearance & Units Card
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = 20.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = "APPEARANCE & UNITS",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryInk
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Theme Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryInk
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeChoicePill(
                                    label = "System",
                                    icon = Icons.Rounded.SettingsBrightness,
                                    selected = themeMode == ThemeMode.SYSTEM,
                                    primaryInk = primaryInk,
                                    onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_system_pill")
                                )
                                ThemeChoicePill(
                                    label = "Light",
                                    icon = Icons.Rounded.LightMode,
                                    selected = themeMode == ThemeMode.LIGHT,
                                    primaryInk = primaryInk,
                                    onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_light_pill")
                                )
                                ThemeChoicePill(
                                    label = "Dark",
                                    icon = Icons.Rounded.DarkMode,
                                    selected = themeMode == ThemeMode.DARK,
                                    primaryInk = primaryInk,
                                    onClick = { onSelectThemeMode(ThemeMode.DARK) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_dark_pill")
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Temperature Scale",
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryInk
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeChoicePill(
                                    label = "Celsius (°C)",
                                    icon = Icons.Rounded.Thermostat,
                                    selected = useCelsius,
                                    primaryInk = primaryInk,
                                    onClick = { onSelectUnit(true) },
                                    modifier = Modifier.weight(1f)
                                )
                                ThemeChoicePill(
                                    label = "Fahrenheit (°F)",
                                    icon = Icons.Rounded.Thermostat,
                                    selected = !useCelsius,
                                    primaryInk = primaryInk,
                                    onClick = { onSelectUnit(false) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Developer & Application Credits Section
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("credits_section_card"),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = 22.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "CREDITS",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryInk
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LiquidGlassCard(
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = 12.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = "Developer Credit",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Abdullah Saif Bin Nazrul",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryInk
                                )
                                Text(
                                    text = "Lead Developer & UI Architect",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = secondaryInk
                                )
                            }
                        }

                        Text(
                            text = "WeatherTrack combines minimalist liquid glass surfaces, interactive atmospheric physics, and real-time global forecasts across every country.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryInk
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = secondaryInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Weather & Geocoding Data: Open-Meteo • Version 1.0",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryInk
                            )
                        }
                    }
                }
            }

            // Share & Download App APK Card
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("download_share_apk_card"),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = 22.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "DOWNLOAD & SHARE APK",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryInk
                        )

                        Text(
                            text = APK_DOWNLOAD_URL,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeChoicePill(
                                label = "Download",
                                icon = Icons.Rounded.Download,
                                selected = true,
                                primaryInk = primaryInk,
                                onClick = {
                                    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(APK_DOWNLOAD_URL))
                                    context.startActivity(viewIntent)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_apk_button")
                            )
                            ThemeChoicePill(
                                label = "Copy",
                                icon = Icons.Rounded.ContentCopy,
                                selected = false,
                                primaryInk = primaryInk,
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("WeatherTrack APK Link", APK_DOWNLOAD_URL))
                                    Toast.makeText(context, "Download link copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("copy_apk_link_button")
                            )
                            ThemeChoicePill(
                                label = "Share",
                                icon = Icons.Rounded.Share,
                                selected = false,
                                primaryInk = primaryInk,
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Download WeatherTrack Android App")
                                        putExtra(Intent.EXTRA_TEXT, "Download WeatherTrack APK:\n$APK_DOWNLOAD_URL")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share WeatherTrack APK Link"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_apk_link_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeChoicePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    primaryInk: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassPill(
        selected = selected,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primaryInk,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = primaryInk,
                maxLines = 1
            )
        }
    }
}
