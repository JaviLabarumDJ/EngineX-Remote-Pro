package com.enginex.remote.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enginex.remote.data.DeckState
import kotlin.math.roundToInt

private enum class DeckStudioMode(val label: String) {
    STAGE("STAGE"),
    AB("A / B"),
    ALL4("4 DECKS"),
    MIXER("MIXER")
}

@Composable
fun DecksScreen(state: AppUiState, vm: MainViewModel) {
    var modeIdx by remember { mutableIntStateOf(0) }
    var stageDeckNum by remember { mutableIntStateOf(1) }
    val mode = DeckStudioMode.entries[modeIdx]
    val decks = state.remote.decks.ifEmpty { (1..4).map { DeckState(deck = it) } }

    if (!state.modInstalled) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            DenonPanel(ledColor = BoothColors.CueAmber, ledActive = true) {
                Text("MOD REMOTE PRO NO ACTIVO", color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(6.dp))
                Text("Activa enginex-remote-pro en tu Prime 4 para controlar los 4 decks, Stems, Mixer, AutoMix y Bloqueo.", color = BoothColors.TextMuted, fontSize = 12.sp)
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FluidSegmentedRail(
                items = DeckStudioMode.entries.map { it.label },
                selectedIndex = modeIdx,
                onSelect = { modeIdx = it },
                accent = BoothColors.EngineGreen
            )

            if (!state.remote.bridgeOnline) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(BoothColors.CueAmber.copy(alpha = 0.14f))
                        .border(1.dp, BoothColors.CueAmber.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AnimatedPulseLed(BoothColors.CueAmber, size = 6.dp)
                    Text("Conectando con el puente QML de Prime 4...", color = BoothColors.CueAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "deckStudioMode",
            modifier = Modifier.weight(1f)
        ) { cur ->
            when (cur) {
                DeckStudioMode.STAGE -> StageFocusedDeckView(
                    decks = decks,
                    selectedDeckNum = stageDeckNum,
                    onSelectDeck = { stageDeckNum = it },
                    vm = vm
                )

                DeckStudioMode.AB -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { CompactFocusDeckCard(decks.getOrElse(0) { DeckState(1) }, vm) }
                    item { CompactFocusDeckCard(decks.getOrElse(1) { DeckState(2) }, vm) }
                }

                DeckStudioMode.ALL4 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(4) { idx ->
                        val d = decks.getOrElse(idx) { DeckState(idx + 1) }
                        FourDeckMonitorRow(
                            deck = d,
                            vm = vm,
                            onOpenStage = {
                                stageDeckNum = d.deck
                                modeIdx = 0
                            }
                        )
                    }
                }

                DeckStudioMode.MIXER -> ProRotaryMixerView(
                    decks = decks,
                    crossfader = state.remote.crossfader,
                    vm = vm
                )
            }
        }
    }
}

/**
 * FLAGSHIP STAGE VIEW: Focused single-deck performance view with 4-deck live switcher bar,
 * giant 152dp rotating Denon Platter, dual-tone waveform, large circular CUE/PLAY rings,
 * illuminated Stems pads, and 4 real Rotary EQ/Filter Knobs!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StageFocusedDeckView(
    decks: List<DeckState>,
    selectedDeckNum: Int,
    onSelectDeck: (Int) -> Unit,
    vm: MainViewModel
) {
    val haptic = LocalHapticFeedback.current
    val deck = decks.getOrElse(selectedDeckNum - 1) { DeckState(selectedDeckNum) }
    val accent = BoothColors.deckAccent(deck.deck)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live 4-Deck Switcher Strip (with live mini progress + playing LEDs)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (0..3).forEach { idx ->
                val d = decks.getOrElse(idx) { DeckState(idx + 1) }
                val col = BoothColors.deckAccent(d.deck)
                val sel = d.deck == selectedDeckNum
                val prog = if (d.lenMs > 0) (d.posMs.toFloat() / d.lenMs.toFloat()).coerceIn(0f, 1f) else 0f

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) col.copy(alpha = 0.16f) else BoothColors.SurfaceCard)
                        .border(if (sel) 1.5.dp else 1.dp, if (sel) col else BoothColors.Border, RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectDeck(d.deck)
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "D${d.deck}",
                            color = if (sel) col else BoothColors.TextSec,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                        if (d.playing) {
                            AnimatedPulseLed(BoothColors.EngineGreen, size = 5.dp)
                        } else if (d.loaded) {
                            Box(modifier = Modifier.size(5.dp).clip(RoundedCornerShape(3.dp)).background(col.copy(alpha = 0.5f)))
                        }
                    }
                    Text(
                        if (d.bpm > 0) "%.1f".format(d.bpm) else "—",
                        color = if (sel) BoothColors.TextPrimary else BoothColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(BoothColors.Bg)) {
                        Box(modifier = Modifier.fillMaxWidth(prog).fillMaxHeight().background(col))
                    }
                }
            }
        }

        // 2. Centerpiece Denon Stage Panel (Platter + Track Info + Waveform + Transport)
        AnimatedContent(
            targetState = deck.deck,
            transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(120)) },
            label = "stageDeckSwap"
        ) { targetDeckNum ->
            val curDeck = decks.getOrElse(targetDeckNum - 1) { DeckState(targetDeckNum) }
            val curAccent = BoothColors.deckAccent(curDeck.deck)

            DenonPanel(
                ledColor = curAccent,
                ledActive = curDeck.playing,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                // Track Title & Artist Centered + Beat Phase LEDs
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        when {
                            curDeck.loading -> "Cargando pista..."
                            curDeck.title.isNotBlank() -> curDeck.title
                            else -> "Deck ${curDeck.deck} libre"
                        },
                        color = BoothColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        curDeck.artist.ifBlank { "Desliza a Música para cargar pista" },
                        color = BoothColors.TextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    BeatPhaseStrip(beatNumber = curDeck.beatNumber, playing = curDeck.playing, accent = curAccent)
                }

                Spacer(Modifier.height(12.dp))

                // Hero Platter Flanked by Tactile CUE / PLAY Hardware Rings!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DenonTransportRing(
                            label = "CUE",
                            active = false,
                            ringColor = BoothColors.CueAmber,
                            onClick = { vm.deckCmd(curDeck.deck, "cue") },
                            size = 58.dp
                        )
                        TactilePad(
                            "SYNC",
                            !curDeck.syncMode.equals("Off", ignoreCase = true) && curDeck.syncMode.isNotBlank(),
                            BoothColors.EngineGreen,
                            { vm.deckCmd(curDeck.deck, "sync") },
                            Modifier.width(62.dp),
                            height = 30.dp
                        )
                    }

                    HeroDenonPlatter(
                        deck = curDeck,
                        accent = curAccent,
                        size = 152.dp,
                        onTap = { vm.deckCmd(curDeck.deck, "togglePlay") }
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DenonTransportRing(
                            icon = if (curDeck.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            active = curDeck.playing,
                            ringColor = BoothColors.EngineGreen,
                            onClick = { vm.deckCmd(curDeck.deck, "togglePlay") },
                            size = 58.dp
                        )
                        TactilePad(
                            "LOOP",
                            curDeck.loopActive,
                            BoothColors.CueAmber,
                            { vm.deckCmd(curDeck.deck, "loopToggle") },
                            Modifier.width(62.dp),
                            height = 30.dp
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Dual-Tone Waveform Scrubber + Live VU Meter
                LiveWaveformScrubber(
                    deck = curDeck,
                    accent = curAccent,
                    onSeek = { frac -> vm.deckSliderCmd(curDeck.deck, "seek", frac) }
                )
                Spacer(Modifier.height(4.dp))
                VuMeterBar(level = curDeck.mixer.postLevel)

                Spacer(Modifier.height(10.dp))

                // Quick BeatJump + KeyLock + Slip + Loop Halve/Double Bar
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TactilePad("-16", false, curAccent, { vm.deckCmd(curDeck.deck, "beatJump", value = -16) }, Modifier.weight(1f), height = 32.dp)
                    TactilePad("-4", false, curAccent, { vm.deckCmd(curDeck.deck, "beatJump", value = -4) }, Modifier.weight(1f), height = 32.dp)
                    TactilePad("½×", false, BoothColors.CueAmber, { vm.deckCmd(curDeck.deck, "loopHalve") }, Modifier.weight(0.85f), height = 32.dp)
                    TactilePad("2×", false, BoothColors.CueAmber, { vm.deckCmd(curDeck.deck, "loopDouble") }, Modifier.weight(0.85f), height = 32.dp)
                    TactilePad("+4", false, curAccent, { vm.deckCmd(curDeck.deck, "beatJump", value = 4) }, Modifier.weight(1f), height = 32.dp)
                    TactilePad("+16", false, curAccent, { vm.deckCmd(curDeck.deck, "beatJump", value = 16) }, Modifier.weight(1f), height = 32.dp)
                }

                Spacer(Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactilePad("KEY LOCK", curDeck.keyLock, BoothColors.DeckBlue, { vm.deckCmd(curDeck.deck, "keyLock", value = !curDeck.keyLock) }, Modifier.weight(1f), height = 32.dp)
                    TactilePad("SLIP", curDeck.slip, BoothColors.AlertRed, { vm.deckCmd(curDeck.deck, "slip", value = !curDeck.slip) }, Modifier.weight(1f), height = 32.dp)
                    TactilePad("PITCH 0%", false, BoothColors.DeckSilver, { vm.deckCmd(curDeck.deck, "pitchReset") }, Modifier.weight(1f), height = 32.dp)
                }
            }
        }

        // 3. Real Rotary EQ / Filter Console + Illuminated Stems Pads
        DenonPanel(ledColor = accent, ledActive = false, cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("STEMS & ROTARY EQ · CANAL ${deck.deck}", color = BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.9.sp)
                Text("Doble toque = 0dB", color = BoothColors.TextMuted, fontSize = 9.sp)
            }

            Spacer(Modifier.height(10.dp))

            // 4 REAL ROTARY DJ KNOBS (Drag vertically up/down!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DenonRotaryKnob(
                    label = "HIGH",
                    value = deck.mixer.eqHigh,
                    accent = BoothColors.EngineGreen,
                    onChange = { vm.mixerSliderCmd(deck.deck, "eqHigh", it) }
                )
                DenonRotaryKnob(
                    label = "MID",
                    value = deck.mixer.eqMid,
                    accent = BoothColors.CueAmber,
                    onChange = { vm.mixerSliderCmd(deck.deck, "eqMid", it) }
                )
                DenonRotaryKnob(
                    label = "LOW",
                    value = deck.mixer.eqLow,
                    accent = BoothColors.AlertRed,
                    onChange = { vm.mixerSliderCmd(deck.deck, "eqLow", it) }
                )
                DenonRotaryKnob(
                    label = "FILTER",
                    value = deck.mixer.sweepFx,
                    accent = BoothColors.DeckBlue,
                    onChange = { vm.mixerSliderCmd(deck.deck, "sweepFx", it) }
                )
            }

            Spacer(Modifier.height(12.dp))

            // 4 Illuminated Stems Pads (Tap = Mute/Unmute · Long Press = SOLO)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val stems = listOf(
                    Triple("VOCAL", "vocal", Pair(deck.stems.vocal, BoothColors.DeckBlue)),
                    Triple("DRUMS", "drums", Pair(deck.stems.drums, BoothColors.CueAmber)),
                    Triple("BASS", "bass", Pair(deck.stems.bass, BoothColors.StemPurple)),
                    Triple("MELODY", "melody", Pair(deck.stems.melody, BoothColors.EngineGreen))
                )
                stems.forEach { (lbl, key, pair) ->
                    val (on, col) = pair
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (on) col.copy(alpha = 0.17f) else Color(0xFF080A0E))
                            .border(1.dp, if (on) col else BoothColors.Border, RoundedCornerShape(9.dp))
                            .combinedClickable(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.deckCmd(deck.deck, "stemToggle", param = key, value = !on)
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    vm.deckCmd(deck.deck, "stemSolo", param = key)
                                    vm.showToast("SOLO $lbl · Deck ${deck.deck}")
                                }
                            )
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.5f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (on) col else BoothColors.Border)
                        )
                        Text(lbl, color = if (on) col else BoothColors.TextMuted.copy(alpha = 0.5f), fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(BoothColors.SurfaceHi)
                        .border(1.dp, BoothColors.Border, RoundedCornerShape(9.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.deckCmd(deck.deck, "stemSolo", param = "all")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Stems", tint = BoothColors.TextSec, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun CompactFocusDeckCard(deck: DeckState, vm: MainViewModel) {
    val accent = BoothColors.deckAccent(deck.deck)
    DenonPanel(ledColor = accent, ledActive = deck.playing, cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroDenonPlatter(deck = deck, accent = accent, size = 76.dp, onTap = { vm.deckCmd(deck.deck, "togglePlay") })
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(deck.title.ifBlank { "Deck ${deck.deck} libre" }, color = BoothColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(deck.artist.ifBlank { "—" }, color = BoothColors.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                BeatPhaseStrip(deck.beatNumber, deck.playing, accent)
                VuMeterBar(deck.mixer.postLevel)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                DenonTransportRing(
                    icon = if (deck.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    active = deck.playing,
                    ringColor = BoothColors.EngineGreen,
                    onClick = { vm.deckCmd(deck.deck, "togglePlay") },
                    size = 44.dp
                )
                DenonTransportRing(label = "CUE", active = false, ringColor = BoothColors.CueAmber, onClick = { vm.deckCmd(deck.deck, "cue") }, size = 36.dp)
            }
        }
        Spacer(Modifier.height(8.dp))
        LiveWaveformScrubber(deck = deck, accent = accent, onSeek = { vm.deckSliderCmd(deck.deck, "seek", it) })
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            TactilePad("SYNC", !deck.syncMode.equals("Off", true) && deck.syncMode.isNotBlank(), BoothColors.EngineGreen, { vm.deckCmd(deck.deck, "sync") }, Modifier.weight(1f), height = 32.dp)
            TactilePad("LOOP", deck.loopActive, BoothColors.CueAmber, { vm.deckCmd(deck.deck, "loopToggle") }, Modifier.weight(1f), height = 32.dp)
            TactilePad("KEY", deck.keyLock, BoothColors.DeckBlue, { vm.deckCmd(deck.deck, "keyLock", value = !deck.keyLock) }, Modifier.weight(0.9f), height = 32.dp)
            TactilePad("-4", false, accent, { vm.deckCmd(deck.deck, "beatJump", value = -4) }, Modifier.weight(0.75f), height = 32.dp)
            TactilePad("+4", false, accent, { vm.deckCmd(deck.deck, "beatJump", value = 4) }, Modifier.weight(0.75f), height = 32.dp)
        }
    }
}

@Composable
private fun FourDeckMonitorRow(deck: DeckState, vm: MainViewModel, onOpenStage: () -> Unit) {
    val accent = BoothColors.deckAccent(deck.deck)
    val frac = if (deck.lenMs > 0) (deck.posMs.toFloat() / deck.lenMs.toFloat()).coerceIn(0f, 1f) else 0f

    DenonPanel(
        ledColor = accent,
        ledActive = deck.playing,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier.clickable { onOpenStage() }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroDenonPlatter(deck = deck, accent = accent, size = 50.dp, onTap = { vm.deckCmd(deck.deck, "togglePlay") })
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(deck.title.ifBlank { "Deck ${deck.deck} vacío" }, color = BoothColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (deck.bpm > 0) "%.1f BPM".format(deck.bpm) else "---", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    if (deck.lenMs > 0) Text("-${formatTimeMs((deck.lenMs - deck.posMs).coerceAtLeast(0L))}", color = BoothColors.TextMuted, fontSize = 11.sp)
                }
                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(3.dp), color = accent, trackColor = BoothColors.Bg)
            }
            DenonTransportRing(label = "CUE", active = false, ringColor = BoothColors.CueAmber, onClick = { vm.deckCmd(deck.deck, "cue") }, size = 36.dp)
            DenonTransportRing(
                icon = if (deck.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                active = deck.playing,
                ringColor = BoothColors.EngineGreen,
                onClick = { vm.deckCmd(deck.deck, "togglePlay") },
                size = 40.dp
            )
        }
    }
}

/**
 * PRO 4-CHANNEL ROTARY + VERTICAL FADER MIXER CONSOLE!
 */
@Composable
private fun ProRotaryMixerView(
    decks: List<DeckState>,
    crossfader: Float,
    vm: MainViewModel
) {
    var xfLocal by remember(crossfader) { mutableFloatStateOf(crossfader) }
    var activeCh by remember { mutableIntStateOf(1) }
    val selDeck = decks.getOrElse(activeCh - 1) { DeckState(activeCh) }
    val selAccent = BoothColors.deckAccent(selDeck.deck)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Rotary EQ + Filter Bank for Selected Channel
        item {
            DenonPanel(ledColor = selAccent, ledActive = true) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("ROTARY EQ & FILTER · CH ${selDeck.deck}", color = selAccent, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                    TactilePad("RESET 0dB", false, BoothColors.EngineGreen, { vm.mixerResetEq(selDeck.deck) }, Modifier.width(82.dp), height = 28.dp)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    DenonRotaryKnob("HIGH", selDeck.mixer.eqHigh, BoothColors.EngineGreen, { vm.mixerSliderCmd(selDeck.deck, "eqHigh", it) })
                    DenonRotaryKnob("MID", selDeck.mixer.eqMid, BoothColors.CueAmber, { vm.mixerSliderCmd(selDeck.deck, "eqMid", it) })
                    DenonRotaryKnob("LOW", selDeck.mixer.eqLow, BoothColors.AlertRed, { vm.mixerSliderCmd(selDeck.deck, "eqLow", it) })
                    DenonRotaryKnob("FILTER", selDeck.mixer.sweepFx, BoothColors.DeckBlue, { vm.mixerSliderCmd(selDeck.deck, "sweepFx", it) })
                }
            }
        }

        // 2. 4-Channel Side-by-Side Vertical Aluminum Faders + Stereo VU Strips
        item {
            DenonPanel(ledColor = BoothColors.EngineGreen, ledActive = true) {
                Text("CANALES 1–4 (TOCA CH PARA EQ)", color = BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.9.sp)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    (0..3).forEach { idx ->
                        val d = decks.getOrElse(idx) { DeckState(idx + 1) }
                        val col = BoothColors.deckAccent(d.deck)
                        val isSel = activeCh == d.deck
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isSel) col else BoothColors.SurfaceHi)
                                    .border(1.dp, col, RoundedCornerShape(7.dp))
                                    .clickable { activeCh = d.deck }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("CH ${d.deck}", color = if (isSel) Color(0xFF040608) else col, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                            VerticalHardwareFader(value = d.mixer.volume, accent = col, vuLevel = d.mixer.postLevel, onChange = { vm.mixerSliderCmd(d.deck, "volume", it) })
                            Text("${(d.mixer.volume * 100).roundToInt()}%", color = BoothColors.TextSec, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Crossfader Master
        item {
            DenonPanel(ledColor = BoothColors.DeckBlue, ledActive = true) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CROSSFADER MASTER", color = BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.9.sp)
                    Text(
                        when {
                            xfLocal < 0.2f -> "LADO A"
                            xfLocal > 0.8f -> "LADO B"
                            else -> "CENTRO (${(xfLocal * 100).roundToInt()}%)"
                        },
                        color = BoothColors.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("A", color = BoothColors.DeckBlue, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    Slider(
                        value = xfLocal,
                        onValueChange = { xfLocal = it; vm.mixerSliderCmd(0, "crossfader", it) },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = BoothColors.DeckBlue, inactiveTrackColor = BoothColors.EngineGreen.copy(alpha = 0.5f))
                    )
                    Text("B", color = BoothColors.EngineGreen, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactilePad("A", xfLocal < 0.1f, BoothColors.DeckBlue, { xfLocal = 0f; vm.mixerSliderCmd(0, "crossfader", 0f) }, Modifier.weight(1f), height = 32.dp)
                    TactilePad("CENTRO", xfLocal in 0.42f..0.58f, BoothColors.DeckSilver, { xfLocal = 0.5f; vm.mixerSliderCmd(0, "crossfader", 0.5f) }, Modifier.weight(1f), height = 32.dp)
                    TactilePad("B", xfLocal > 0.9f, BoothColors.EngineGreen, { xfLocal = 1f; vm.mixerSliderCmd(0, "crossfader", 1f) }, Modifier.weight(1f), height = 32.dp)
                }
            }
        }
    }
}
