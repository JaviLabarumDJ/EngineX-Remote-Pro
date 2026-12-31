package com.enginex.remote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enginex.remote.ui.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EngineXRemoteTheme {
                EngineXRemoteApp()
            }
        }
    }
}

@Composable
fun EngineXRemoteApp(vm: MainViewModel = viewModel()) {
    val state by vm.ui.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    if (!state.connected) {
        ConnectScreen(
            state = state,
            onIpChange = vm::updateIp,
            onCodeChange = vm::updateCode,
            onScan = vm::scanLan,
            onPickDiscovered = vm::pickDiscovered,
            onPickProfile = vm::pickSavedProfile,
            onConnect = vm::connect
        )
        return
    }

    val tabs = MainTab.entries
    val pagerState = rememberPagerState(
        initialPage = tabs.indexOf(state.activeTab).coerceAtLeast(0),
        pageCount = { tabs.size }
    )

    LaunchedEffect(pagerState.settledPage) {
        val target = tabs[pagerState.settledPage]
        if (state.activeTab != target) vm.selectTab(target)
    }

    LaunchedEffect(state.activeTab) {
        val idx = tabs.indexOf(state.activeTab)
        if (idx >= 0 && pagerState.currentPage != idx) {
            pagerState.animateScrollToPage(idx, animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f))
        }
    }

    val screenLocked = state.remote.screenLock.locked
    val playingDeck = state.remote.decks.firstOrNull { it.playing }
    val ambientTarget = when {
        screenLocked -> BoothColors.AlertRed
        playingDeck != null -> BoothColors.deckAccent(playingDeck.deck)
        state.remote.autoMix.enabled -> BoothColors.EngineGreen
        else -> BoothColors.DeckBlue
    }
    val ambientColor by animateColorAsState(ambientTarget, tween(700), label = "ambientGlow")

    val navItems = listOf(
        FluidNavItem("Decks", Icons.Rounded.Album, 0, playingDeck?.let { BoothColors.deckAccent(it.deck) } ?: BoothColors.DeckBlue),
        FluidNavItem("AutoMix", Icons.AutoMirrored.Rounded.QueueMusic, state.remote.queue.size, BoothColors.EngineGreen),
        FluidNavItem("Música", Icons.Rounded.LibraryMusic, 0, BoothColors.CueAmber),
        FluidNavItem("Cabina", Icons.Rounded.Tune, 0, if (screenLocked) BoothColors.AlertRed else BoothColors.EngineGreen),
        FluidNavItem("Web", Icons.Rounded.Public, 0, BoothColors.DeckSilver)
    )

    val fluidPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        .coerceIn(0f, (tabs.size - 1).toFloat())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BoothColors.Bg)
    ) {
        // LIVING AMBIENT CHROMATIC ATMOSPHERE (breathes in active deck / lock color!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ambientColor.copy(alpha = 0.19f),
                            ambientColor.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                // Minimalist Floating Hardware Status Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xD9101319))
                            .border(1.dp, BoothColors.Border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        AnimatedPulseLed(
                            color = when {
                                screenLocked -> BoothColors.AlertRed
                                state.wsLive && state.remote.bridgeOnline -> BoothColors.EngineGreen
                                else -> BoothColors.CueAmber
                            },
                            pulsing = state.wsLive && state.remote.bridgeOnline,
                            size = 7.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "DENON ${state.deckModel.uppercase()}",
                                color = BoothColors.TextPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${state.ip} · v${state.version}",
                                color = BoothColors.TextMuted,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }

                    if (state.modInstalled) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (screenLocked) BoothColors.AlertRed.copy(alpha = 0.24f) else Color(0xD9101319)
                                )
                                .border(
                                    1.dp,
                                    if (screenLocked) BoothColors.AlertRed else BoothColors.BorderHi,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    vm.toggleScreenLock()
                                }
                                .padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                if (screenLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = "Bloquear Prime 4",
                                tint = if (screenLocked) BoothColors.AlertRed else BoothColors.EngineGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                if (screenLocked) "LOCKED" else "LOCK",
                                color = if (screenLocked) BoothColors.AlertRed else BoothColors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xD9101319))
                            .border(1.dp, BoothColors.Border, RoundedCornerShape(12.dp))
                            .clickable { vm.disconnect() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Salir",
                            tint = BoothColors.TextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnimatedVisibility(
                        visible = pagerState.currentPage != 0 &&
                            state.modInstalled &&
                            state.remote.decks.any { it.loaded },
                        enter = slideInVertically { it / 2 } + fadeIn(),
                        exit = slideOutVertically { it / 2 } + fadeOut()
                    ) {
                        MiniNowPlayingDock(
                            decks = state.remote.decks,
                            autoMix = state.remote.autoMix,
                            onTogglePlay = { d -> vm.deckCmd(d, "togglePlay") },
                            onOpenDecks = {
                                scope.launch {
                                    pagerState.animateScrollToPage(0, animationSpec = spring(0.72f, 240f))
                                }
                            },
                            onMixNow = vm::triggerMixNow
                        )
                    }

                    FluidLiquidNavBar(
                        items = navItems,
                        fluidPosition = fluidPosition,
                        selectedIndex = pagerState.currentPage,
                        onSelect = { idx ->
                            vm.selectTab(tabs[idx])
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = idx,
                                    animationSpec = spring(dampingRatio = 0.70f, stiffness = 230f)
                                )
                            }
                        }
                    )
                }
            }
        ) { pad ->
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = pagerState.currentPage != 4,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
            ) { page ->
                when (tabs[page]) {
                    MainTab.DECKS -> DecksScreen(state = state, vm = vm)
                    MainTab.QUEUE -> QueueScreen(state = state, vm = vm)
                    MainTab.MUSIC -> MusicScreen(state = state, vm = vm)
                    MainTab.CONTROLS -> ControlsScreen(state = state, vm = vm)
                    MainTab.WEB -> WebConsoleScreen(state = state, vm = vm)
                }
            }
        }

        // Sleek floating status toast
        AnimatedVisibility(
            visible = state.toast.isNotBlank(),
            enter = fadeIn(tween(150)) + slideInVertically { -it },
            exit = fadeOut(tween(150)) + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xF5151922),
                border = BorderStroke(1.dp, BoothColors.EngineGreen.copy(alpha = 0.75f)),
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedPulseLed(BoothColors.EngineGreen, pulsing = false, size = 7.dp)
                    Text(state.toast, color = BoothColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
