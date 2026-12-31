package com.enginex.remote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enginex.remote.data.DeckState
import com.enginex.remote.data.DiscoveredDeck
import com.enginex.remote.data.SavedDeckProfile

@Composable
fun ConnectScreen(
    state: AppUiState,
    onIpChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onScan: () -> Unit,
    onPickDiscovered: (DiscoveredDeck) -> Unit,
    onPickProfile: (SavedDeckProfile) -> Unit,
    onConnect: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BoothColors.Bg)
    ) {
        // Dramatic top ambient green spotlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            BoothColors.EngineGreen.copy(alpha = 0.16f),
                            BoothColors.DeckBlue.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centerpiece Large Spinning Denon Platter Hero
            HeroDenonPlatter(
                deck = DeckState(deck = 1, playing = state.scanning || state.connecting, bpm = 128.0),
                accent = BoothColors.EngineGreen,
                size = 124.dp,
                onTap = onScan
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "DENON DJ  ·  ENGINEX OS",
                    color = BoothColors.EngineGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.4.sp
                )
                Text(
                    "BOOTH REMOTE",
                    color = BoothColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
                Text(
                    "4 Decks · Rotary EQ · AutoMix · Screen Lock",
                    color = BoothColors.TextMuted,
                    fontSize = 12.sp
                )
            }

            // LAN Radar Module
            DenonPanel(
                ledColor = if (state.discoveredDecks.isNotEmpty()) BoothColors.EngineGreen else BoothColors.DeckBlue,
                ledActive = state.discoveredDecks.isNotEmpty() || state.scanning,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimatedPulseLed(
                            color = if (state.discoveredDecks.isNotEmpty()) BoothColors.EngineGreen else BoothColors.DeckBlue,
                            pulsing = state.scanning || state.discoveredDecks.isNotEmpty()
                        )
                        Text(
                            if (state.scanning) "ESCANEANDO CABINA..." else "CONSOLAS EN RED",
                            color = BoothColors.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                    TactilePad(
                        label = "BUSCAR",
                        active = state.scanning,
                        accent = BoothColors.EngineGreen,
                        onClick = onScan,
                        enabled = !state.scanning,
                        height = 30.dp,
                        modifier = Modifier.width(80.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (state.discoveredDecks.isEmpty() && !state.scanning) {
                    Text(
                        "Conecta al mismo Wi-Fi que tu Prime 4 y pulsa BUSCAR.",
                        color = BoothColors.TextMuted,
                        fontSize = 12.sp
                    )
                } else {
                    state.discoveredDecks.forEach { d ->
                        val sel = state.ip == d.ip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) BoothColors.EngineGreen.copy(alpha = 0.14f) else Color(0xFF0A0D12))
                                .border(1.dp, if (sel) BoothColors.EngineGreen else BoothColors.Border, RoundedCornerShape(10.dp))
                                .clickable { onPickDiscovered(d) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(d.model.uppercase(), color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 0.8.sp)
                                Text("${d.ip} · EngineX ${d.version}", color = BoothColors.TextMuted, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (d.hasMod) BoothColors.EngineGreen else BoothColors.CueAmber)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    if (d.hasMod) "PRO" else "WEB",
                                    color = Color(0xFF040608),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }

            if (state.savedProfiles.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.savedProfiles.take(3).forEach { p ->
                        val sel = state.ip == p.ip
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) BoothColors.SurfaceHi else BoothColors.SurfaceCard)
                                .border(1.dp, if (sel) BoothColors.EngineGreen else BoothColors.Border, RoundedCornerShape(10.dp))
                                .clickable { onPickProfile(p) }
                                .padding(10.dp)
                        ) {
                            Text(p.name.ifBlank { "PRIME 4" }.uppercase(), color = BoothColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 11.sp, maxLines = 1)
                            Text(p.ip, color = BoothColors.TextMuted, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }

            // Custom Sleek Input Capsules
            DenonPanel(ledColor = BoothColors.BorderHi, modifier = Modifier.fillMaxWidth()) {
                Text("ACCESO DIRECTO", color = BoothColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(Modifier.height(10.dp))

                BoothInputCapsule(
                    value = state.ip,
                    onValueChange = onIpChange,
                    placeholder = "IP de la Prime 4 (ej. 192.168.0.15)",
                    leadingIcon = Icons.Rounded.Wifi,
                    leadingTint = BoothColors.EngineGreen,
                    trailingClear = true
                )

                Spacer(Modifier.height(10.dp))

                BoothInputCapsule(
                    value = state.code,
                    onValueChange = onCodeChange,
                    placeholder = "Código de acceso (XXXX-XXXX)",
                    leadingIcon = Icons.Rounded.Key,
                    leadingTint = BoothColors.CueAmber,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                )

                if (state.error.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(state.error, color = BoothColors.AlertRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = onConnect,
                    enabled = !state.connecting,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BoothColors.EngineGreen,
                        contentColor = Color(0xFF040608)
                    )
                ) {
                    if (state.connecting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = Color(0xFF040608))
                        Spacer(Modifier.width(10.dp))
                        Text("CONECTANDO...", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    } else {
                        Text("CONECTAR A CABINA", fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 1.2.sp)
                    }
                }
            }
        }
    }
}
