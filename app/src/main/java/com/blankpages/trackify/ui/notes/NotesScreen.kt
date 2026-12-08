package com.blankpages.trackify.ui.notes

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.blankpages.trackify.R
import com.blankpages.trackify.data.MAX_PHOTOS_PER_NOTE
import com.blankpages.trackify.data.performance.DevicePerformance
import com.blankpages.trackify.domain.CourierNote
import com.blankpages.trackify.domain.NoteBlock
import com.blankpages.trackify.domain.NoteBlocks
import com.blankpages.trackify.domain.NoteTemplate
import com.blankpages.trackify.domain.SavedLocation
import com.blankpages.trackify.domain.TrackifyEngine
import com.blankpages.trackify.performance.rememberAdaptiveListState
import com.blankpages.trackify.ui.locations.LocationPhotoStore
import com.blankpages.trackify.ui.locations.rememberDecodedPhoto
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
import java.time.LocalDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(
    notes: List<CourierNote>,
    locations: List<SavedLocation>,
    notePhotos: Map<Int, List<String>> = emptyMap(),
    onSaveNote: (CourierNote, Boolean, List<String>) -> Unit,
    onDeleteNote: (CourierNote) -> Unit,
    onResolveNotes: (List<CourierNote>) -> Unit = { list ->
        val today = LocalDate.now().toString()
        list.forEach { note ->
            onSaveNote(note.copy(isResolved = true, updatedAt = today), false, notePhotos[note.id].orEmpty())
        }
    },
    onDeleteNotes: (List<CourierNote>) -> Unit = { list -> list.forEach(onDeleteNote) },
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
    var filterMode by rememberSaveable { mutableIntStateOf(0) }
    var sortMode by rememberSaveable { mutableIntStateOf(0) }
    var editingNote by remember { mutableStateOf<CourierNote?>(null) }
    var isNewNote by remember { mutableStateOf(false) }
    var selectedTemplate by rememberSaveable { mutableStateOf<String?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Int>()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }

    val locationsById = remember(locations) { locations.associateBy { it.id } }
    val untitledNote = stringResource(R.string.notes_untitled)
    val filteredNotes = remember(notes, query, filterMode, sortMode, locations, untitledNote) {
        val matched = TrackifyEngine.filterNotes(notes, query, filterMode, locations)
        when (sortMode) {
            1 -> matched.sortedWith(compareByDescending<CourierNote> { it.updatedAt }.thenByDescending { it.id })

            2 -> matched.sortedWith(compareBy<CourierNote> { it.updatedAt }.thenBy { it.id })

            3 -> matched.sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER) { note: CourierNote -> note.title.ifBlank { untitledNote } }
                    .thenByDescending { it.id },
            )

            else -> matched
        }
    }
    val selectedNotes = remember(notes, selectedIds) { notes.filter { it.id in selectedIds } }

    val title = stringResource(R.string.notes_title)
    Box(modifier = Modifier.fillMaxSize().background(TrackifyGradients.background())) {
        LazyColumn(
            state = adaptive.listState,
            modifier = Modifier
                .fillMaxSize()
                .glassRoot(glassState)
                .then(if (editingNote != null || showBulkDeleteConfirm) Modifier.blur(10.dp) else Modifier),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop + 64.dp,
                bottom = LocalPinnedBottomPadding.current.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "notes_header") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                                    stringResource(R.string.notes_search_hint),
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(scheme.surfaceVariant)
                                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable {
                                    selectionMode = !selectionMode
                                    selectedIds = emptySet()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selectionMode) TrackifyIcons.Close else TrackifyIcons.Check,
                                contentDescription = stringResource(
                                    if (selectionMode) R.string.notes_cancel_select else R.string.notes_select,
                                ),
                                tint = scheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(scheme.surfaceVariant)
                                .border(1.dp, scheme.outlineVariant, CircleShape)
                                .clickable {
                                    isNewNote = true
                                    editingNote =
                                        CourierNote(title = "", content = "", updatedAt = LocalDate.now().toString())
                                }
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

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.notes_template_label),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val noteTemplates = listOf(
                                NoteTemplate(
                                    title = stringResource(R.string.notes_template_titipan_title),
                                    content = stringResource(R.string.notes_template_titipan_content),
                                ),
                                NoteTemplate(
                                    title = stringResource(R.string.notes_template_issue_title),
                                    content = stringResource(R.string.notes_template_issue_content),
                                ),
                            )
                            noteTemplates.forEach { template ->
                                val isSelected = selectedTemplate == template.title
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedTemplate = if (isSelected) null else template.title
                                        if (!isSelected) {
                                            isNewNote = true
                                            editingNote = CourierNote(
                                                title = template.title,
                                                content = template.content,
                                                updatedAt = LocalDate.now().toString(),
                                            )
                                        }
                                    },
                                    label = { Text(text = template.title, fontSize = 12.sp) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = scheme.primary,
                                        selectedLabelColor = scheme.onPrimary,
                                        containerColor = scheme.surface,
                                        labelColor = scheme.onSurfaceVariant,
                                    ),
                                )
                            }
                            FilterChip(
                                selected = selectedTemplate == null,
                                onClick = {
                                    selectedTemplate = null
                                    isNewNote = true
                                    editingNote =
                                        CourierNote(title = "", content = "", updatedAt = LocalDate.now().toString())
                                },
                                label = {
                                    Text(text = stringResource(R.string.notes_template_blank), fontSize = 12.sp)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = scheme.primary,
                                    selectedLabelColor = scheme.onPrimary,
                                    containerColor = scheme.surface,
                                    labelColor = scheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Daftar catatan",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = "${filteredNotes.size} catatan",
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val filters = listOf(
                                stringResource(R.string.notes_filter_all),
                                stringResource(R.string.notes_filter_active),
                                stringResource(R.string.notes_filter_done),
                            )
                            filters.forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = filterMode == idx,
                                    onClick = { filterMode = idx },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (filterMode ==
                                                idx
                                            ) {
                                                FontWeight.SemiBold
                                            } else {
                                                FontWeight.Normal
                                            },
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = scheme.primary,
                                        selectedLabelColor = scheme.onPrimary,
                                        containerColor = scheme.surface,
                                        labelColor = scheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.notes_sort_label),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                            )
                            val sorts = listOf(
                                stringResource(R.string.notes_sort_priority),
                                stringResource(R.string.notes_sort_newest),
                                stringResource(R.string.notes_sort_oldest),
                                stringResource(R.string.notes_sort_title),
                            )
                            sorts.forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = sortMode == idx,
                                    onClick = { sortMode = idx },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (sortMode ==
                                                idx
                                            ) {
                                                FontWeight.SemiBold
                                            } else {
                                                FontWeight.Normal
                                            },
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = scheme.primary,
                                        selectedLabelColor = scheme.onPrimary,
                                        containerColor = scheme.surface,
                                        labelColor = scheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }

                    if (selectionMode) {
                        TrackifyCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.notes_selected_count, selectedIds.size),
                                    fontSize = 13.sp,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                TrackifyButton(
                                    onClick = {
                                        onResolveNotes(selectedNotes)
                                        selectionMode = false
                                        selectedIds = emptySet()
                                    },
                                    enabled = selectedIds.isNotEmpty(),
                                    modifier = Modifier.height(36.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.notes_filter_done),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                TrackifyButton(
                                    onClick = { showBulkDeleteConfirm = true },
                                    enabled = selectedIds.isNotEmpty(),
                                    contentColor = scheme.error,
                                    modifier = Modifier.height(36.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_delete),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                item(key = "notes_empty") {
                    TrackifyCard(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.notes_empty),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Belum ada catatan. Mulai dari catatan baru.",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                item(key = "notes_list") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = scheme.surface,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            filteredNotes.forEachIndexed { index, note ->
                                androidx.compose.runtime.key(note.id) {
                                    val linkedLoc = note.linkedLocationId?.let { locationsById[it] }
                                    val focusBlur = if (selectionMode && !selectedIds.contains(note.id)) 6.dp else 0.dp
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .blur(focusBlur)
                                            .combinedClickable(
                                                onClick = {
                                                    if (selectionMode) {
                                                        selectedIds =
                                                            if (note.id in
                                                                selectedIds
                                                            ) {
                                                                selectedIds - note.id
                                                            } else {
                                                                selectedIds +
                                                                    note.id
                                                            }
                                                    } else {
                                                        isNewNote = false
                                                        editingNote = note
                                                    }
                                                },
                                                onLongClick = {
                                                    if (!selectionMode) {
                                                        selectionMode = true
                                                        selectedIds = setOf(note.id)
                                                    } else {
                                                        selectedIds =
                                                            if (note.id in
                                                                selectedIds
                                                            ) {
                                                                selectedIds - note.id
                                                            } else {
                                                                selectedIds +
                                                                    note.id
                                                            }
                                                    }
                                                },
                                            )
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                if (selectionMode) {
                                                    Checkbox(
                                                        checked = note.id in selectedIds,
                                                        onCheckedChange = { checked ->
                                                            selectedIds = if (checked) {
                                                                selectedIds + note.id
                                                            } else {
                                                                selectedIds - note.id
                                                            }
                                                        },
                                                        modifier = Modifier.size(28.dp),
                                                    )
                                                } else {
                                                    Checkbox(
                                                        checked = note.isResolved,
                                                        onCheckedChange = { checked ->
                                                            onSaveNote(
                                                                note.copy(
                                                                    isResolved = checked,
                                                                    updatedAt = LocalDate.now().toString(),
                                                                ),
                                                                false,
                                                                notePhotos[note.id].orEmpty(),
                                                            )
                                                        },
                                                        modifier = Modifier.size(28.dp),
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = note.title.ifBlank {
                                                        stringResource(R.string.notes_untitled)
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = scheme.onSurface,
                                                    textDecoration = if (note.isResolved) {
                                                        TextDecoration.LineThrough
                                                    } else {
                                                        null
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }

                                            if (!selectionMode) {
                                                TrackifyIconButton(
                                                    onClick = {
                                                        val sendIntent = Intent().apply {
                                                            action = Intent.ACTION_SEND
                                                            putExtra(
                                                                Intent.EXTRA_TEXT,
                                                                "*${note.title}*\n\n${note.content}",
                                                            )
                                                            type = "text/plain"
                                                        }
                                                        context.startActivity(Intent.createChooser(sendIntent, null))
                                                    },
                                                    modifier = Modifier.size(30.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = TrackifyIcons.ShareNode,
                                                        contentDescription = stringResource(R.string.action_share),
                                                        tint = scheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                                TrackifyIconButton(
                                                    onClick = {
                                                        onSaveNote(
                                                            note.copy(isPinned = !note.isPinned),
                                                            false,
                                                            notePhotos[note.id].orEmpty(),
                                                        )
                                                    },
                                                    modifier = Modifier.size(30.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = if (note.isPinned) {
                                                            TrackifyIcons.PinFilled
                                                        } else {
                                                            TrackifyIcons.PinOutlined
                                                        },
                                                        contentDescription = stringResource(R.string.notes_pin),
                                                        tint = if (note.isPinned) {
                                                            scheme.primary
                                                        } else {
                                                            scheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }

                                        val previewBlocks = remember(note.id, note.content) {
                                            NoteBlocks.parse(note.content).take(4)
                                        }
                                        if (previewBlocks.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                previewBlocks.forEach { block ->
                                                    if (block.type == NoteBlock.Type.TASK) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.clickable {
                                                                val blocks = NoteBlocks.parse(note.content).map { b ->
                                                                    if (b.type == NoteBlock.Type.TASK &&
                                                                        b.text == block.text
                                                                    ) {
                                                                        b.copy(checked = !b.checked)
                                                                    } else {
                                                                        b
                                                                    }
                                                                }
                                                                onSaveNote(
                                                                    note.copy(content = NoteBlocks.serialize(blocks)),
                                                                    false,
                                                                    notePhotos[note.id].orEmpty(),
                                                                )
                                                            },
                                                        ) {
                                                            Text(
                                                                text = if (block.checked) "\u2611 " else "\u2610 ",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (block.checked) {
                                                                    scheme.primary
                                                                } else {
                                                                    scheme.onSurfaceVariant
                                                                },
                                                            )
                                                            Text(
                                                                text = block.text,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = scheme.onSurfaceVariant,
                                                                textDecoration = if (block.checked ||
                                                                    note.isResolved
                                                                ) {
                                                                    TextDecoration.LineThrough
                                                                } else {
                                                                    null
                                                                },
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    } else {
                                                        val rendered = when (block.type) {
                                                            NoteBlock.Type.HEADING -> block.text
                                                            NoteBlock.Type.BULLET -> "\u2022 ${block.text}"
                                                            else -> block.text
                                                        }
                                                        Text(
                                                            text = rendered,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = if (block.type == NoteBlock.Type.HEADING) {
                                                                FontWeight.ExtraBold
                                                            } else {
                                                                FontWeight.Normal
                                                            },
                                                            color = scheme.onSurfaceVariant,
                                                            textDecoration = if (note.isResolved) {
                                                                TextDecoration.LineThrough
                                                            } else {
                                                                null
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        val taskBlocks = remember(note.id, note.content) {
                                            NoteBlocks.parse(note.content).filter { it.type == NoteBlock.Type.TASK }
                                        }
                                        if (taskBlocks.isNotEmpty()) {
                                            val completedTasks = taskBlocks.count { it.checked }
                                            val totalTasks = taskBlocks.size
                                            val progressFrac = completedTasks.toFloat() / totalTasks
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "Progres: $completedTasks/$totalTasks selesai",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = scheme.onSurfaceVariant,
                                                    )
                                                    Text(
                                                        text = "${(progressFrac * 100).toInt()}%",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = scheme.onSurface,
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                        .clip(CircleShape)
                                                        .background(scheme.surfaceVariant),
                                                ) {
                                                    if (progressFrac > 0f) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth(progressFrac)
                                                                .fillMaxHeight()
                                                                .clip(CircleShape)
                                                                .background(scheme.onSurface),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        val cardPhotos = notePhotos[note.id].orEmpty().take(
                                            adaptive.budget.previewQuota,
                                        )
                                        if (cardPhotos.isNotEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                cardPhotos.forEach { path ->
                                                    val bitmap =
                                                        rememberDecodedPhoto(path, perf, defer = adaptive.deferDecode)
                                                    if (bitmap != null) {
                                                        Image(
                                                            bitmap = bitmap,
                                                            contentDescription = stringResource(R.string.notes_photo),
                                                            modifier = Modifier
                                                                .size(52.dp)
                                                                .clip(RoundedCornerShape(8.dp)),
                                                            contentScale = ContentScale.Crop,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = linkedLoc?.customerName ?: note.updatedAt,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (linkedLoc != null) {
                                                TrackifyTextButton(
                                                    onClick = { openNoteLocationMap(context, linkedLoc) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    modifier = Modifier.defaultMinSize(
                                                        minWidth = 36.dp,
                                                        minHeight = 28.dp,
                                                    ),
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.location_route),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (index < filteredNotes.lastIndex) {
                                        HorizontalDivider(
                                            color = scheme.outlineVariant,
                                            thickness = 1.dp,
                                            modifier = Modifier.padding(start = 14.dp),
                                        )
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

    editingNote?.let { target ->
        NoteEditorDialog(
            initial = target,
            isNew = isNewNote,
            locations = locations,
            initialPhotos = notePhotos[target.id].orEmpty(),
            onDismiss = { editingNote = null },
            onSave = { saved, paths ->
                onSaveNote(saved, isNewNote, paths)
                editingNote = null
            },
            onDelete = {
                onDeleteNote(target)
                editingNote = null
            },
        )
    }

    if (showBulkDeleteConfirm) {
        TrackifyDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text(stringResource(R.string.notes_delete_selected_title)) },
            text = { Text(stringResource(R.string.notes_delete_selected_body, selectedIds.size)) },
            confirmButton = {
                TrackifyButton(
                    onClick = {
                        onDeleteNotes(selectedNotes)
                        showBulkDeleteConfirm = false
                        selectionMode = false
                        selectedIds = emptySet()
                    },
                    contentColor = scheme.error,
                ) { Text(stringResource(R.string.action_delete_permanent)) }
            },
            dismissButton = {
                TrackifyTextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun NoteEditorDialog(
    initial: CourierNote,
    isNew: Boolean,
    locations: List<SavedLocation>,
    initialPhotos: List<String>,
    onDismiss: () -> Unit,
    onSave: (CourierNote, List<String>) -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val perf = DevicePerformance.config(context)
    val scope = rememberCoroutineScope()
    var photoPaths by remember(initial.id) { mutableStateOf(initialPhotos.take(MAX_PHOTOS_PER_NOTE)) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken && pendingCameraUri != null) {
            scope.launch {
                val saved = LocationPhotoStore.persist(
                    context,
                    pendingCameraUri!!,
                    perf,
                    directory = "note_photos",
                    prefix = "note_",
                )
                if (saved != null) {
                    photoPaths = (photoPaths + saved).take(MAX_PHOTOS_PER_NOTE)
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
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val uri = LocationPhotoStore.createGalleryImageUri(context)
            pendingCameraUri = uri
            if (uri != null) {
                cameraLauncher.launch(uri)
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.location_camera_prepare_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        } else {
            Toast.makeText(context, context.getString(R.string.location_camera_permission), Toast.LENGTH_SHORT).show()
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = LocationPhotoStore.persist(
                    context,
                    uri,
                    perf,
                    directory = "note_photos",
                    prefix = "note_",
                )
                if (saved != null) {
                    photoPaths = (photoPaths + saved).take(MAX_PHOTOS_PER_NOTE)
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

    fun openCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            val uri = LocationPhotoStore.createGalleryImageUri(context)
            pendingCameraUri = uri
            if (uri != null) cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var title by remember(initial.id) { mutableStateOf(initial.title) }
    val blocks = remember(initial.id) {
        NoteBlocks.parse(initial.content)
            .ifEmpty { listOf(NoteBlock(NoteBlock.Type.PARAGRAPH, "", 0)) }
            .toMutableStateList()
    }
    var isPinned by remember(initial.id) { mutableStateOf(initial.isPinned) }
    var linkedId by remember(initial.id) { mutableStateOf(initial.linkedLocationId) }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    TrackifyDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(if (isNew) R.string.notes_editor_new else R.string.notes_editor_edit),
                    fontWeight = FontWeight.SemiBold,
                )
                if (!isNew) {
                    TrackifyIconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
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
                    value = title,
                    onValueChange = { title = it },
                    placeholder = {
                        Text(
                            "Judul catatan",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurfaceVariant,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Next),
                    colors = trackifyFieldColors(),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                val fullText = title.trim() + " " + blocks.joinToString(" ") { it.text }
                val charCount = fullText.length
                val wordCount = if (fullText.isBlank()) 0 else fullText.split("\\s+".toRegex()).size
                Text(
                    text = "$charCount karakter \u2022 $wordCount kata",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.notes_blocks_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val blockKinds = listOf(
                        stringResource(R.string.notes_block_text) to NoteBlock.Type.PARAGRAPH,
                        stringResource(R.string.notes_block_heading) to NoteBlock.Type.HEADING,
                        stringResource(R.string.notes_block_bullet) to NoteBlock.Type.BULLET,
                        stringResource(R.string.notes_block_task) to NoteBlock.Type.TASK,
                    )
                    blockKinds.forEach { (label, type) ->
                        FilterChip(
                            selected = false,
                            onClick = { blocks.add(NoteBlock(type, "", blocks.size)) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            shape = RoundedCornerShape(9.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = scheme.surface,
                                labelColor = scheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.notes_snippets_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val snippets = listOf(
                        stringResource(R.string.notes_snippet_security),
                        stringResource(R.string.notes_snippet_inactive),
                        stringResource(R.string.notes_snippet_reschedule),
                        stringResource(R.string.notes_snippet_address),
                    )
                    snippets.forEach { snippet ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = scheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                if (blocks.size == 1 &&
                                    blocks[0].type == NoteBlock.Type.PARAGRAPH &&
                                    blocks[0].text.isBlank()
                                ) {
                                    blocks[0] = blocks[0].copy(text = snippet)
                                } else {
                                    blocks.add(NoteBlock(NoteBlock.Type.PARAGRAPH, snippet, blocks.size))
                                }
                            },
                        ) {
                            Text(
                                text = "+ $snippet",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                blocks.forEachIndexed { index, block ->
                    androidx.compose.runtime.key(index, block.type, block.checked) {
                        var dragOffset by remember { mutableStateOf(0f) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(blocks.size, index) {
                                    detectDragGesturesAfterLongPress(
                                        onDragEnd = { dragOffset = 0f },
                                        onDragCancel = { dragOffset = 0f },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset += dragAmount.y
                                            val threshold = 48f
                                            if (dragOffset < -threshold && index > 0) {
                                                val moved = blocks.removeAt(index)
                                                blocks.add(index - 1, moved)
                                                dragOffset = 0f
                                            } else if (dragOffset > threshold && index < blocks.lastIndex) {
                                                val moved = blocks.removeAt(index)
                                                blocks.add(index + 1, moved)
                                                dragOffset = 0f
                                            }
                                        },
                                    )
                                },
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = "⋮⋮",
                                fontSize = 14.sp,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 14.dp),
                            )
                            when (block.type) {
                                NoteBlock.Type.HEADING -> Text(
                                    text = "#",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = scheme.primary,
                                    modifier = Modifier.padding(top = 16.dp),
                                )

                                NoteBlock.Type.BULLET -> Text(
                                    text = "\u2022",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = scheme.primary,
                                    modifier = Modifier.padding(top = 12.dp),
                                )

                                NoteBlock.Type.TASK -> Checkbox(
                                    checked = block.checked,
                                    onCheckedChange = { checked -> blocks[index] = block.copy(checked = checked) },
                                    modifier = Modifier.size(24.dp),
                                )

                                NoteBlock.Type.PARAGRAPH -> Spacer(Modifier.width(4.dp))
                            }
                            val hint = when (block.type) {
                                NoteBlock.Type.HEADING -> stringResource(R.string.notes_block_hint_heading)
                                NoteBlock.Type.BULLET -> stringResource(R.string.notes_block_hint_bullet)
                                NoteBlock.Type.TASK -> stringResource(R.string.notes_block_hint_task)
                                NoteBlock.Type.PARAGRAPH -> stringResource(R.string.notes_block_hint_paragraph)
                            }
                            OutlinedTextField(
                                value = block.text,
                                onValueChange = { value -> blocks[index] = block.copy(text = value) },
                                placeholder = { Text(hint) },
                                minLines = 1,
                                maxLines = 4,
                                textStyle = if (block.type == NoteBlock.Type.HEADING) {
                                    MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                } else {
                                    MaterialTheme.typography.bodyMedium
                                },
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                    },
                                ),
                                colors = trackifyFieldColors(),
                                modifier = Modifier.weight(1f),
                            )
                            TrackifyIconButton(
                                onClick = { if (blocks.size > 1) blocks.removeAt(index) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = TrackifyIcons.Trash,
                                    contentDescription = stringResource(R.string.notes_delete_block),
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackifyTextButton(onClick = { blocks.add(NoteBlock(NoteBlock.Type.PARAGRAPH, "", blocks.size)) }) {
                        Text(stringResource(R.string.notes_add_block))
                    }
                    TrackifyTextButton(onClick = {
                        blocks.add(NoteBlock(NoteBlock.Type.TASK, "", blocks.size, false))
                    }) {
                        Text("+ Checklist")
                    }
                }
                Text(
                    text = "Tahan lalu geser blok untuk mengubah urutan.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.notes_photos_label, photoPaths.size, MAX_PHOTOS_PER_NOTE),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                if (photoPaths.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        photoPaths.forEachIndexed { index, path ->
                            val bitmap = rememberDecodedPhoto(path, perf)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = stringResource(R.string.notes_photo),
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                                TrackifyTextButton(
                                    onClick = {
                                        LocationPhotoStore.delete(path)
                                        photoPaths = photoPaths.filterIndexed { i, _ -> i != index }
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.action_delete),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrackifyButton(
                        onClick = ::openCamera,
                        enabled = photoPaths.size < MAX_PHOTOS_PER_NOTE,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(stringResource(R.string.location_take_photo), style = MaterialTheme.typography.labelSmall)
                    }
                    TrackifyButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        enabled = photoPaths.size < MAX_PHOTOS_PER_NOTE,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            stringResource(R.string.location_from_gallery),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.notes_pin_top), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }
                if (locations.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.notes_link_location),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = linkedId == null,
                            onClick = { linkedId = null },
                            label = {
                                Text(
                                    stringResource(R.string.notes_no_location),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            shape = RoundedCornerShape(9.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primary,
                                selectedLabelColor = scheme.onPrimary,
                                selectedLeadingIconColor = scheme.onPrimary,
                                selectedTrailingIconColor = scheme.onPrimary,
                                containerColor = scheme.surface,
                                labelColor = scheme.onSurfaceVariant,
                            ),
                        )
                        locations.forEach { loc ->
                            FilterChip(
                                selected = linkedId == loc.id,
                                onClick = { linkedId = loc.id },
                                label = {
                                    Text(
                                        text = loc.customerName,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                shape = RoundedCornerShape(9.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = scheme.primary,
                                    selectedLabelColor = scheme.onPrimary,
                                    selectedLeadingIconColor = scheme.onPrimary,
                                    selectedTrailingIconColor = scheme.onPrimary,
                                    containerColor = scheme.surface,
                                    labelColor = scheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TrackifyButton(
                onClick = {
                    val savedContent = NoteBlocks.serialize(blocks)
                    val contentChanged = title.trim() != initial.title.trim() ||
                        savedContent != initial.content.trim() ||
                        isPinned != initial.isPinned ||
                        linkedId != initial.linkedLocationId
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            content = savedContent,
                            isPinned = isPinned,
                            linkedLocationId = linkedId,
                            updatedAt = if (isNew || contentChanged) LocalDate.now().toString() else initial.updatedAt,
                        ),
                        photoPaths,
                    )
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TrackifyTextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private fun openNoteLocationMap(context: Context, loc: SavedLocation) {
    val uri = Uri.parse("google.navigation:q=${loc.latitude},${loc.longitude}")
    val navIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.google.android.apps.maps")
    }
    if (navIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(navIntent)
    } else {
        val fallbackUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${loc.latitude},${loc.longitude}")
        context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUri))
    }
}
