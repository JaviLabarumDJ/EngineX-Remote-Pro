package com.enginex.remote.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enginex.remote.data.QueueItem
import com.enginex.remote.data.TrackItem

@Composable
fun QueueScreen(state: AppUiState, vm: MainViewModel) {
    val am = state.remote.autoMix
    val queue = state.remote.queue
    val history = state.remote.history
    val decks = state.remote.decks
    val activeDeck = decks.firstOrNull { it.playing } ?: decks.firstOrNull { it.loaded }

    var subIdx by remember { mutableIntStateOf(0) }
    var showRules by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }
    var loadPickerItem by remember { mutableStateOf<QueueItem?>(null) }

    if (!state.modInstalled) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            DenonPanel(ledColor = BoothColors.EngineGreen, ledActive = true) {
                Text("AUTOMIX DJ COLA", color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                Text("Activa enginex-remote-pro en la Prime 4 para encadenar pistas de USB y Streaming automáticamente.", color = BoothColors.TextMuted, fontSize = 12.sp)
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // HERO AUTOMIX LIVE CROSSFADE STUDIO CARD
        DenonPanel(
            ledColor = if (am.enabled) BoothColors.EngineGreen else BoothColors.BorderHi,
            ledActive = am.enabled,
            cornerRadius = 16.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedPulseLed(
                        color = if (am.enabled) BoothColors.EngineGreen else BoothColors.TextMuted,
                        pulsing = am.enabled
                    )
                    Column {
                        Text(
                            if (am.enabled) "AUTOMIX ACTIVO" else "AUTOMIX EN PAUSA",
                            color = if (am.enabled) BoothColors.EngineGreen else BoothColors.TextPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            letterSpacing = 0.8.sp
                        )
                        Text(am.statusText, color = BoothColors.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Switch(
                    checked = am.enabled,
                    onCheckedChange = { vm.updateAutoMix(enabled = it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF040608), checkedTrackColor = BoothColors.EngineGreen)
                )
            }

            Spacer(Modifier.height(8.dp))

            // Dual-Deck Transition Readout + Live Crossfade Curve Visualizer!
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (activeDeck != null) "DECK ${activeDeck.deck}" else "SONANDO",
                        color = BoothColors.DeckBlue,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        activeDeck?.title?.ifBlank { "Sin pista" } ?: "Sin pista",
                        color = BoothColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    if (am.countdownSec > 0) "MIX ${am.countdownSec}s" else "${am.bars} BARS",
                    color = if (am.countdownSec > 0) BoothColors.CueAmber else BoothColors.EngineGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("SIGUIENTE", color = BoothColors.EngineGreen, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                    Text(
                        queue.firstOrNull()?.title ?: "Cola vacía",
                        color = BoothColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            AutoMixCrossfadeVisualizer(
                enabled = am.enabled,
                mixing = state.remote.mixActive,
                countdownSec = am.countdownSec,
                bars = am.bars
            )

            Spacer(Modifier.height(9.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TactilePad(
                    label = "MEZCLAR AHORA",
                    icon = Icons.Rounded.FastForward,
                    active = queue.isNotEmpty(),
                    accent = BoothColors.EngineGreen,
                    onClick = vm::triggerMixNow,
                    enabled = queue.isNotEmpty(),
                    height = 40.dp,
                    modifier = Modifier.weight(1.5f)
                )
                TactilePad(
                    label = "${am.bars} BARS",
                    icon = Icons.Rounded.Tune,
                    active = showRules,
                    accent = BoothColors.CueAmber,
                    onClick = { showRules = !showRules },
                    height = 40.dp,
                    modifier = Modifier.weight(0.95f)
                )
                if (state.remote.mixActive) {
                    TactilePad("PARAR", true, BoothColors.AlertRed, vm::cancelMix, Modifier.weight(0.75f), height = 40.dp)
                }
            }

            AnimatedVisibility(visible = showRules) {
                Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4, 8, 16).forEach { b ->
                            TactilePad("$b BARS", am.bars == b, BoothColors.EngineGreen, { vm.updateAutoMix(bars = b) }, Modifier.weight(1f), height = 32.dp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TactilePad("SYNC BPM", am.syncBpm, BoothColors.DeckBlue, { vm.updateAutoMix(syncBpm = !am.syncBpm) }, Modifier.weight(1f), height = 32.dp)
                        TactilePad("GLIDE", am.glideReturn, BoothColors.CueAmber, { vm.updateAutoMix(glideReturn = !am.glideReturn) }, Modifier.weight(1f), height = 32.dp)
                        TactilePad("BUCLE", am.loopQueue, BoothColors.DeckSilver, { vm.updateAutoMix(loopQueue = !am.loopQueue) }, Modifier.weight(1f), height = 32.dp)
                    }
                }
            }
        }

        FluidSegmentedRail(
            items = listOf("COLA (${queue.size})", "SETLISTS (${state.savedPlaylists.size})", "HISTORIAL (${history.size})"),
            selectedIndex = subIdx,
            onSelect = { subIdx = it },
            accent = BoothColors.EngineGreen
        )

        AnimatedContent(
            targetState = subIdx,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
            label = "queueSub",
            modifier = Modifier.weight(1f)
        ) { idx ->
            when (idx) {
                0 -> Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TactilePad("+ Música", false, BoothColors.EngineGreen, { vm.selectTab(MainTab.MUSIC) }, Modifier.weight(1.2f), icon = Icons.Rounded.Add, height = 34.dp)
                        TactilePad("Mezclar", false, BoothColors.DeckBlue, vm::shuffleQueue, Modifier.weight(1f), icon = Icons.Rounded.Shuffle, height = 34.dp, enabled = queue.size > 1)
                        TactilePad("Guardar", false, BoothColors.CueAmber, { showSaveDialog = true }, Modifier.weight(1f), icon = Icons.Rounded.Save, height = 34.dp, enabled = queue.isNotEmpty())
                        TactilePad("", false, BoothColors.AlertRed, vm::clearQueue, Modifier.width(40.dp), icon = Icons.Rounded.DeleteSweep, height = 34.dp, enabled = queue.isNotEmpty())
                    }

                    if (queue.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            DenonPanel {
                                Text("Cola AutoMix vacía", color = BoothColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("Desliza a Música para añadir pistas o playlists enteras de USB y Deezer.", color = BoothColors.TextMuted, fontSize = 12.sp)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(queue, key = { _, it -> it.id }) { i, item ->
                                QueueRowCard(
                                    index = i,
                                    total = queue.size,
                                    item = item,
                                    onMoveUp = { if (i > 0) vm.moveInQueue(i, i - 1) },
                                    onMoveDown = { if (i < queue.lastIndex) vm.moveInQueue(i, i + 1) },
                                    onLoadDeck = { loadPickerItem = item },
                                    onRemove = { vm.removeFromQueue(item.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (state.savedPlaylists.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            DenonPanel {
                                Text("Sin setlists guardados", color = BoothColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("Guarda tu cola actual para cargarla en futuros bolos.", color = BoothColors.TextMuted, fontSize = 12.sp)
                            }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(state.savedPlaylists) { _, pl ->
                                DenonPanel(ledColor = BoothColors.CueAmber) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, color = BoothColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text("${pl.items.size} pistas", color = BoothColors.TextMuted, fontSize = 11.sp)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            TactilePad("Añadir", false, BoothColors.DeckBlue, { vm.loadSavedPlaylist(pl.id, false) }, Modifier.width(66.dp), height = 32.dp)
                                            TactilePad("Cargar", true, BoothColors.EngineGreen, { vm.loadSavedPlaylist(pl.id, true) }, Modifier.width(66.dp), height = 32.dp)
                                            TactilePad("", false, BoothColors.AlertRed, { vm.deleteSavedPlaylist(pl.id) }, Modifier.width(34.dp), icon = Icons.Rounded.Delete, height = 32.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (history.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            DenonPanel { Text("Historial vacío", color = BoothColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(history.reversed()) { i, item ->
                                DenonPanel(contentPadding = PaddingValues(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("${i + 1}", color = BoothColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, color = BoothColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.artist.ifBlank { item.source.uppercase() }, color = BoothColors.TextMuted, fontSize = 11.sp, maxLines = 1)
                                        }
                                        SourcePill(item.source)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = BoothColors.Surface,
            title = { Text("Guardar Setlist AutoMix", fontWeight = FontWeight.Black) },
            text = {
                BoothInputCapsule(
                    value = saveName,
                    onValueChange = { saveName = it },
                    placeholder = "Ej. Warmup Terraza"
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (saveName.isNotBlank()) {
                        vm.saveQueueAsPlaylist(saveName.trim())
                        saveName = ""
                        showSaveDialog = false
                    }
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancelar") } }
        )
    }

    loadPickerItem?.let { item ->
        AlertDialog(
            onDismissRequest = { loadPickerItem = null },
            containerColor = BoothColors.Surface,
            title = { Text("Cargar en Deck", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(item.title, color = BoothColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..4).forEach { d ->
                            TactilePad(
                                label = "D$d",
                                active = true,
                                accent = BoothColors.deckAccent(d),
                                onClick = {
                                    vm.loadTrackNow(
                                        d,
                                        TrackItem(item.id, item.source, item.title, item.artist, localPath = item.localPath, gatewayId = item.gatewayId)
                                    )
                                    loadPickerItem = null
                                },
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { loadPickerItem = null }) { Text("Cerrar") } }
        )
    }
}

@Composable
private fun QueueRowCard(
    index: Int,
    total: Int,
    item: QueueItem,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onLoadDeck: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val srcColor = BoothColors.sourceColor(item.source)
    val isNext = index == 0

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (isNext) BoothColors.SurfaceHi else BoothColors.SurfaceCard)
            .border(1.dp, if (isNext) BoothColors.EngineGreen.copy(alpha = 0.7f) else BoothColors.Border, RoundedCornerShape(11.dp))
            .clickable { onLoadDeck() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(modifier = Modifier.width(3.dp).height(34.dp).background(srcColor))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isNext) "NEXT" else "#${index + 1}", color = if (isNext) BoothColors.EngineGreen else BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black)
                SourcePill(item.source)
                if (item.bpm > 0) Text("${item.bpm.toInt()} BPM", color = BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (item.loadedDeck > 0) Text("D${item.loadedDeck}", color = BoothColors.DeckBlue, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Text(item.title.ifBlank { "Sin título" }, color = BoothColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (item.artist.isNotBlank()) {
                Text(item.artist, color = BoothColors.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Column {
            IconButton(onClick = onMoveUp, enabled = index > 0, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Subir", tint = if (index > 0) BoothColors.TextSec else BoothColors.Border, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onMoveDown, enabled = index < total - 1, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Bajar", tint = if (index < total - 1) BoothColors.TextSec else BoothColors.Border, modifier = Modifier.size(18.dp))
            }
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Quitar", tint = BoothColors.AlertRed, modifier = Modifier.size(17.dp))
        }
    }
}
