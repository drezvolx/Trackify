package com.blankpages.trackify.ui.update

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.blankpages.trackify.R
import com.blankpages.trackify.ui.theme.TrackifyButton
import com.blankpages.trackify.ui.theme.TrackifyChevron
import com.blankpages.trackify.ui.theme.TrackifyDivider
import com.blankpages.trackify.ui.theme.TrackifyIcons
import com.blankpages.trackify.update.ApkInstaller
import com.blankpages.trackify.update.ReleaseInfo
import com.blankpages.trackify.update.openExternalUrl

@Composable
fun UpdateScreen(
    appVersion: String,
    latestRelease: ReleaseInfo?,
    checkingRelease: Boolean,
    onCheckUpdate: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val hasNewer = latestRelease?.isNewerThan(appVersion) == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTop + 8.dp, bottom = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceVariant)
                        .border(1.dp, scheme.outlineVariant, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = TrackifyIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.action_back),
                        tint = scheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pembaruan",
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero status card (matches HTML: icon + Trackify + version + status + actions)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val appIcon =
                        remember(context) {
                            context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap()
                        }
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = appIcon,
                            contentDescription = null,
                            modifier = Modifier.size(84.dp),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("Trackify", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                        Text(
                            text = if (hasNewer &&
                                latestRelease != null
                            ) {
                                "Versi $appVersion  →  ${latestRelease.tag}"
                            } else {
                                "Versi $appVersion"
                            },
                            fontSize = 14.sp,
                            color = scheme.onSurfaceVariant,
                        )
                    }

                    StatusPill(
                        text = when {
                            checkingRelease -> "Memeriksa pembaruan..."
                            hasNewer -> "Pembaruan tersedia"
                            latestRelease != null -> "Sudah versi terbaru"
                            else -> "Belum dicek"
                        },
                        highlight = hasNewer,
                    )

                    if (checkingRelease) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = scheme.onSurface,
                        )
                    } else if (!hasNewer && latestRelease != null) {
                        Text(
                            "Aplikasi kamu sudah pakai versi terbaru.",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    } else if (latestRelease == null) {
                        Text(
                            "Tekan tombol di bawah untuk cek rilis terbaru.",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    if (hasNewer && latestRelease != null) {
                        val readyApk = ApkInstaller.getReadyApk(context)
                        val downloadStatus = ApkInstaller.getStatus(context)
                        val statusText = when (downloadStatus) {
                            "downloading" -> "Sedang mengunduh APK..."
                            "ready" -> "APK sudah diunduh. Siap dipasang."
                            "failed" -> "Unduhan gagal. Coba lagi."
                            "missing" -> "File unduhan tidak ditemukan. Unduh ulang."
                            else -> ""
                        }
                        TrackifyButton(onClick = {
                            ApkInstaller.downloadAndInstall(context, latestRelease.downloadUrl, latestRelease.url)
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (readyApk != null) "Unduh ulang" else "Unduh", fontWeight = FontWeight.SemiBold)
                        }
                        if (readyApk != null) {
                            TrackifyButton(onClick = {
                                ApkInstaller.installReadyApk(context)
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text("Install ulang")
                            }
                        }
                        TrackifyButton(onClick = {
                            openExternalUrl(context, latestRelease.url)
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text("Catatan rilis")
                        }
                        if (statusText.isNotBlank()) {
                            Text(
                                text = statusText,
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                        Text(
                            text = "APK akan diunduh lewat aplikasi. Setelah selesai, izinkan pemasangan jika diminta.",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    } else {
                        TrackifyButton(
                            onClick = onCheckUpdate,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !checkingRelease,
                        ) {
                            Text(if (checkingRelease) "Memeriksa..." else "Periksa pembaruan")
                        }
                    }
                }
            }

            // (Update) > Latest release
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "YANG BARU",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                if (latestRelease != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = scheme.surface,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            latestRelease.tag,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                        )
                                        StatusPill(
                                            text = if (hasNewer) "Pembaruan tersedia" else "Terpasang",
                                            highlight = hasNewer,
                                        )
                                    }
                                    val title = latestRelease.name.ifBlank { latestRelease.tag }
                                    if (title.isNotBlank()) {
                                        Text(
                                            title,
                                            fontSize = 14.sp,
                                            color = scheme.onSurface,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 20.sp,
                                        )
                                    }
                                }
                            }

                            if (latestRelease.body.isNotBlank()) {
                                TrackifyDivider()
                                Text(
                                    "Perubahan",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurfaceVariant,
                                )
                                Text(
                                    latestRelease.body,
                                    fontSize = 13.sp,
                                    color = scheme.onSurfaceVariant,
                                    lineHeight = 20.sp,
                                )
                            } else {
                                Text("Belum ada catatan rilis.", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                            }

                            TrackifyDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                    openExternalUrl(context, latestRelease.url)
                                }.padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Buka di GitHub",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                )
                                TrackifyChevron()
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = scheme.surface,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                "Belum ada data rilis",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                            Text(
                                "Cek pembaruan untuk memuat rilis terbaru.",
                                fontSize = 13.sp,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Riwayat / Info
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "RIWAYAT",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surface,
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        InfoRow(label = "Versi terpasang", value = appVersion)
                        TrackifyDivider()
                        InfoRow(label = "Lisensi", value = "GNU GPLv3")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, highlight: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(999.dp), color = if (highlight) scheme.onSurface else scheme.surfaceVariant) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlight) scheme.surface else scheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 14.sp, color = scheme.onSurface)
        Text(value, fontSize = 14.sp, color = scheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
    }
}
