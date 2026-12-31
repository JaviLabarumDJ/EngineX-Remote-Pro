package com.enginex.remote.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.enginex.remote.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    DECKS("Decks"),
    QUEUE("AutoMix"),
    MUSIC("Música"),
    CONTROLS("Ajustes"),
    WEB("Web")
}

data class AppUiState(
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val wsLive: Boolean = false,
    val modInstalled: Boolean = false,
    val ip: String = "192.168.0.13",
    val code: String = "",
    val deckModel: String = "Denon Prime 4",
    val version: String = "5.4.0.5",
    val error: String = "",
    val toast: String = "",
    val scanning: Boolean = false,
    val discoveredDecks: List<DiscoveredDeck> = emptyList(),
    val savedProfiles: List<SavedDeckProfile> = emptyList(),
    val activeTab: MainTab = MainTab.DECKS,
    val remote: FullRemoteState = FullRemoteState(),
    val settings: EngineXSettings = EngineXSettings(),
    val streamingSources: List<StreamingSourceInfo> = emptyList(),
    val selectedSource: String = "usb",
    val playlists: List<PlaylistInfo> = emptyList(),
    val selectedPlaylistId: String = "",
    val tracks: List<TrackItem> = emptyList(),
    val searchQuery: String = "",
    val loadingMusic: Boolean = false,
    val savedPlaylists: List<SavedPlaylist> = emptyList()
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val api = EngineXApiClient()
    private val prefs = SessionPrefs(app)

    private val _ui = MutableStateFlow(
        AppUiState(
            ip = prefs.lastIp,
            code = prefs.lastCode,
            savedProfiles = prefs.savedProfiles()
        )
    )
    val ui: StateFlow<AppUiState> = _ui.asStateFlow()

    private var reconnectJob: Job? = null
    private var searchJob: Job? = null
    private var toastJob: Job? = null
    private val lastSliderSent = mutableMapOf<String, Long>()

    init {
        scanLan()
    }

    fun updateIp(v: String) = _ui.update { it.copy(ip = v, error = "") }
    fun updateCode(v: String) = _ui.update { it.copy(code = v, error = "") }
    fun selectTab(tab: MainTab) {
        _ui.update { it.copy(activeTab = tab) }
        if (tab == MainTab.CONTROLS) refreshSettings()
        if (tab == MainTab.QUEUE && _ui.value.modInstalled) refreshSavedPlaylists()
        if (tab == MainTab.MUSIC && _ui.value.modInstalled && _ui.value.tracks.isEmpty()) {
            loadSource(_ui.value.selectedSource)
        }
    }

    fun showToast(msg: String) {
        toastJob?.cancel()
        _ui.update { it.copy(toast = msg) }
        toastJob = viewModelScope.launch {
            delay(2600)
            _ui.update { it.copy(toast = "") }
        }
    }

    fun scanLan() {
        viewModelScope.launch {
            _ui.update { it.copy(scanning = true) }
            val hints = (_ui.value.savedProfiles.map { it.ip } + _ui.value.ip).distinct()
            val found = LanDiscovery.discover(hints)
            _ui.update { st ->
                st.copy(
                    scanning = false,
                    discoveredDecks = found,
                    ip = if (st.ip.isBlank() && found.isNotEmpty()) found.first().ip else st.ip
                )
            }
        }
    }

    fun pickDiscovered(deck: DiscoveredDeck) {
        val savedCode = _ui.value.savedProfiles.firstOrNull { it.ip == deck.ip }?.code ?: _ui.value.code
        _ui.update { it.copy(ip = deck.ip, code = savedCode, error = "") }
    }

    fun pickSavedProfile(p: SavedDeckProfile) {
        _ui.update { it.copy(ip = p.ip, code = p.code, error = "") }
    }

    fun connect() {
        val ip = _ui.value.ip.trim()
        val code = _ui.value.code.trim()
        if (ip.isBlank()) {
            _ui.update { it.copy(error = "Introduce la IP de tu Prime 4") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(connecting = true, error = "") }
            val res = api.connect(ip, code)
            if (!res.ok) {
                _ui.update { it.copy(connecting = false, error = res.error) }
                return@launch
            }
            prefs.lastIp = ip
            prefs.lastCode = code
            prefs.saveProfile(res.deckModel, ip, code)

            _ui.update {
                it.copy(
                    connected = true,
                    connecting = false,
                    modInstalled = res.modInstalled,
                    deckModel = res.deckModel,
                    version = res.version,
                    savedProfiles = prefs.savedProfiles(),
                    activeTab = if (res.modInstalled) MainTab.DECKS else MainTab.CONTROLS
                )
            }
            refreshSettings()
            if (res.modInstalled) {
                startLiveSync()
                refreshMusicCatalog()
                refreshSavedPlaylists()
            } else {
                showToast("Conectado a WebUI :8080 (instala el Mod Remote Pro para Decks y AutoMix en vivo)")
            }
        }
    }

    fun disconnect() {
        reconnectJob?.cancel()
        api.stopWebSocket()
        _ui.update { it.copy(connected = false, wsLive = false) }
    }

    private fun startLiveSync() {
        reconnectJob?.cancel()
        connectWs()
        reconnectJob = viewModelScope.launch {
            while (true) {
                delay(3500)
                if (_ui.value.connected && _ui.value.modInstalled && !_ui.value.wsLive) {
                    runCatching { api.refreshModAuth() }
                    runCatching { api.fetchRemoteState() }.onSuccess { st ->
                        _ui.update { it.copy(remote = st) }
                    }
                    connectWs()
                }
            }
        }
    }

    private fun connectWs() {
        api.startWebSocket(
            onState = { st -> _ui.update { it.copy(remote = st, wsLive = true) } },
            onStatusChange = { live -> _ui.update { it.copy(wsLive = live) } }
        )
    }

    // --- Deck & Mixer Actions ---

    fun deckCmd(deck: Int, action: String, param: String? = null, value: Any? = null) {
        viewModelScope.launch {
            runCatching { api.sendDeckCmd(deck, action, param, value) }
                .onFailure { showToast("Error: ${it.message}") }
        }
    }

    fun deckSliderCmd(deck: Int, action: String, value: Float) {
        val key = "d$deck:$action"
        val now = System.currentTimeMillis()
        if (now - (lastSliderSent[key] ?: 0L) < 55L) return
        lastSliderSent[key] = now
        deckCmd(deck, action, value = value)
    }

    fun mixerSliderCmd(channel: Int, param: String, value: Float) {
        val key = "m$channel:$param"
        val now = System.currentTimeMillis()
        if (now - (lastSliderSent[key] ?: 0L) < 55L) return
        lastSliderSent[key] = now
        viewModelScope.launch {
            runCatching { api.sendMixerCmd(channel, param, value) }
        }
    }

    fun mixerResetEq(channel: Int) {
        viewModelScope.launch {
            runCatching { api.sendMixerCmd(channel, "", 0.5f, action = "eqReset") }
                .onSuccess { showToast("EQ Canal $channel reiniciada") }
        }
    }

    // --- Booth Screen Lock Actions ---

    fun toggleScreenLock() {
        val next = !_ui.value.remote.screenLock.locked
        setScreenLock(locked = next)
    }

    fun setScreenLock(
        locked: Boolean? = null,
        message: String? = null,
        pin: String? = null,
        dimMode: Boolean? = null
    ) {
        if (!_ui.value.modInstalled) {
            showToast("Necesitas el Mod Remote Pro activo en la mesa")
            return
        }
        viewModelScope.launch {
            runCatching { api.updateScreenLock(locked, message, pin, dimMode) }
                .onSuccess { st ->
                    _ui.update { it.copy(remote = it.remote.copy(screenLock = st)) }
                    when {
                        locked == true -> showToast("🔒 Pantalla de la Prime 4 BLOQUEADA")
                        locked == false -> showToast("🔓 Pantalla de la Prime 4 desbloqueada")
                        pin != null -> showToast("PIN de bloqueo actualizado")
                        message != null -> showToast("Mensaje de bloqueo guardado")
                    }
                }
                .onFailure { showToast("Error bloqueo: ${it.message}") }
        }
    }

    // --- Queue & AutoMix Actions ---

    fun addTrackToQueue(track: TrackItem, playNext: Boolean = false) {
        viewModelScope.launch {
            runCatching { api.addToQueue(track, playNext) }
                .onSuccess {
                    showToast(if (playNext) "Siguiente: ${track.title}" else "Añadida: ${track.title}")
                }
                .onFailure { showToast("Error: ${it.message}") }
        }
    }

    fun enqueueAllCurrentTracks() {
        val list = _ui.value.tracks.take(40)
        if (list.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            for (t in list) {
                if (runCatching { api.addToQueue(t, false) }.isSuccess) count++
            }
            showToast("$count pistas añadidas a la cola AutoMix")
        }
    }

    fun loadTrackNow(deck: Int, track: TrackItem, autoPlay: Boolean = false) {
        viewModelScope.launch {
            showToast("Cargando ${track.title} en Deck $deck...")
            runCatching { api.loadTrackToDeck(deck, track, autoPlay) }
                .onSuccess { showToast("Enviada a Deck $deck") }
                .onFailure { showToast("Error cargando: ${it.message}") }
        }
    }

    fun removeFromQueue(id: String) {
        viewModelScope.launch { runCatching { api.removeFromQueue(id) } }
    }

    fun moveInQueue(from: Int, to: Int) {
        viewModelScope.launch { runCatching { api.moveInQueue(from, to) } }
    }

    fun shuffleQueue() {
        viewModelScope.launch {
            runCatching { api.shuffleQueue() }.onSuccess { showToast("Cola mezclada") }
        }
    }

    fun clearQueue() {
        viewModelScope.launch {
            runCatching { api.clearQueue() }.onSuccess { showToast("Cola vaciada") }
        }
    }

    fun updateAutoMix(
        enabled: Boolean? = null,
        bars: Int? = null,
        syncBpm: Boolean? = null,
        glideReturn: Boolean? = null,
        loopQueue: Boolean? = null
    ) {
        viewModelScope.launch {
            runCatching { api.updateAutoMix(enabled, bars, syncBpm, glideReturn, null, loopQueue) }
                .onFailure { showToast("Error AutoMix: ${it.message}") }
        }
    }

    fun triggerMixNow() {
        viewModelScope.launch {
            runCatching { api.triggerMixNow() }
                .onSuccess { showToast("Iniciando transición AutoMix...") }
                .onFailure { showToast(it.message ?: "Error al mezclar") }
        }
    }

    fun cancelMix() {
        viewModelScope.launch {
            runCatching { api.cancelMix() }.onSuccess { showToast("Fade cancelado · control manual") }
        }
    }

    fun refreshSavedPlaylists() {
        viewModelScope.launch {
            runCatching { api.listSavedPlaylists() }.onSuccess { list ->
                _ui.update { it.copy(savedPlaylists = list) }
            }
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        viewModelScope.launch {
            runCatching { api.saveQueueAsPlaylist(name) }
                .onSuccess {
                    showToast("Playlist '$name' guardada")
                    refreshSavedPlaylists()
                }
                .onFailure { showToast(it.message ?: "No se pudo guardar") }
        }
    }

    fun loadSavedPlaylist(id: String, replace: Boolean) {
        viewModelScope.launch {
            runCatching { api.enqueueSavedPlaylist(id, replace) }
                .onSuccess { showToast("Playlist cargada en cola") }
        }
    }

    fun deleteSavedPlaylist(id: String) {
        viewModelScope.launch {
            runCatching { api.deleteSavedPlaylist(id) }.onSuccess { refreshSavedPlaylists() }
        }
    }

    // --- Unified Music Browser (Local USB + Streaming) ---

    fun refreshMusicCatalog() {
        viewModelScope.launch {
            runCatching { api.listStreamingSources() }.onSuccess { srcs ->
                _ui.update { it.copy(streamingSources = srcs) }
            }
            loadSource(_ui.value.selectedSource)
        }
    }

    fun loadSource(source: String) {
        _ui.update { it.copy(selectedSource = source, selectedPlaylistId = "", searchQuery = "", loadingMusic = true) }
        viewModelScope.launch {
            val pls = runCatching { api.listPlaylists(source) }.getOrDefault(emptyList())
            val firstPl = pls.firstOrNull()?.id.orEmpty()
            val tracks = if (source == "usb" || firstPl.isNotBlank()) {
                runCatching { api.listTracks(source, firstPl, "") }.getOrDefault(emptyList())
            } else emptyList()
            _ui.update {
                it.copy(
                    playlists = pls,
                    selectedPlaylistId = firstPl,
                    tracks = tracks,
                    loadingMusic = false
                )
            }
        }
    }

    fun selectPlaylist(playlistId: String) {
        val src = _ui.value.selectedSource
        _ui.update { it.copy(selectedPlaylistId = playlistId, loadingMusic = true) }
        viewModelScope.launch {
            val tracks = runCatching { api.listTracks(src, playlistId, _ui.value.searchQuery) }.getOrDefault(emptyList())
            _ui.update { it.copy(tracks = tracks, loadingMusic = false) }
        }
    }

    fun updateSearch(q: String) {
        _ui.update { it.copy(searchQuery = q) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            val src = _ui.value.selectedSource
            val pl = _ui.value.selectedPlaylistId
            _ui.update { it.copy(loadingMusic = true) }
            val tracks = runCatching { api.listTracks(src, pl, q) }.getOrDefault(emptyList())
            _ui.update { it.copy(tracks = tracks, loadingMusic = false) }
        }
    }

    // --- Native Prime 4 Settings (:8080/api/ui) ---

    fun refreshSettings() {
        viewModelScope.launch {
            runCatching { api.fetchSettings() }.onSuccess { s ->
                _ui.update { it.copy(settings = s, version = s.version.ifBlank { it.version }) }
            }
        }
    }

    fun setSetting(key: String, value: String) {
        viewModelScope.launch {
            runCatching { api.updateSetting(key, value) }
                .onSuccess { updated -> _ui.update { it.copy(settings = updated) } }
                .onFailure { showToast("Error ajuste: ${it.message}") }
        }
    }

    fun setBroadcast(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { api.setBroadcastEnabled(enabled) }
                .onSuccess {
                    refreshSettings()
                    showToast(if (enabled) "Emisión en directo activada" else "Emisión detenida")
                }
                .onFailure { showToast("Error emisión: ${it.message}") }
        }
    }

    override fun onCleared() {
        api.stopWebSocket()
        super.onCleared()
    }
}
