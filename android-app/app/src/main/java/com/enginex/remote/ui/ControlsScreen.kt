package com.enginex.remote.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enginex.remote.data.DeckState
import kotlin.math.roundToInt

@Composable
fun ControlsScreen(state: AppUiState, vm: MainViewModel) {
    var secIdx by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        FluidSegmentedRail(
            items = listOf("BLOQUEO", "SONIDO", "STEMS", "DVS / RED"),
            selectedIndex = secIdx,
            onSelect = { secIdx = it },
            accent = if (secIdx == 0 && state.remote.screenLock.locked) BoothColors.AlertRed else BoothColors.EngineGreen,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        AnimatedContent(
            targetState = secIdx,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
            label = "ctrlSec",
            modifier = Modifier.weight(1f)
        ) { idx ->
            when (idx) {
                0 -> ScreenLockStudioPanel(state, vm)
                1 -> SoundRotaryPanel(state, vm)
                2 -> StemsAndDeckPanel(state, vm)
                else -> DvsAndNetworkPanel(state, vm)
            }
        }
    }
}

@Composable
private fun ScreenLockStudioPanel(state: AppUiState, vm: MainViewModel) {
    val sl = state.remote.screenLock
    var msgDraft by remember(sl.message) { mutableStateOf(sl.message) }
    var pinDraft by remember(sl.pin) { mutableStateOf(sl.pin) }
    val activeDeck = state.remote.decks.firstOrNull { it.playing } ?: state.remote.decks.firstOrNull { it.loaded }

    val presets = listOf(
        "No tocar · DJ fuera de cabina",
        "Vuelvo en 5 min · AutoMix activo",
        "Cabina bloqueada · Solo control autorizado"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live Prime 4 Lock Screen Mini-Preview + Interactive Slide-to-Lock Rail!
        item {
            val accent = if (sl.locked) BoothColors.AlertRed else BoothColors.EngineGreen
            DenonPanel(ledColor = accent, ledActive = true, cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                // Miniature Prime 4 10" Screen Preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sl.dimMode) Color(0xFF040507) else Color(0xFF090B0E))
                        .border(1.dp, if (sl.locked) BoothColors.AlertRed.copy(alpha = 0.7f) else BoothColors.BorderHi, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroDenonPlatter(
                        deck = activeDeck ?: DeckState(1),
                        accent = if (sl.locked) BoothColors.AlertRed else BoothColors.EngineGreen,
                        size = 64.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AnimatedPulseLed(accent, pulsing = sl.locked, size = 6.dp)
                            Text(
                                if (sl.locked) "PRIME 4 BLOQUEADA" else "CABINA DESBLOQUEADA",
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.9.sp
                            )
                        }
                        Text(
                            msgDraft.ifBlank { "Cabina bloqueada · EngineX Remote" },
                            color = BoothColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Adapta automáticamente a Day Mode / Night Mode · PIN: ${sl.pin}",
                            color = BoothColors.TextMuted,
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Interactive Slide-to-Lock / Slide-to-Unlock Hardware Bar!
                SwipeToLockBar(
                    locked = sl.locked,
                    enabled = state.modInstalled,
                    onToggle = { vm.setScreenLock(locked = it) }
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF080A0E))
                        .border(1.dp, BoothColors.Border, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Modo discreto (OLED oscuro)", color = BoothColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Reduce brillo en cabinas oscuras", color = BoothColors.TextMuted, fontSize = 10.sp)
                    }
                    Switch(checked = sl.dimMode, onCheckedChange = { vm.setScreenLock(dimMode = it) })
                }
            }
        }

        // 2. Custom Lock Message
        item {
            DenonPanel(ledColor = BoothColors.DeckBlue) {
                Text("MENSAJE EN PANTALLA PRIME 4", color = BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                BoothInputCapsule(
                    value = msgDraft,
                    onValueChange = { msgDraft = it.take(100) },
                    placeholder = "Mensaje de bloqueo en la mesa...",
                    leadingIcon = Icons.Rounded.Edit,
                    leadingTint = BoothColors.DeckBlue,
                    trailingClear = true
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { p ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BoothColors.SurfaceHi)
                                .border(1.dp, BoothColors.Border, RoundedCornerShape(8.dp))
                                .clickable { msgDraft = p; vm.setScreenLock(message = p) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(p, color = BoothColors.TextSec, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TactilePad("GUARDAR MENSAJE", true, BoothColors.DeckBlue, { vm.setScreenLock(message = msgDraft) }, Modifier.fillMaxWidth(), height = 38.dp)
            }
        }

        // 3. Emergency Local PIN
        item {
            DenonPanel(ledColor = BoothColors.CueAmber) {
                Text("PIN DE DESBLOQUEO EN PANTALLA (4 DÍGITOS)", color = BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text("Úsalo en el botón DESBLOQUEAR PIN de la Prime 4 incluso sin Wi-Fi.", color = BoothColors.TextMuted, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoothInputCapsule(
                        value = pinDraft,
                        onValueChange = { v -> pinDraft = v.filter { it.isDigit() }.take(4) },
                        placeholder = "2468",
                        leadingIcon = Icons.Rounded.Pin,
                        leadingTint = BoothColors.CueAmber,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    TactilePad("GUARDAR", pinDraft.length == 4, BoothColors.CueAmber, { vm.setScreenLock(pin = pinDraft) }, Modifier.width(98.dp), height = 46.dp, enabled = pinDraft.length == 4)
                }
            }
        }
    }
}

@Composable
private fun SoundRotaryPanel(state: AppUiState, vm: MainViewModel) {
    val s = state.settings
    val fxList = listOf(
        "off" to "Stock", "filter" to "Filter", "dub_echo" to "Dub Echo",
        "noise" to "Noise", "pitch" to "Pitch", "crush" to "Crush",
        "space" to "Space", "jet" to "Jet", "sweep" to "Sweep", "gate_comp" to "Gate/Comp"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Output EQ Rotary Console (Real DJ Knobs!)
        item {
            DenonPanel(ledColor = BoothColors.EngineGreen, ledActive = s.outputEq) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("OUTPUT EQ ROTARY & AUDIO", color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 0.8.sp)
                    Switch(checked = s.outputEq, onCheckedChange = { vm.setSetting("outputEq", if (it) "1" else "0") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactilePad("BOOTH EQ", s.outputEqBooth, BoothColors.EngineGreen, { vm.setSetting("outputEqBooth", if (s.outputEqBooth) "0" else "1") }, Modifier.weight(1f), height = 34.dp)
                    TactilePad("LIMITER", s.masterLimiter, BoothColors.CueAmber, { vm.setSetting("masterLimiter", if (s.masterLimiter) "0" else "1") }, Modifier.weight(1f), height = 34.dp)
                    TactilePad("AUTO GAIN", s.autoGain, BoothColors.DeckBlue, { vm.setSetting("autoGain", if (s.autoGain) "0" else "1") }, Modifier.weight(1f), height = 34.dp)
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    DenonRotaryKnob(
                        label = "LOW",
                        value = (s.outputEqLow + 12) / 24f,
                        accent = BoothColors.AlertRed,
                        valueText = "${if (s.outputEqLow > 0) "+" else ""}${s.outputEqLow}dB",
                        onDoubleTapReset = { vm.setSetting("outputEqLow", "0") },
                        onChange = { vm.setSetting("outputEqLow", "${(it * 24f - 12f).roundToInt()}") }
                    )
                    DenonRotaryKnob(
                        label = "MID",
                        value = (s.outputEqMid + 12) / 24f,
                        accent = BoothColors.CueAmber,
                        valueText = "${if (s.outputEqMid > 0) "+" else ""}${s.outputEqMid}dB",
                        onDoubleTapReset = { vm.setSetting("outputEqMid", "0") },
                        onChange = { vm.setSetting("outputEqMid", "${(it * 24f - 12f).roundToInt()}") }
                    )
                    DenonRotaryKnob(
                        label = "HIGH",
                        value = (s.outputEqHigh + 12) / 24f,
                        accent = BoothColors.EngineGreen,
                        valueText = "${if (s.outputEqHigh > 0) "+" else ""}${s.outputEqHigh}dB",
                        onDoubleTapReset = { vm.setSetting("outputEqHigh", "0") },
                        onChange = { vm.setSetting("outputEqHigh", "${(it * 24f - 12f).roundToInt()}") }
                    )
                    DenonRotaryKnob(
                        label = "CASCOS",
                        value = s.headphoneGain / 12f,
                        accent = BoothColors.DeckBlue,
                        bipolar = false,
                        valueText = "+${s.headphoneGain}dB",
                        onDoubleTapReset = { vm.setSetting("headphoneGain", "0") },
                        onChange = { vm.setSetting("headphoneGain", "${(it * 12f).roundToInt()}") }
                    )
                }
            }
        }

        // 12 Color FX Hardware Pad Matrix
        item {
            DenonPanel(ledColor = BoothColors.CueAmber) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("COLOR FX & FADER ECHO", color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 0.8.sp)
                    TactilePad("FADER ECHO", s.upfaderEcho, BoothColors.StemPurple, { vm.setSetting("upfaderEcho", if (s.upfaderEcho) "0" else "1") }, Modifier.width(102.dp), height = 30.dp)
                }
                Spacer(Modifier.height(8.dp))
                fxList.chunked(3).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { (id, lbl) ->
                            TactilePad(lbl, s.pioneerFx == id, BoothColors.CueAmber, { vm.setSetting("pioneerFx", id) }, Modifier.weight(1f), height = 34.dp)
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StemsAndDeckPanel(state: AppUiState, vm: MainViewModel) {
    val s = state.settings
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            DenonPanel(ledColor = BoothColors.StemPurple) {
                Text("STEMS PRO", color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactilePad("EQ STEMS", s.stemsEqMode, BoothColors.StemPurple, { vm.setSetting("stemsEqMode", if (s.stemsEqMode) "0" else "1") }, Modifier.weight(1f), height = 38.dp)
                    TactilePad("ONLY THIS PART", s.stemsEqPast == "only", BoothColors.EngineGreen, { vm.setSetting("stemsEqPast", if (s.stemsEqPast == "only") "louder" else "only") }, Modifier.weight(1f), height = 38.dp)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("standard" to "Estándar", "high" to "HTDemucs High").forEach { (id, lbl) ->
                        TactilePad(lbl, s.stemsQuality == id, BoothColors.DeckBlue, { vm.setSetting("stemsQuality", id) }, Modifier.weight(1f), height = 34.dp)
                    }
                }
            }
        }
        item {
            DenonPanel(ledColor = BoothColors.DeckBlue) {
                Text("MOTOR, WAVEFORM Y BEATGRIDX", color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("standard" to "Estándar", "club" to "Club Mode", "stream" to "Stream").forEach { (id, lbl) ->
                        TactilePad(lbl, s.performanceMode == id, BoothColors.EngineGreen, { vm.setSetting("performanceMode", id) }, Modifier.weight(1f), height = 34.dp)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("blue" to "Wave Blue", "rgb" to "Wave RGB", "3band" to "3-Band").forEach { (id, lbl) ->
                        TactilePad(lbl, s.waveform == id, BoothColors.DeckBlue, { vm.setSetting("waveform", id) }, Modifier.weight(1f), height = 34.dp)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("beatgridx" to "BeatGridX", "stock" to "Engine Stock").forEach { (id, lbl) ->
                        TactilePad(lbl, s.analyzer == id, BoothColors.CueAmber, { vm.setSetting("analyzer", id) }, Modifier.weight(1f), height = 34.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DvsAndNetworkPanel(state: AppUiState, vm: MainViewModel) {
    val s = state.settings
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            DenonPanel(ledColor = BoothColors.EngineGreen) {
                Text("PRO DJ LINK & BROADCAST", color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactilePad(if (s.prolinkShare) "PRO DJ LINK ON" else "PRO DJ LINK", s.prolinkShare, BoothColors.DeckBlue, { vm.setSetting("prolinkShare", if (s.prolinkShare) "0" else "1") }, Modifier.weight(1f), height = 42.dp)
                    TactilePad(if (s.broadcastEnabled) "BROADCAST ON" else "BROADCAST", s.broadcastEnabled, BoothColors.AlertRed, { vm.setBroadcast(!s.broadcastEnabled) }, Modifier.weight(1f), height = 42.dp)
                }
            }
        }
        item {
            DenonPanel(ledColor = BoothColors.CueAmber) {
                Text("DVS MULTIDECK (1–4)", color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(6.dp))
                listOf(
                    Triple("CH 1", "dvsDeck1", s.dvsDeck1),
                    Triple("CH 2", "dvsDeck2", s.dvsDeck2),
                    Triple("CH 3", "dvsDeck3", s.dvsDeck3),
                    Triple("CH 4", "dvsDeck4", s.dvsDeck4)
                ).forEach { (lbl, key, cur) ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(lbl, color = BoothColors.TextSec, fontSize = 11.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(42.dp))
                        listOf("off" to "Off", "auto" to "Auto", "serato" to "Serato").forEach { (m, t) ->
                            TactilePad(t, cur == m, BoothColors.CueAmber, { vm.setSetting(key, m) }, Modifier.weight(1f), height = 32.dp)
                        }
                    }
                }
            }
        }
    }
}
