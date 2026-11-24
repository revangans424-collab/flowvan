package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.system.DeviceControlHelper
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSquircleIcon
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.liquidGlassSurface

private data class DeveloperSocialLink(
    val platform: String,
    val handle: String,
    val url: String,
    val accent: Color,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun AboutDeveloperScreen() {
    val context = LocalContext.current

    val socialLinks = listOf(
        DeveloperSocialLink(
            platform = "Web Portofolio",
            handle = "lowvanss.my.id",
            url = "https://lowvanss.my.id",
            accent = CyanElectric,
            icon = Icons.Rounded.Language,
            tag = "dev_portfolio_card"
        ),
        DeveloperSocialLink(
            platform = "Saluran WhatsApp",
            handle = "WhatsApp Channel • R Space",
            url = "https://whatsapp.com/channel/0029VbDWnwM7j6fyveQOUp3Y",
            accent = EmeraldMint,
            icon = Icons.Rounded.Forum,
            tag = "dev_whatsapp_channel_card"
        ),
        DeveloperSocialLink(
            platform = "Instagram",
            handle = "@lowvanss",
            url = "https://www.instagram.com/lowvanss?xtok=ZDZlMDdjOW5mMDJ1",
            accent = RoseCoral,
            icon = Icons.Rounded.CameraAlt,
            tag = "dev_instagram_card"
        ),
        DeveloperSocialLink(
            platform = "Telegram",
            handle = "t.me/lowvanss",
            url = "https://t.me/lowvanss",
            accent = CyanElectric,
            icon = Icons.AutoMirrored.Rounded.Send,
            tag = "dev_telegram_card"
        ),
        DeveloperSocialLink(
            platform = "TikTok",
            handle = "@rizkyrevanditapra",
            url = "https://www.tiktok.com/@rizkyrevanditapra?_r=1&_t=ZS-9BQD7tboDNi",
            accent = IndigoElectric,
            icon = Icons.Rounded.PlayCircle,
            tag = "dev_tiktok_card"
        )
    )

    fun openUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Tidak dapat membuka tautan", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Full-bleed Outer Space Cover Banner + Profile Photo & Developer Info
        item {
            LiquidGlassCard(
                cornerRadius = 28.dp,
                accentGlow = CyanElectric,
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Full-card Outer Space Background (fills top to bottom)
                    Image(
                        painter = painterResource(id = R.drawable.img_developer_space_cover),
                        contentDescription = "Background luar angkasa profil developer",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    // Gentle bottom scrim so space art stays visible full-bleed & text stays crisp
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.38f to MidnightBlack.copy(alpha = 0.22f),
                                        0.72f to MidnightBlack.copy(alpha = 0.62f),
                                        1.0f to MidnightBlack.copy(alpha = 0.82f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .clip(CircleShape)
                                .background(MidnightBlack.copy(alpha = 0.65f))
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(CyanElectric, IndigoElectric))
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                                .padding(3.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_developer_profile),
                                contentDescription = "Foto profil developer Rizki Revandita Pratama",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .liquidGlassSurface(
                                    shape = RoundedCornerShape(50),
                                    tintColor = Color(0x66060913),
                                    accentGlow = CyanElectric
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = CyanElectric,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "DEVELOPER R SPACE",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanElectric,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "RIZKI REVANDITA PRATAMA",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Membangun R Space sebagai asisten mengambang serbaguna—mulai dari Mini Browser AI, Crop Layar instan, terjemahan, hingga alat produktivitas gratis tanpa iklan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.80f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Portofolio, Saluran & Sosial Media",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(socialLinks.size) { idx ->
            val social = socialLinks[idx]
            LiquidGlassCard(
                cornerRadius = 22.dp,
                accentGlow = social.accent,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                onClick = { openUrl(social.url) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(social.tag)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassSquircleIcon(
                        icon = social.icon,
                        contentDescription = social.platform,
                        accent = social.accent,
                        size = 44.dp,
                        iconSize = 22.dp,
                        cornerRadius = 15.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = social.platform,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = social.handle,
                            style = MaterialTheme.typography.bodySmall,
                            color = social.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = {
                        DeviceControlHelper.copyToClipboard(context, social.platform, social.url)
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin link ${social.platform}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = { openUrl(social.url) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Buka ${social.platform}",
                            tint = social.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        item {
            LiquidGlassCard(
                cornerRadius = 22.dp,
                accentGlow = EmeraldMint,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassSquircleIcon(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        accent = EmeraldMint,
                        size = 40.dp,
                        iconSize = 20.dp,
                        cornerRadius = 13.dp
                    )
                    Column {
                        Text(
                            text = "R Space • v1.0",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Terima kasih sudah menggunakan R Space. Kunjungi portofolio & gabung Saluran WhatsApp untuk info update terbaru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
