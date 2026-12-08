package com.blankpages.trackify.ui.locations

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import com.blankpages.trackify.R
import com.blankpages.trackify.data.location.DeviceLocationSource
import com.blankpages.trackify.data.location.MapLinkResolver
import com.blankpages.trackify.data.performance.DevicePerformance
import com.blankpages.trackify.domain.MapUrlParser
import com.blankpages.trackify.domain.SavedLocation
import com.blankpages.trackify.domain.TrackifyEngine
import com.blankpages.trackify.performance.rememberAdaptiveListState
import com.blankpages.trackify.ui.theme.BackdropBlur
import com.blankpages.trackify.ui.theme.BlurFade
import com.blankpages.trackify.ui.theme.GlassState
import com.blankpages.trackify.ui.theme.LocalGlassState
import com.blankpages.trackify.ui.theme.LocalPinnedBottomPadding
import com.blankpages.trackify.ui.theme.ScreenTitle
import com.blankpages.trackify.ui.theme.TrackifyButton
import com.blankpages.trackify.ui.theme.TrackifyCard
import com.blankpages.trackify.ui.theme.TrackifyColors
import com.blankpages.trackify.ui.theme.TrackifyDialog
import com.blankpages.trackify.ui.theme.TrackifyGradients
import com.blankpages.trackify.ui.theme.TrackifyIconButton
import com.blankpages.trackify.ui.theme.TrackifyIcons
import com.blankpages.trackify.ui.theme.TrackifyTextButton
import com.blankpages.trackify.ui.theme.TrackifyTopBar
import com.blankpages.trackify.ui.theme.glassRoot
import com.blankpages.trackify.ui.theme.trackifyFieldColors
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun SavedLocation.displayTitle(): String = customerName.trim().ifBlank {
    stringResource(R.string.location_customer_number, id.coerceAtLeast(1))
}

private fun SavedLocation.displaySubtitle(): String = landmarkNote.trim().ifBlank {
    String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LocationsScreen(
    locations: List<SavedLocation>,
    favoriteLocationIds: Set<Int> = emptySet(),
    onSaveLocation: (SavedLocation, Boolean) -> Unit,
    onDeleteLocation: (SavedLocation) -> Unit,
    onToggleFavorite: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val scheme = MaterialTheme.colorScheme
    val perf = DevicePerformance.config(context)
    val adaptive = rememberAdaptiveListState()

    val scrolled by remember(adaptive.listState) {
        derivedStateOf {
            adaptive.listState.firstVisibleItemIndex > 0 ||
                adaptive.listState.firstVisibleItemScrollOffset > 8
        }
    }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val glassState = remember { GlassState() }

    var query by rememberSaveable { mutableStateOf("") }
    var currentLat by remember { mutableStateOf<Double?>(null) }
    var currentLon by remember { mutableStateOf<Double?>(null) }
    var lastFixTime by remember { mutableStateOf<Long?>(null) }
    var lastAccuracy by remember { mutableStateOf<Float?>(null) }
    var gpsEnabled by remember { mutableStateOf(DeviceLocationSource.isGpsEnabled(context)) }
    var permissionGranted by remember { mutableStateOf(DeviceLocationSource.hasPermission(context)) }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var selectedDetailId by rememberSaveable { mutableStateOf<Int?>(null) }
    val detailEntry = remember(locations, selectedDetailId, currentLat, currentLon) {
        val loc = locations.find { it.id == selectedDetailId } ?: return@remember null
        val lat = currentLat
        val lon = currentLon
        val dist = if (lat != null && lon != null) {
            TrackifyEngine.distanceMeters(lat, lon, loc.latitude, loc.longitude)
        } else {
            null
        }
        loc to dist
    }
    var editingTarget by remember { mutableStateOf<SavedLocation?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<SavedLocation?>(null) }

    fun applyFix(loc: Location) {
        currentLat = loc.latitude
        currentLon = loc.longitude
        lastFixTime = loc.time
        lastAccuracy = loc.accuracy
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        permissionGranted = granted
        if (granted) {
            gpsEnabled = DeviceLocationSource.isGpsEnabled(context)
            DeviceLocationSource.requestFresh(context) { loc ->
                if (loc != null) {
                    applyFix(loc)
                    Toast.makeText(
                        context,
                        context.getString(R.string.location_gps_live_toast, loc.accuracy.roundToInt()),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.location_unavailable),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        } else {
            val activity = context as? Activity
            val permanentlyDenied = activity?.let {
                !ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_FINE_LOCATION)
            } ?: false
            if (permanentlyDenied) {
                showPermissionRationale = true
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.location_permission_denied_toast),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun refreshLocation() {
        if (!permissionGranted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
            return
        }
        gpsEnabled = DeviceLocationSource.isGpsEnabled(context)
        if (!gpsEnabled) {
            Toast.makeText(
                context,
                context.getString(R.string.location_gps_disabled_toast),
                Toast.LENGTH_SHORT,
            ).show()
            DeviceLocationSource.openGpsSettings(context)
            return
        }
        DeviceLocationSource.requestFresh(context) { loc ->
            if (loc != null) {
                applyFix(loc)
                Toast.makeText(
                    context,
                    context.getString(R.string.location_gps_updated_toast, loc.accuracy.roundToInt()),
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.location_unavailable),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        gpsEnabled = DeviceLocationSource.isGpsEnabled(context)
        DeviceLocationSource.lastKnown(context)?.let(::applyFix)
    }

    DisposableEffect(permissionGranted) {
        if (!permissionGranted) {
            onDispose {}
        } else {
            val stopUpdates = DeviceLocationSource.startContinuous(context, perf) { loc ->
                gpsEnabled = DeviceLocationSource.isGpsEnabled(context)
                applyFix(loc)
            }
            onDispose { stopUpdates() }
        }
    }

    val filtered = remember(locations, query, currentLat, currentLon, favoriteLocationIds) {
        TrackifyEngine.filterLocations(locations, query, currentLat, currentLon, favoriteLocationIds)
    }

    fun openEditor(target: SavedLocation?) {
        selectedDetailId = null
        editingTarget = target
        showEditor = true
    }

    val title = stringResource(R.string.tab_locations)
    Box(modifier = Modifier.fillMaxSize().background(TrackifyGradients.background())) {
        LazyColumn(
            state = adaptive.listState,
            modifier = Modifier
                .fillMaxSize()
                .glassRoot(glassState)
                .then(
                    if (showEditor || selectedDetailId != null ||
                        showPermissionRationale
                    ) {
                        Modifier.blur(10.dp)
                    } else {
                        Modifier
                    },
                ),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop + 64.dp,
                bottom = LocalPinnedBottomPadding.current.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "loc_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = {
                                Text(
                                    stringResource(R.string.location_search_hint),
                                    fontSize = 13.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                            ),
                            keyboardActions = KeyboardActions(onSearch = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }, onDone = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }),
                            shape = RoundedCornerShape(12.dp),
                            colors = trackifyFieldColors(),
                            modifier = Modifier.weight(1f).height(48.dp),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(scheme.surfaceVariant)
                                .border(1.dp, scheme.outlineVariant, CircleShape)
                                .clickable { openEditor(null) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.action_add),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                        }
                    }
                }
            }

            when {
                locations.isEmpty() -> {
                    item(key = "loc_empty_all") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, scheme.outline, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = TrackifyIcons.MapPin,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.location_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                TrackifyButton(
                                    onClick = { openEditor(null) },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.location_empty_cta),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }

                filtered.isEmpty() -> {
                    item(key = "loc_empty_filter") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.location_no_match),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurfaceVariant,
                                )
                                TrackifyTextButton(
                                    onClick = { query = "" },
                                ) {
                                    Text(
                                        stringResource(R.string.location_reset_search),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    item(key = "loc_hero_carousel") {
                        val carouselItems = filtered
                        val currentItems by rememberUpdatedState(carouselItems)
                        val carouselState = rememberCarouselState { currentItems.size }
                        val itemIds = remember(carouselItems) { carouselItems.map { it.first.id } }
                        LaunchedEffect(carouselState, itemIds) {
                            if (carouselState.currentItem >= currentItems.size) {
                                carouselState.scrollToItem(0)
                            }
                            while (true) {
                                delay(5000)
                                val size = currentItems.size
                                if (size > 1 && !carouselState.isScrollInProgress) {
                                    val nextIndex = (carouselState.currentItem + 1) % size
                                    carouselState.animateScrollToItem(nextIndex)
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Sorotan",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            HorizontalCenteredHeroCarousel(
                                state = carouselState,
                                maxItemWidth = 320.dp,
                                itemSpacing = 8.dp,
                                contentPadding = PaddingValues(horizontal = 0.dp),
                                modifier = Modifier.fillMaxWidth().height(320.dp),
                            ) { index ->
                                val entry = currentItems.getOrNull(index) ?: return@HorizontalCenteredHeroCarousel
                                val loc = entry.first
                                val locTitle = loc.displayTitle()
                                val locPhoto = rememberDecodedPhoto(loc.photoPath, perf, defer = adaptive.deferDecode)
                                val distanceText =
                                    entry.second?.let { TrackifyEngine.formatDistance(it) } ?: loc.displaySubtitle()

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .maskClip(MaterialTheme.shapes.extraLarge)
                                        .maskBorder(
                                            BorderStroke(1.dp, scheme.outlineVariant),
                                            MaterialTheme.shapes.extraLarge,
                                        )
                                        .clickable { selectedDetailId = loc.id },
                                ) {
                                    if (locPhoto != null) {
                                        Image(
                                            bitmap = locPhoto,
                                            contentDescription = locTitle,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxSize().background(scheme.surfaceVariant),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = TrackifyIcons.MapPin,
                                                contentDescription = null,
                                                tint = scheme.onSurfaceVariant,
                                                modifier = Modifier.size(40.dp),
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                                    colors = listOf(
                                                        TrackifyColors.Transparent,
                                                        TrackifyColors.Transparent,
                                                        TrackifyColors.Black.copy(alpha = 0.72f),
                                                    ),
                                                ),
                                            ),
                                    )

                                    Column(
                                        modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = locTitle,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TrackifyColors.Inverse,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = distanceText,
                                            fontSize = 13.sp,
                                            color = TrackifyColors.Inverse.copy(alpha = 0.82f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "loc_all") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.location_all),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.location_places, filtered.size),
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                )
                            }

                            filtered.forEach { entry ->
                                androidx.compose.runtime.key(entry.first.id) {
                                    val loc = entry.first
                                    val locTitle = loc.displayTitle()
                                    val initialCode = locTitle.take(1).uppercase(Locale.forLanguageTag("id-ID"))
                                    val thumb = rememberDecodedPhoto(loc.photoPath, perf, defer = adaptive.deferDecode)
                                    val isFav = loc.id in favoriteLocationIds
                                    val distanceLabel = entry.second?.let { meters ->
                                        val cLat = currentLat
                                        val cLon = currentLon
                                        val isArrived = if (cLat != null && cLon != null) {
                                            TrackifyEngine.isGeofenceArrived(
                                                cLat,
                                                cLon,
                                                loc.latitude,
                                                loc.longitude,
                                                50.0,
                                            )
                                        } else {
                                            meters < 50.0
                                        }
                                        if (isArrived) "Tiba (<50m)" else TrackifyEngine.formatDistance(meters)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = scheme.surface,
                                        border = BorderStroke(1.dp, scheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth().clickable { selectedDetailId = loc.id },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(scheme.surfaceVariant),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (thumb != null) {
                                                    Image(
                                                        bitmap = thumb,
                                                        contentDescription = locTitle,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Crop,
                                                    )
                                                } else {
                                                    Text(
                                                        text = initialCode,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = scheme.onSurface,
                                                    )
                                                }
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = locTitle,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = scheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = listOfNotNull(
                                                        distanceLabel,
                                                        loc.displaySubtitle(),
                                                    ).joinToString(" · "),
                                                    fontSize = 12.sp,
                                                    color = scheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }

                                            TrackifyIconButton(
                                                onClick = { onToggleFavorite(loc.id) },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (isFav) {
                                                        TrackifyIcons.StarFilled
                                                    } else {
                                                        TrackifyIcons.StarOutlined
                                                    },
                                                    contentDescription = stringResource(
                                                        if (isFav) {
                                                            R.string.location_favorite_unpin
                                                        } else {
                                                            R.string.location_favorite_pin
                                                        },
                                                    ),
                                                    tint = if (isFav) scheme.primary else scheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(scheme.surfaceVariant)
                                                    .border(1.dp, scheme.outlineVariant, CircleShape)
                                                    .clickable { openMapNavigation(context, loc, locTitle) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "\u2197",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = scheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        BackdropBlur(
            state = glassState,
            modifier = Modifier
                .fillMaxWidth()
                .height(statusTop + 150.dp),
            blurRadius = 24f,
            fade = BlurFade.TOP_DOWN,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTop + 8.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface.copy(alpha = if (scrolled) 0f else 1f),
                    maxLines = 1,
                )
            }
        }

        BackdropBlur(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(180.dp),
            state = glassState,
            blurRadius = 24f,
            tint = TrackifyColors.Transparent,
            fade = BlurFade.BOTTOM_UP,
        )
    }

    detailEntry?.let { entry ->
        val target = entry.first
        val targetTitle = target.displayTitle()
        val coordStr = String.format(Locale.US, "%.6f, %.6f", target.latitude, target.longitude)
        val detailPhoto = rememberDecodedPhoto(target.photoPath, perf)
        TrackifyDialog(
            onDismissRequest = { selectedDetailId = null },
            title = {
                Text(
                    targetTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (detailPhoto != null) {
                        Image(
                            bitmap = detailPhoto,
                            contentDescription = stringResource(R.string.location_detail_photo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Text(
                        text = stringResource(R.string.location_coordinates, coordStr),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = scheme.onSurfaceVariant,
                    )
                    entry.second?.let { meters ->
                        Text(
                            text = stringResource(
                                R.string.location_distance,
                                TrackifyEngine.formatDistance(meters),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    if (target.landmarkNote.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(scheme.surfaceVariant)
                                .padding(12.dp),
                        ) {
                            Text(
                                target.landmarkNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurface,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TrackifyTextButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(
                                    ClipData.newPlainText(
                                        context.getString(R.string.location_clip_label),
                                        coordStr,
                                    ),
                                )
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.location_copied),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                        ) { Text(stringResource(R.string.action_copy)) }
                        TrackifyTextButton(onClick = { LocationSharing.share(context, target) }) {
                            Text(stringResource(R.string.action_share))
                        }
                        TrackifyTextButton(onClick = { openEditor(target) }) {
                            Text(stringResource(R.string.action_edit))
                        }
                        TrackifyTextButton(
                            onClick = {
                                pendingDelete = target
                                selectedDetailId = null
                            },
                        ) { Text(stringResource(R.string.action_delete)) }
                    }
                }
            },
            confirmButton = {
                TrackifyButton(
                    onClick = {
                        openMapNavigation(context, target, targetTitle)
                        selectedDetailId = null
                    },
                ) { Text(stringResource(R.string.location_navigate_maps)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { selectedDetailId = null }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    if (showEditor) {
        val base = editingTarget ?: SavedLocation(
            customerName = "",
            landmarkNote = "",
            latitude = currentLat ?: -6.4025,
            longitude = currentLon ?: 106.7942,
        )
        LocationEditorDialog(
            initial = base,
            isNew = editingTarget == null,
            currentLat = currentLat,
            currentLon = currentLon,
            existingLocations = locations,
            onDismiss = {
                showEditor = false
                editingTarget = null
            },
            onSave = { saved ->
                onSaveLocation(saved, editingTarget != null)
                showEditor = false
                editingTarget = null
            },
            onDelete = {
                pendingDelete = base
                showEditor = false
                editingTarget = null
            },
        )
    }

    pendingDelete?.let { target ->
        TrackifyDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(stringResource(R.string.location_delete_title), fontWeight = FontWeight.SemiBold)
            },
            text = {
                Text(stringResource(R.string.location_delete_body, target.displayTitle()))
            },
            confirmButton = {
                TrackifyButton(
                    onClick = {
                        LocationPhotoStore.delete(target.photoPath)
                        onDeleteLocation(target)
                        pendingDelete = null
                    },
                    contentColor = scheme.error,
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showPermissionRationale) {
        TrackifyDialog(
            onDismissRequest = { showPermissionRationale = false },
            title = {
                Text(stringResource(R.string.location_permission_title), fontWeight = FontWeight.SemiBold)
            },
            text = {
                Text(stringResource(R.string.location_permission_body))
            },
            confirmButton = {
                TrackifyButton(
                    onClick = {
                        showPermissionRationale = false
                        DeviceLocationSource.openAppSettings(context)
                    },
                ) { Text(stringResource(R.string.location_open_settings)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { showPermissionRationale = false }) {
                    Text(stringResource(R.string.location_later))
                }
            },
        )
    }
}

@Composable
private fun LocationNearbyCard(
    entry: Pair<SavedLocation, Double?>,
    isFavorite: Boolean = false,
    deferDecode: Boolean = false,
    onNavigate: () -> Unit,
    onDetail: () -> Unit,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val perf = DevicePerformance.config(LocalContext.current)
    val loc = entry.first
    val coordText = String.format(Locale.US, "%.6f, %.6f", loc.latitude, loc.longitude)
    val nearPhoto = rememberDecodedPhoto(loc.photoPath, perf, defer = deferDecode)

    Surface(
        modifier = Modifier.width(310.dp),
        shape = RoundedCornerShape(20.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(scheme.surfaceVariant),
            ) {
                if (nearPhoto != null) {
                    Image(
                        bitmap = nearPhoto,
                        contentDescription = stringResource(R.string.location_detail_photo),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    entry.second?.let { meters ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(scheme.background)
                                .border(1.dp, scheme.outlineVariant, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = TrackifyEngine.formatDistance(meters),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = loc.displayTitle(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = coordText,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (loc.landmarkNote.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(scheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = loc.landmarkNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackifyButton(
                        onClick = onNavigate,
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp),
                    ) {
                        Icon(
                            TrackifyIcons.CompassArrow,
                            contentDescription = null,
                            tint = scheme.onSurface,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.location_route),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    TrackifyTextButton(
                        onClick = onDetail,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 30.dp),
                    ) {
                        Text(
                            stringResource(R.string.location_detail),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    TrackifyIconButton(onClick = onToggleFavorite, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = if (isFavorite) {
                                TrackifyIcons.StarFilled
                            } else {
                                TrackifyIcons.StarOutlined
                            },
                            contentDescription = stringResource(
                                if (isFavorite) {
                                    R.string.location_favorite_unpin
                                } else {
                                    R.string.location_favorite_pin
                                },
                            ),
                            tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    TrackifyIconButton(onClick = onShare, modifier = Modifier.size(30.dp)) {
                        Icon(
                            TrackifyIcons.ShareNode,
                            contentDescription = stringResource(R.string.action_share),
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationEditorDialog(
    initial: SavedLocation,
    isNew: Boolean,
    currentLat: Double?,
    currentLon: Double?,
    existingLocations: List<SavedLocation> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (SavedLocation) -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val perf = DevicePerformance.config(context)
    var name by remember(initial.id, isNew) { mutableStateOf(initial.customerName) }
    var landmark by remember(initial.id, isNew) { mutableStateOf(initial.landmarkNote) }
    var mapUrl by remember(initial.id, isNew) {
        mutableStateOf(
            if (isNew) {
                ""
            } else {
                "https://www.google.com/maps/search/?api=1&query=" +
                    String.format(Locale.US, "%.6f,%.6f", initial.latitude, initial.longitude)
            },
        )
    }
    var photoPath by remember(initial.id, isNew) { mutableStateOf(initial.photoPath) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingDuplicateWarning by remember {
        mutableStateOf<Pair<SavedLocation, Pair<SavedLocation, Int>>?>(null)
    }
    val scope = rememberCoroutineScope()
    val photoBitmap = rememberDecodedPhoto(photoPath, perf)

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            pendingCameraUri?.let { uri ->
                scope.launch {
                    val saved = LocationPhotoStore.persist(context, uri, perf)
                    if (saved != null) {
                        photoPath = saved
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.location_photo_save_failed),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val uri = LocationPhotoStore.createGalleryImageUri(context)
            pendingCameraUri = uri
            if (uri != null) {
                takePictureLauncher.launch(uri)
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.location_camera_prepare_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.location_camera_permission),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = LocationPhotoStore.persist(context, uri, perf)
                if (saved != null) {
                    photoPath = saved
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.location_image_read_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val commitSave: () -> Unit = {
        keyboardController?.hide()
        focusManager.clearFocus()
        val cleanName = name.trim()
        val cleanLandmark = landmark.trim()
        if (cleanName.isBlank() && cleanLandmark.isBlank()) {
            Toast.makeText(
                context,
                context.getString(R.string.location_fill_required),
                Toast.LENGTH_SHORT,
            ).show()
        } else {
            val pasted = mapUrl.trim()
            scope.launch {
                val resolved = if (MapLinkResolver.isShortLink(pasted)) {
                    withContext(Dispatchers.IO) { MapLinkResolver.resolve(pasted) }
                } else {
                    pasted
                }
                val coords = MapUrlParser.parse(resolved ?: pasted)
                if (coords == null) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.location_bad_url),
                        Toast.LENGTH_LONG,
                    ).show()
                    return@launch
                }
                val candidate = initial.copy(
                    customerName = cleanName.ifBlank {
                        context.getString(R.string.location_customer_fallback)
                    },
                    landmarkNote = cleanLandmark,
                    latitude = coords.latitude,
                    longitude = coords.longitude,
                    photoPath = photoPath,
                )
                val duplicateLoc = existingLocations.firstOrNull { loc ->
                    loc.id != initial.id &&
                        TrackifyEngine.isGeofenceArrived(
                            coords.latitude,
                            coords.longitude,
                            loc.latitude,
                            loc.longitude,
                            10.0,
                        )
                }
                if (duplicateLoc != null) {
                    val distMeters = TrackifyEngine.distanceMeters(
                        coords.latitude,
                        coords.longitude,
                        duplicateLoc.latitude,
                        duplicateLoc.longitude,
                    ).roundToInt()
                    pendingDuplicateWarning = candidate to (duplicateLoc to distMeters)
                } else {
                    onSave(candidate)
                }
            }
        }
    }

    TrackifyDialog(
        onDismissRequest = {
            keyboardController?.hide()
            focusManager.clearFocus()
            onDismiss()
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (isNew) R.string.location_new else R.string.location_edit,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!isNew) {
                    TrackifyIconButton(
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            onDelete()
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            TrackifyIcons.Trash,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = scheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.location_name_label)) },
                    placeholder = { Text(stringResource(R.string.location_name_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitSave() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it },
                    label = { Text(stringResource(R.string.location_landmark_label)) },
                    placeholder = { Text(stringResource(R.string.location_landmark_hint)) },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = trackifyFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitSave() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.location_photo),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                    if (photoBitmap != null) {
                        Image(
                            bitmap = photoBitmap,
                            contentDescription = stringResource(R.string.location_detail_photo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TrackifyTextButton(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        ) { Text(stringResource(R.string.location_take_photo)) }
                        TrackifyTextButton(onClick = { galleryLauncher.launch("image/*") }) {
                            Text(stringResource(R.string.location_from_gallery))
                        }
                        if (photoPath.isNotBlank()) {
                            TrackifyTextButton(
                                onClick = {
                                    LocationPhotoStore.delete(photoPath)
                                    photoPath = ""
                                },
                                contentColor = scheme.error,
                            ) { Text(stringResource(R.string.location_delete_photo)) }
                        }
                    }
                }
                OutlinedTextField(
                    value = mapUrl,
                    onValueChange = { mapUrl = it },
                    label = { Text(stringResource(R.string.location_maps_url)) },
                    placeholder = { Text(stringResource(R.string.location_maps_url_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitSave() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = trackifyFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (currentLat != null && currentLon != null) {
                    TrackifyTextButton(
                        onClick = {
                            mapUrl = "https://www.google.com/maps/search/?api=1&query=" +
                                String.format(Locale.US, "%.6f,%.6f", currentLat, currentLon)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            stringResource(R.string.location_use_current),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TrackifyButton(onClick = commitSave) {
                Text(stringResource(if (isNew) R.string.location_save_new else R.string.location_save_changes))
            }
        },
        dismissButton = {
            TrackifyTextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )

    pendingDuplicateWarning?.let { (candidate, duplicateInfo) ->
        val (existingLoc, distanceMeters) = duplicateInfo
        TrackifyDialog(
            onDismissRequest = { pendingDuplicateWarning = null },
            title = {
                Text(stringResource(R.string.location_duplicate_title), fontWeight = FontWeight.SemiBold)
            },
            text = {
                Text(
                    stringResource(
                        R.string.location_duplicate_body,
                        distanceMeters,
                        existingLoc.customerName,
                    ),
                )
            },
            confirmButton = {
                TrackifyButton(
                    onClick = {
                        pendingDuplicateWarning = null
                        onSave(candidate)
                    },
                ) { Text(stringResource(R.string.location_save_anyway)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { pendingDuplicateWarning = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

private fun openMapNavigation(context: Context, loc: SavedLocation, title: String = "") {
    val displayLabel = title.ifBlank { "Lokasi Kurir" }
    val geoUri = Uri.parse(
        "geo:${loc.latitude},${loc.longitude}?q=${loc.latitude},${loc.longitude}(${Uri.encode(displayLabel)})",
    )
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
    val chooserIntent = Intent.createChooser(mapIntent, "Pilih Aplikasi Navigasi")
    try {
        context.startActivity(chooserIntent)
    } catch (_: Exception) {
        val fallbackUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${loc.latitude},${loc.longitude}")
        context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUri))
    }
}
