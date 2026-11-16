package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoseCoral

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
        // Facebook-style Outer Space Cover Banner + Overlapping Circular Profile Photo
        item {
            val cardBg = MaterialTheme.colorScheme.surfaceVariant
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Outer Space Cover Banner (Top)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_developer_space_cover),
                            contentDescription = "Background luar angkasa profil developer",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            cardBg.copy(alpha = 0.35f),
                                            cardBg.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )
                    }

                    // Overlapping Circular Profile Picture + Info
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 104.dp, start = 20.dp, end = 20.dp, bottom = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(CircleShape)
                                .background(cardBg)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(CyanElectric, IndigoElectric))
                                )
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

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(CyanElectric.copy(alpha = 0.16f))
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
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Membangun R Space sebagai asisten mengambang serbaguna—mulai dari Mini Browser AI, Crop Layar instan, terjemahan, hingga alat produktivitas gratis tanpa iklan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(social.tag)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { openUrl(social.url) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(social.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = social.icon,
                            contentDescription = social.platform,
                            tint = social.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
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
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianBackground.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        RoundedCornerShape(18.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = EmeraldMint,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "R Space • v1.0",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Terima kasih sudah menggunakan R Space. Kunjungi portofolio & gabung Saluran WhatsApp untuk info update terbaru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        }
    }
}
