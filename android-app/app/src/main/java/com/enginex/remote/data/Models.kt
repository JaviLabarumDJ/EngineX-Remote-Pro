package com.enginex.remote.data

data class DiscoveredDeck(
    val ip: String,
    val model: String = "Denon Prime 4",
    val version: String = "5.4.0.5",
    val webuiPort: Int = 8080,
    val remotePort: Int = 17910,
    val hasMod: Boolean = false
)

data class SavedDeckProfile(
    val name: String,
    val ip: String,
    val code: String
)

data class StemStates(
    val vocal: Boolean = true,
    val drums: Boolean = true,
    val bass: Boolean = true,
    val melody: Boolean = true
)

data class ChannelMixer(
    val volume: Float = 0.8f,
    val trim: Float = 0.5f,
    val eqLow: Float = 0.5f,
    val eqMid: Float = 0.5f,
    val eqHigh: Float = 0.5f,
    val sweepFx: Float = 0.5f,
    val postLevel: Float = 0f,
    val lineIn: Boolean = false
)

data class DeckState(
    val deck: Int,
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val playing: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val key: String = "",
    val uri: String = "",
    val posMs: Long = 0L,
    val lenMs: Long = 0L,
    val bpm: Double = 0.0,
    val originalBpm: Double = 0.0,
    val pitch: Float = 0.5f,
    val syncMode: String = "Off",
    val keyLock: Boolean = false,
    val slip: Boolean = false,
    val loopActive: Boolean = false,
    val beatNumber: Int = 0,
    val stems: StemStates = StemStates(),
    val mixer: ChannelMixer = ChannelMixer()
)

data class QueueItem(
    val id: String = "",
    val source: String = "usb",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val bpm: Double = 0.0,
    val key: String = "",
    val durationSec: Int = 0,
    val localPath: String = "",
    val drive: String = "",
    val gatewayId: Long = 0L,
    val trackId: String = "",
    val status: String = "queued",
    val loadedDeck: Int = 0,
    val error: String = ""
)

data class AutoMixState(
    val enabled: Boolean = false,
    val bars: Int = 4,
    val syncBpm: Boolean = true,
    val glideReturn: Boolean = true,
    val leadSec: Int = 40,
    val loopQueue: Boolean = false,
    val phase: String = "idle",
    val statusText: String = "AutoMix en pausa",
    val activeDeck: Int = 0,
    val nextDeck: Int = 0,
    val nextItemId: String = "",
    val countdownSec: Int = 0
)

data class SavedPlaylist(
    val id: String,
    val name: String,
    val createdAt: Long,
    val items: List<QueueItem>
)

data class TrackItem(
    val id: String,
    val source: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val bpm: Double = 0.0,
    val key: String = "",
    val durationSec: Int = 0,
    val localPath: String = "",
    val drive: String = "",
    val gatewayId: Long = 0L,
    val trackId: String = "",
    val cached: Boolean = false
)

data class PlaylistInfo(
    val id: String,
    val name: String,
    val source: String,
    val trackCount: Int = 0
)

data class StreamingSourceInfo(
    val id: String,
    val name: String,
    val loggedIn: Boolean = true,
    val active: Boolean = false
)

data class EngineXSettings(
    val version: String = "",
    val performanceMode: String = "standard",
    val outputEq: Boolean = false,
    val outputEqBooth: Boolean = false,
    val outputEqLow: Int = 0,
    val outputEqMid: Int = 0,
    val outputEqHigh: Int = 0,
    val headphoneGain: Int = 0,
    val masterLimiter: Boolean = false,
    val autoGain: Boolean = false,
    val pioneerFx: String = "off",
    val colorFxSlot: String = "all",
    val upfaderEcho: Boolean = false,
    val stemsTarget: String = "official",
    val stemsQuality: String = "standard",
    val stemsEqMode: Boolean = false,
    val stemsEqPast: String = "louder",
    val instantStems: Boolean = false,
    val dvsDeck1: String = "off",
    val dvsDeck2: String = "off",
    val dvsDeck3: String = "off",
    val dvsDeck4: String = "off",
    val waveform: String = "blue",
    val analyzer: String = "beatgridx",
    val prolinkShare: Boolean = false,
    val broadcastEnabled: Boolean = false,
    val autoMixNative: Boolean = false,
    val autoMixBarsNative: String = "4",
    val trackGain: String = "off",
    val loggedIn: List<String> = emptyList()
)

data class ScreenLockState(
    val locked: Boolean = false,
    val message: String = "Cabina bloqueada · Control desde EngineX Remote",
    val pin: String = "2468",
    val dimMode: Boolean = false,
    val lockedAt: Long = 0L
)

data class FullRemoteState(
    val bridgeOnline: Boolean = false,
    val deckModel: String = "PRIME 4",
    val enginexVersion: String = "5.4.0.5",
    val modVersion: String = "",
    val decks: List<DeckState> = (1..4).map { DeckState(deck = it) },
    val crossfader: Float = 0.5f,
    val mixActive: Boolean = false,
    val mixPhase: String = "idle",
    val autoMix: AutoMixState = AutoMixState(),
    val screenLock: ScreenLockState = ScreenLockState(),
    val queue: List<QueueItem> = emptyList(),
    val history: List<QueueItem> = emptyList()
)
