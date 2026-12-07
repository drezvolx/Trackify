package com.blankpages.trackify.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.blankpages.trackify.R
import com.blankpages.trackify.ui.theme.TrackifyButton
import com.blankpages.trackify.ui.theme.TrackifyIcons
import com.blankpages.trackify.ui.theme.trackifyFieldColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onFinish: (
        courierName: String,
        logisticsProvider: String,
        ratePerPackage: Double,
        targetAmount: Double,
        dailyReminderEnabled: Boolean,
    ) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val pagerState = rememberPagerState(pageCount = { 6 })
    val scope = rememberCoroutineScope()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var courierName by remember { mutableStateOf("") }
    var logistics by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("1800") }
    var targetText by remember { mutableStateOf("3500000") }
    var reminderEnabled by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .padding(top = statusTop, bottom = navBottom),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pagerState.currentPage > 0) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceVariant)
                            .border(1.dp, scheme.outlineVariant, CircleShape)
                            .clickable {
                                scope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            TrackifyIcons.ChevronLeft,
                            contentDescription = "Kembali",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(36.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (pagerState.currentPage < 5) "Lewati" else "",
                    fontSize = 15.sp,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = pagerState.currentPage < 5) {
                            scope.launch { pagerState.animateScrollToPage(5) }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                when (page) {
                    0 -> OnboardIntroPage()

                    1 -> FeaturePage(
                        label = "Beranda",
                        title = "Catat paket dan pendapatan",
                        subtitle = "Lihat paket dibawa dan terkirim, pendapatan, serta progres target hari ini.",
                        mock = { HomeMock() },
                    )

                    2 -> FeaturePage(
                        label = "Rekap",
                        title = "Rekap tiap bulan",
                        subtitle = "Statistik bulanan, riwayat harian, dan ekspor CSV kapan saja.",
                        mock = { RecapMock() },
                    )

                    3 -> FeaturePage(
                        label = "Lokasi",
                        title = "Simpan lokasi pelanggan",
                        subtitle = "Titik GPS, rute di Maps, dan bagikan lokasi dengan sekali ketuk.",
                        mock = { LocationMock() },
                    )

                    4 -> FeaturePage(
                        label = "Catatan",
                        title = "Catatan lapangan",
                        subtitle = "Tulis catatan, sematkan yang penting, lalu taut ke lokasi pelanggan.",
                        mock = { NotesMock() },
                    )

                    5 -> OnboardSetupPage(
                        courierName = courierName,
                        onCourierName = { courierName = it },
                        logistics = logistics,
                        onLogistics = { logistics = it },
                        rateText = rateText,
                        onRateText = { rateText = it.filter(Char::isDigit) },
                        targetText = targetText,
                        onTargetText = { targetText = it.filter(Char::isDigit) },
                        reminderEnabled = reminderEnabled,
                        onReminderEnabled = { reminderEnabled = it },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(6) { i ->
                    val selected = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(7.dp)
                            .width(if (selected) 22.dp else 7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) scheme.onSurface else scheme.surfaceVariant),
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
                TrackifyButton(
                    onClick = {
                        if (pagerState.currentPage < 5) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onFinish(
                                courierName.trim(),
                                logistics.trim(),
                                rateText.toDoubleOrNull() ?: 1800.0,
                                targetText.toDoubleOrNull() ?: 3_500_000.0,
                                reminderEnabled,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text(
                        if (pagerState.currentPage <
                            5
                        ) {
                            "Lanjut"
                        } else {
                            "Mulai"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardIntroPage() {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        val context = LocalContext.current
        val appIcon =
            remember(context) {
                context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap()
            }
        Box(
            modifier = Modifier.size(120.dp).clip(RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = appIcon,
                contentDescription = null,
                modifier = Modifier.size(120.dp),
            )
        }
        Spacer(modifier = Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoChip("Tanpa internet")
            InfoChip("Data di perangkat")
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text("Trackify", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface, lineHeight = 44.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Catatan harian untuk kurir. Bisa dipakai tanpa internet, semua tersimpan di perangkat kamu.",
            fontSize = 16.sp,
            color = scheme.onSurfaceVariant,
            lineHeight = 24.sp,
        )
    }
}

@Composable
private fun FeaturePage(label: String, title: String, subtitle: String, mock: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Top,
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, fontSize = 12.sp, color = scheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                    Surface(shape = RoundedCornerShape(999.dp), color = scheme.surfaceVariant) {
                        Text(
                            "Contoh",
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                mock()
                MockTabBar(selected = label)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(title, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface, lineHeight = 38.sp)
        Spacer(modifier = Modifier.height(10.dp))
        Text(subtitle, fontSize = 16.sp, color = scheme.onSurfaceVariant, lineHeight = 24.sp)
    }
}

@Composable
private fun MockTabBar(selected: String) {
    val scheme = MaterialTheme.colorScheme
    val tabs = listOf(
        "Beranda" to TrackifyIcons.Home,
        "Rekap" to TrackifyIcons.Table,
        "Lokasi" to TrackifyIcons.MapPin,
        "Catatan" to TrackifyIcons.PageText,
    )
    Row(
        modifier = Modifier.fillMaxWidth().clip(
            RoundedCornerShape(999.dp),
        ).background(scheme.surfaceVariant).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { (name, icon) ->
            val isSel = name == selected
            Box(
                modifier = Modifier.weight(
                    1f,
                ).clip(
                    RoundedCornerShape(999.dp),
                ).background(if (isSel) scheme.onSurface else scheme.surfaceVariant).padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (isSel) scheme.surface else scheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeMock() {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Siap antar hari ini?", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MockStat("Dibawa", "80", Modifier.weight(1f))
            MockStat("Terkirim", "64", Modifier.weight(1f))
        }
        Surface(shape = RoundedCornerShape(16.dp), color = scheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Pendapatan hari ini", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                    Text("Rp115.200", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                }
                Text("80%", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            }
        }
    }
}

@Composable
private fun RecapMock() {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Rekap", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MockStat("Bulan ini", "Rp3,0 jt", Modifier.weight(1f))
            MockStat("Paket", "1.673", Modifier.weight(1f))
            MockStat("Hari aktif", "24", Modifier.weight(1f))
        }
        Surface(shape = RoundedCornerShape(16.dp), color = scheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                listOf(30, 48, 36, 62, 44, 70, 54).forEach { h ->
                    Box(
                        modifier = Modifier.weight(
                            1f,
                        ).height(h.dp).clip(RoundedCornerShape(6.dp)).background(scheme.onSurface.copy(alpha = 0.75f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun LocationMock() {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Lokasi", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        listOf(
            "Rumah Bu Rina" to "Jl. Melati No. 12",
            "Warung Pak Dedi" to "Jl. Kenanga No. 7",
        ).forEach { (name, addr) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(scheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            TrackifyIcons.MapPin,
                            contentDescription = null,
                            tint = scheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                        Text(addr, fontSize = 12.sp, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesMock() {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Catatan", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        listOf(
            "Titip di satpam" to "Paket A12, rumah pagar hitam",
            "COD besok" to "Siapkan uang pas",
        ).forEach { (title, body) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                    Text(body, fontSize = 12.sp, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MockStat(label: String, value: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(14.dp), color = scheme.surfaceVariant, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, fontSize = 11.sp, color = scheme.onSurfaceVariant)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        }
    }
}

@Composable
private fun InfoChip(text: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(999.dp), color = scheme.surfaceVariant) {
        Text(
            text,
            fontSize = 12.sp,
            color = scheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun OnboardSetupPage(
    courierName: String,
    onCourierName: (String) -> Unit,
    logistics: String,
    onLogistics: (String) -> Unit,
    rateText: String,
    onRateText: (String) -> Unit,
    targetText: String,
    onTargetText: (String) -> Unit,
    reminderEnabled: Boolean,
    onReminderEnabled: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val companies = listOf("Sicepat", "J&T", "JNE", "SPX", "AnterAja")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text("Atur dulu", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface, lineHeight = 38.sp)
        Text(
            "Bisa diubah kapan saja di Setelan.",
            fontSize = 15.sp,
            color = scheme.onSurfaceVariant,
            lineHeight = 22.sp,
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = courierName,
                    onValueChange = onCourierName,
                    label = {
                        Text("Nama kurir")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Next,
                    ),
                )
                OutlinedTextField(
                    value = logistics,
                    onValueChange = onLogistics,
                    label = {
                        Text("Perusahaan pengiriman")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Next,
                    ),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    companies.take(3).forEach { c ->
                        CompanyChip(c, selected = logistics.equals(c, true), onClick = { onLogistics(c) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    companies.drop(3).forEach { c ->
                        CompanyChip(c, selected = logistics.equals(c, true), onClick = { onLogistics(c) })
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = onRateText,
                    label = {
                        Text("Tarif per paket (Rp)")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = onTargetText,
                    label = {
                        Text("Target bulanan (Rp)")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        keyboard?.hide()
                        focusManager.clearFocus()
                    }),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Pengingat harian", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = scheme.onSurface)
                    Text("Bisa diubah nanti di Setelan", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                }
                Switch(checked = reminderEnabled, onCheckedChange = onReminderEnabled)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun CompanyChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.clip(
            RoundedCornerShape(999.dp),
        ).background(
            if (selected) scheme.onSurface else scheme.surfaceVariant,
        ).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text,
            fontSize = 13.sp,
            color = if (selected) scheme.surface else scheme.onSurface,
            fontWeight = FontWeight.Medium,
        )
    }
}
