package com.enginex.remote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enginex.remote.data.TrackItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicScreen(state: AppUiState, vm: MainViewModel) {
    var selectedTrackForSheet by remember { mutableStateOf<TrackItem?>(null) }

    if (!state.modInstalled) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            DenonPanel(ledColor = BoothColors.CueAmber, ledActive = true) {
                Text("EXPLORADOR USB & STREAMING", color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                Text("Activa enginex-remote-pro en la Prime 4 para explorar tus USB y Streaming.", color = BoothColors.TextMuted, fontSize = 12.sp)
            }
        }
        return
    }

    val allSources = remember(state.streamingSources) {
        buildList {
            add("usb" to "USB / SSD")
            state.streamingSources.forEach { add(it.id to it.name) }
            add("offline" to "Offline")
        }.distinctBy { it.first }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Source Hardware Keys
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(allSources, key = { it.first }) { (id, label) ->
                val sel = state.selectedSource == id
                val col = BoothColors.sourceColor(id)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) col.copy(alpha = 0.2f) else BoothColors.SurfaceCard)
                        .border(1.dp, if (sel) col else BoothColors.Border, RoundedCornerShape(10.dp))
                        .clickable { vm.loadSource(id) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        when (id) {
                            "usb" -> Icons.Rounded.Usb
                            "offline" -> Icons.Rounded.CloudDone
                            else -> Icons.Rounded.MusicNote
                        },
                        contentDescription = null,
                        tint = if (sel) col else BoothColors.TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(label.uppercase(), color = if (sel) col else BoothColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
                }
            }
            item {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BoothColors.SurfaceHi)
                        .border(1.dp, BoothColors.Border, RoundedCornerShape(10.dp))
                        .clickable { vm.refreshMusicCatalog() }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar", tint = BoothColors.TextSec, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Sleek Custom Search Capsule
        BoothInputCapsule(
            value = state.searchQuery,
            onValueChange = vm::updateSearch,
            placeholder = if (state.selectedSource == "usb") "Buscar en tus playlists USB..." else "Buscar en ${state.selectedSource.uppercase()}...",
            leadingIcon = Icons.Rounded.Search,
            leadingTint = BoothColors.EngineGreen,
            trailingClear = true,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        // Rich Playlist Cover-Tile Carousel
        if (state.playlists.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.playlists, key = { it.id }) { pl ->
                    val sel = state.selectedPlaylistId == pl.id
                    val accent = BoothColors.sourceColor(state.selectedSource)
                    Row(
                        modifier = Modifier
                            .widthIn(min = 136.dp, max = 205.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (sel) Brush.horizontalGradient(listOf(accent.copy(alpha = 0.22f), BoothColors.SurfaceCard))
                                else Brush.horizontalGradient(listOf(BoothColors.SurfaceCard, BoothColors.Surface))
                            )
                            .border(1.dp, if (sel) accent else BoothColors.Border, RoundedCornerShape(11.dp))
                            .clickable { vm.selectPlaylist(pl.id) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = if (sel) 0.3f else 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Album, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, color = if (sel) BoothColors.TextPrimary else BoothColors.TextSec, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (pl.trackCount > 0) "${pl.trackCount} pistas" else "Biblioteca", color = BoothColors.TextMuted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        if (state.loadingMusic) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(2.5.dp),
                color = BoothColors.EngineGreen,
                trackColor = BoothColors.Surface
            )
        } else if (state.tracks.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${state.tracks.size} PISTAS", color = BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BoothColors.EngineGreen.copy(alpha = 0.16f))
                        .border(1.dp, BoothColors.EngineGreen.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .clickable { vm.enqueueAllCurrentTracks() }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = BoothColors.EngineGreen, modifier = Modifier.size(15.dp))
                    Text("ENCOLAR TODO", color = BoothColors.EngineGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        if (!state.loadingMusic && state.tracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Sin pistas en esta vista", color = BoothColors.TextMuted, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.tracks, key = { it.id }) { track ->
                    val srcColor = BoothColors.sourceColor(track.source)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BoothColors.SurfaceCard)
                            .border(1.dp, BoothColors.Border, RoundedCornerShape(10.dp))
                            .clickable { selectedTrackForSheet = track }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(modifier = Modifier.width(3.dp).height(34.dp).background(srcColor))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(track.title, color = BoothColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    track.artist.ifBlank { track.drive.ifBlank { track.source.uppercase() } },
                                    color = BoothColors.TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (track.bpm > 0) Text("${track.bpm.toInt()} BPM", color = BoothColors.EngineGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                if (track.durationSec > 0) Text(formatTimeSec(track.durationSec), color = BoothColors.TextMuted, fontSize = 10.sp)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BoothColors.SurfaceHi)
                                .border(1.dp, BoothColors.EngineGreen.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .clickable { vm.addTrackToQueue(track, playNext = false) }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text("+ COLA", color = BoothColors.EngineGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }

    selectedTrackForSheet?.let { track ->
        ModalBottomSheet(
            onDismissRequest = { selectedTrackForSheet = null },
            containerColor = BoothColors.Surface,
            contentColor = BoothColors.TextPrimary
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourcePill(track.source)
                    if (track.bpm > 0) Text("${track.bpm.toInt()} BPM", color = BoothColors.EngineGreen, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Column {
                    Text(track.title, fontSize = 17.sp, fontWeight = FontWeight.Black, color = BoothColors.TextPrimary)
                    if (track.artist.isNotBlank()) Text(track.artist, fontSize = 13.sp, color = BoothColors.TextMuted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TactilePad("SIGUIENTE", true, BoothColors.EngineGreen, {
                        vm.addTrackToQueue(track, playNext = true)
                        selectedTrackForSheet = null
                    }, Modifier.weight(1f), icon = Icons.Rounded.QueuePlayNext, height = 44.dp)
                    TactilePad("A LA COLA", false, BoothColors.DeckBlue, {
                        vm.addTrackToQueue(track, playNext = false)
                        selectedTrackForSheet = null
                    }, Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.PlaylistAdd, height = 44.dp)
                }
                Text("CARGAR EN DECK", color = BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..4).forEach { d ->
                        TactilePad("DECK $d", false, BoothColors.deckAccent(d), {
                            vm.loadTrackNow(d, track, autoPlay = false)
                            selectedTrackForSheet = null
                        }, Modifier.weight(1f), height = 44.dp)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}
