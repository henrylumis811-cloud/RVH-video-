package com.rvh.video.ui.collections
import com.rvh.video.ui.components.rememberRvhThumbnailModel
import com.rvh.video.ui.components.RvhDialog
import com.rvh.video.ui.theme.RvhGold
import com.rvh.video.ui.theme.PlayerControlBlack
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.ui.components.mediaDisplayTitle
import com.rvh.video.ui.theme.AccentTeal
import com.rvh.video.ui.theme.RvhType
import com.rvh.video.ui.theme.Surface1
import com.rvh.video.ui.theme.TextSecondary

@Composable
fun CollectionsScreen(
    viewModel: CollectionsViewModel,
    onOpenMedia: (LocalVideoEntity, List<LocalVideoEntity>) -> Unit,
    onPlayCollection: (List<LocalVideoEntity>) -> Unit,
) {
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<com.rvh.video.data.model.VideoCollectionEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<com.rvh.video.data.model.VideoCollectionEntity?>(null) }

    val selected = collections.firstOrNull { it.id == selectedId }
    val selectedItemsFlow = remember(selectedId) { selectedId?.let(viewModel::items) }
    val items = selectedItemsFlow?.collectAsStateWithLifecycle(initialValue = emptyList())?.value ?: emptyList()
    if (selected == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Collections", style = RvhType.ScreenTitle, color = Color.White)
                        Text("Build your own media shelves.", style = RvhType.Meta, color = TextSecondary)
                    }
                    IconButton(onClick = { showCreate = true }) { Icon(Icons.Filled.Add, "Create collection", tint = AccentTeal) }
                }
            }
            if (collections.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.FolderCopy, null, tint = AccentTeal, modifier = Modifier.width(48.dp).height(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No collections yet", style = RvhType.CardTitle, color = Color.White)
                    Text("Create one, then fill it from your favorites.", style = RvhType.Meta, color = TextSecondary)
                }
            }
            items(collections, key = { it.id }, contentType = { "collection" }) { collection ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Surface1).clickable { selectedId = collection.id }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.FolderCopy, null, tint = AccentTeal)
                    Spacer(Modifier.width(14.dp))
                    Text(collection.name, style = RvhType.CardTitle, color = Color.White, modifier = Modifier.weight(1f))
                    IconButton(onClick = { renameTarget = collection }) { Icon(Icons.Filled.MoreVert, "Collection actions", tint = TextSecondary) }
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedId = null }) { Icon(Icons.Filled.ArrowBack, "Back", tint = Color.White) }
                Text(selected.name, style = RvhType.ScreenTitle, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = { viewModel.addFavorites(selected.id) }) { Icon(Icons.Filled.Favorite, "Add favorites", tint = AccentTeal) }
                IconButton(onClick = { deleteTarget = selected }) { Icon(Icons.Filled.DeleteOutline, "Delete collection", tint = TextSecondary) }
            }
            Text("${items.size} items  •  Tap ♥ to add all current favorites", style = RvhType.Meta, color = TextSecondary, modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(10.dp))

            // Legendary Step 44: a unified command surface for the selected collection.
            val commandTarget = items.firstOrNull { it.resumePositionMs > 0L && it.durationMs > 0L && it.resumePositionMs < it.durationMs }
                ?: items.firstOrNull { it.isWatchLater }
                ?: items.firstOrNull { it.isFavorite }
                ?: items.firstOrNull()
            val completion = if (items.isEmpty()) 0 else ((items.count { it.durationMs > 0L && it.resumePositionMs >= it.durationMs } * 100) / items.size)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp)).background(Surface1).padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("COLLECTION COMMAND CENTER", style = RvhType.Meta, color = Color.White, modifier = Modifier.weight(1f))
                    Text(if (items.isEmpty()) "STANDBY" else "READY", style = RvhType.Meta, color = AccentTeal)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CommandCell("MEDIA", items.size.toString())
                    CommandCell("FAV", items.count { it.isFavorite }.toString())
                    CommandCell("LATER", items.count { it.isWatchLater }.toString())
                    CommandCell("DONE", "$completion%")
                }
                if (items.isNotEmpty()) {
                    TextButton(
                        onClick = { onPlayCollection(items) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("PLAY COLLECTION • ${items.size} ITEMS")
                    }
                }
                if (commandTarget != null) {
                    Text("NEXT RUN", style = RvhType.Meta, color = TextSecondary)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(commandTarget.mediaDisplayTitle(), style = RvhType.CardTitle, color = Color.White, maxLines = 1)
                            Text(
                                when {
                                    commandTarget.resumePositionMs > 0L -> "RESUME SESSION"
                                    commandTarget.isWatchLater -> "WATCH LATER"
                                    commandTarget.isFavorite -> "FAVORITE RUN"
                                    else -> "FRESH MEDIA"
                                },
                                style = RvhType.Meta, color = TextSecondary
                            )
                        }
                        TextButton(onClick = { onOpenMedia(commandTarget, items) }) { Text(if (commandTarget.resumePositionMs > 0L) "RESUME" else "LAUNCH") }
                    }
                } else {
                    Text("EMPTY SHELF • ADD MEDIA TO OPEN COMMANDS", style = RvhType.Meta, color = TextSecondary)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { viewModel.addFavorites(selected.id) }, modifier = Modifier.weight(1f)) { Text("ADD FAVORITES") }
                    if (commandTarget != null) {
                        TextButton(onClick = { onOpenMedia(commandTarget, items) }, modifier = Modifier.weight(1f)) { Text("PLAY NEXT") }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Empty collection", style = RvhType.CardTitle, color = TextSecondary) }
            } else {
                val itemPositions = remember(items) { items.mapIndexed { index, item -> item.uri to index }.toMap() }
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(items, key = { it.uri }, contentType = { "collection-video" }) { video ->
                        val itemIndex = itemPositions[video.uri] ?: 0
                        CollectionVideoRow(
                            video = video,
                            onOpen = { onOpenMedia(video, items) },
                            onMoveUp = { viewModel.move(selected.id, video.uri, -1) },
                            onMoveDown = { viewModel.move(selected.id, video.uri, 1) },
                            canMoveUp = itemIndex > 0,
                            canMoveDown = itemIndex < items.lastIndex,
                            onRemove = { viewModel.remove(selected.id, video.uri) }
                        )
                    }
                }
            }
        }
    }

    if (showCreate) NameDialog("New collection", "Create", onDismiss = { showCreate = false }) { viewModel.create(it); showCreate = false }
    renameTarget?.let { target -> NameDialog("Rename collection", "Save", initial = target.name, onDismiss = { renameTarget = null }) { viewModel.rename(target.id, it); renameTarget = null } }
    deleteTarget?.let { target ->
        RvhDialog(onDismissRequest = { deleteTarget = null }, title = { Text("Delete ${target.name}?") }, text = { Text("The videos stay in your library. Only this collection is removed.") },
            confirmButton = { TextButton(onClick = { viewModel.delete(target.id); deleteTarget = null; selectedId = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } })
    }
}

@Composable
private fun RowScope.CommandCell(label: String, value: String) {
    Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 7.dp)) {
        Text(label, style = RvhType.Meta, color = TextSecondary)
        Text(value, style = RvhType.CardTitle, color = Color.White)
    }
}

@Composable
private fun NameDialog(title: String, action: String, initial: String = "", onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember(initial) { mutableStateOf(initial) }
    RvhDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { OutlinedTextField(value, { value = it }, singleLine = true, label = { Text("Name") }) },
        confirmButton = { Button(enabled = value.isNotBlank(), onClick = { onConfirm(value.trim()) }) { Text(action) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun CollectionVideoRow(
    video: LocalVideoEntity,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val isShort = video.effectiveCategory == com.rvh.video.data.model.VideoCategory.SHORT
    val thumbnailModel = rememberRvhThumbnailModel(video.uri, video.dateModifiedEpochSeconds, if (isShort) 240 else 320, if (isShort) 360 else 200)
    val request = remember(video.uri, video.dateModifiedEpochSeconds, thumbnailModel) { ImageRequest.Builder(context).data(thumbnailModel).crossfade(false).build() }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surface1).clickable(onClick = onOpen).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(request, video.mediaDisplayTitle(), contentScale = if (isShort) ContentScale.Fit else ContentScale.Crop, modifier = (if (isShort) Modifier.width(58.dp).height(86.dp) else Modifier.width(104.dp).aspectRatio(16f / 9f)).clip(RoundedCornerShape(10.dp)))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(video.mediaDisplayTitle(), style = RvhType.CardTitle, color = Color.White, maxLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(enabled = canMoveUp, onClick = onMoveUp) { Icon(Icons.Filled.KeyboardArrowUp, "Move up", tint = if (canMoveUp) Color.White else TextSecondary) }
                IconButton(enabled = canMoveDown, onClick = onMoveDown) { Icon(Icons.Filled.KeyboardArrowDown, "Move down", tint = if (canMoveDown) Color.White else TextSecondary) }
            }
        }
        IconButton(onClick = onRemove) { Icon(Icons.Filled.DeleteOutline, "Remove", tint = TextSecondary) }
    }
}

@Composable
fun CollectionPickerDialog(
    video: LocalVideoEntity,
    viewModel: CollectionsViewModel,
    onDismiss: () -> Unit,
) {
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    if (showCreate) {
        NameDialog(
            title = "New collection",
            action = "Create",
            onDismiss = { showCreate = false },
            onConfirm = { name ->
                viewModel.createWithVideo(name, video.uri) {
                    showCreate = false
                    onDismiss()
                }
            },
        )
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(PlayerControlBlack, RoundedCornerShape(24.dp))
                .border(1.dp, RvhGold.copy(alpha = 0.20f), RoundedCornerShape(24.dp))
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("SAVE TO COLLECTION", style = RvhType.Meta, color = RvhGold, letterSpacing = 1.8.sp)
                        Text(
                            video.mediaDisplayTitle(),
                            style = RvhType.Body,
                            color = Color.White,
                            maxLines = 2,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, "Close", tint = TextSecondary)
                    }
                }

                if (collections.isEmpty()) {
                    Text("No collections yet. Create one to save this video.", style = RvhType.Body, color = TextSecondary)
                } else {
                    collections.forEach { collection ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.045f), RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.addVideo(collection.id, video.uri)
                                    onDismiss()
                                }
                                .padding(horizontal = 13.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.FolderCopy, null, tint = RvhGold, modifier = Modifier.size(20.dp))
                            Text(collection.name, style = RvhType.Body, color = Color.White, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showCreate = true }, modifier = Modifier.weight(1f)) {
                        Text("+ NEW COLLECTION", color = RvhGold)
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("CANCEL", color = TextSecondary)
                    }
                }
            }
        }
    }
}
