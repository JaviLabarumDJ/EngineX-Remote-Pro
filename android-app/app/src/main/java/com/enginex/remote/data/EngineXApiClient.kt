package com.enginex.remote.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class MemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val list = store.getOrPut(url.host) { mutableListOf() }
        synchronized(list) {
            for (c in cookies) {
                list.removeAll { it.name == c.name }
                if (c.expiresAt > System.currentTimeMillis()) list.add(c)
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val list = store[url.host] ?: return emptyList()
        synchronized(list) {
            val now = System.currentTimeMillis()
            list.removeAll { it.expiresAt <= now }
            return list.toList()
        }
    }

    fun rawCookiesForHost(host: String): List<String> {
        val list = store[host] ?: return emptyList()
        synchronized(list) {
            return list.map { "${it.name}=${it.value}; Path=${it.path}" }
        }
    }

    fun clear() = store.clear()
}

data class ConnectResult(
    val ok: Boolean,
    val modInstalled: Boolean = false,
    val deckModel: String = "PRIME 4",
    val version: String = "5.4.0.5",
    val error: String = ""
)

class EngineXApiClient {
    val cookieJar = MemoryCookieJar()

    private val http = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .followRedirects(false)
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val wsHttp = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    @Volatile var host: String = ""
    @Volatile var accessCode: String = ""
    @Volatile var modToken: String = ""
    @Volatile var modAvailable: Boolean = false
    @Volatile private var webSocket: WebSocket? = null

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun webuiBase(): String = "http://$host:8080"
    private fun modBase(): String = "http://$host:17910"
    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    suspend fun connect(ip: String, code: String): ConnectResult = withContext(Dispatchers.IO) {
        host = ip.trim()
        accessCode = code.trim()
        modToken = ""
        modAvailable = false
        cookieJar.clear()

        var webuiOk = false
        var webuiErr = ""
        var version = "5.4.0.5"
        var deckModel = "Denon Prime 4"

        // 1. Authenticate against native EngineX WebUI (:8080/login)
        runCatching {
            val form = FormBody.Builder().add("token", accessCode).build()
            val req = Request.Builder().url("${webuiBase()}/login").post(form).build()
            http.newCall(req).execute().use { resp ->
                if (resp.code == 303 || resp.code == 200) {
                    webuiOk = true
                } else if (resp.code == 401) {
                    webuiErr = "Código de acceso o PIN incorrecto"
                } else if (resp.code == 423) {
                    webuiErr = "PIN pausado por intentos fallidos; usa el código XXXX-XXXX"
                } else if (resp.code == 429) {
                    webuiErr = "Demasiados intentos; espera 1 minuto"
                } else {
                    webuiErr = "Error de acceso (${resp.code})"
                }
            }
        }.onFailure {
            webuiErr = "No se pudo conectar a $host:8080 (${it.message ?: "sin respuesta"})"
        }

        // 2. Check & authenticate against EngineX Remote Pro Mod (:17910/api/v1/auth)
        runCatching {
            val body = JSONObject().put("token", accessCode).toString().toRequestBody(jsonType)
            val req = Request.Builder().url("${modBase()}/api/v1/auth").post(body).build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val j = JSONObject(resp.body?.string() ?: "{}")
                    if (j.optBoolean("ok", false)) {
                        modToken = j.optString("sessionToken", accessCode)
                        modAvailable = true
                        deckModel = j.optString("deckModel", deckModel)
                        version = j.optString("enginexVersion", version)
                    }
                }
            }
        }

        if (!webuiOk && !modAvailable) {
            return@withContext ConnectResult(ok = false, error = webuiErr.ifBlank { "No se pudo conectar con la mesa" })
        }

        // Fetch version from /api/ui if WebUI is ready
        if (webuiOk) {
            runCatching {
                val st = fetchSettings()
                if (st.version.isNotBlank()) version = st.version
            }
        }

        ConnectResult(
            ok = true,
            modInstalled = modAvailable,
            deckModel = deckModel,
            version = version
        )
    }

    /** Re-authenticates against both :17910 and :8080 using the stored accessCode (e.g. after a deck reboot). */
    suspend fun refreshModAuth(): Boolean = withContext(Dispatchers.IO) {
        if (host.isBlank() || accessCode.isBlank()) return@withContext false
        var ok = false
        runCatching {
            val form = FormBody.Builder().add("token", accessCode).build()
            http.newCall(Request.Builder().url("${webuiBase()}/login").post(form).build()).execute().close()
        }
        runCatching {
            val body = JSONObject().put("token", accessCode).toString().toRequestBody(jsonType)
            val req = Request.Builder().url("${modBase()}/api/v1/auth").post(body).build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val j = JSONObject(resp.body?.string() ?: "{}")
                    if (j.optBoolean("ok", false)) {
                        modToken = j.optString("sessionToken", accessCode)
                        modAvailable = true
                        ok = true
                    }
                }
            }
        }
        if (!ok) modToken = ""
        ok
    }

    fun startWebSocket(
        onState: (FullRemoteState) -> Unit,
        onStatusChange: (Boolean) -> Unit
    ) {
        stopWebSocket()
        if (!modAvailable || host.isBlank()) return
        val tok = modToken.ifBlank { accessCode }
        val url = "ws://$host:17910/api/v1/ws?token=${enc(tok)}"
        val req = Request.Builder().url(url).build()
        webSocket = wsHttp.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onStatusChange(true)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching { parseFullState(JSONObject(text)) }.onSuccess(onState)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (response?.code == 401) {
                    modToken = ""
                }
                onStatusChange(false)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onStatusChange(false)
            }
        })
    }

    fun stopWebSocket() {
        webSocket?.close(1000, "bye")
        webSocket = null
    }

    private fun modReq(path: String): Request.Builder {
        val tok = modToken.ifBlank { accessCode }
        return Request.Builder()
            .url("${modBase()}$path")
            .header("X-EngineX-Token", tok)
    }

    private suspend fun modExecuteJson(buildReq: () -> Request): JSONObject = withContext(Dispatchers.IO) {
        var attempt = 0
        while (true) {
            var retry = false
            val result = http.newCall(buildReq()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.code == 401 && attempt == 0 && accessCode.isNotBlank()) {
                    retry = true
                    null
                } else if (!resp.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull().orEmpty()
                    throw IllegalStateException(msg.ifBlank { "HTTP ${resp.code}" })
                } else {
                    JSONObject(raw.ifBlank { "{}" })
                }
            }
            if (result != null) return@withContext result
            if (!retry) throw IllegalStateException("HTTP 401")
            attempt++
            refreshModAuth()
        }
        @Suppress("UNREACHABLE_CODE")
        JSONObject()
    }

    private suspend fun modGetJson(path: String): JSONObject = modExecuteJson { modReq(path).get().build() }

    private suspend fun modPostJson(path: String, payload: JSONObject = JSONObject()): JSONObject {
        val bodyStr = payload.toString()
        return modExecuteJson { modReq(path).post(bodyStr.toRequestBody(jsonType)).build() }
    }

    private suspend fun modDelete(path: String): JSONObject = modExecuteJson { modReq(path).delete().build() }

    // --- Live State & Deck/Mixer Commands ---

    suspend fun fetchRemoteState(): FullRemoteState = parseFullState(modGetJson("/api/v1/state"))

    suspend fun sendDeckCmd(
        deck: Int,
        action: String,
        param: String? = null,
        value: Any? = null
    ) {
        val j = JSONObject().put("action", action)
        if (param != null) j.put("param", param)
        if (value != null) j.put("value", value)
        modPostJson("/api/v1/deck/$deck/cmd", j)
    }

    suspend fun loadTrackToDeck(deck: Int, track: TrackItem, autoPlay: Boolean = false) {
        val j = JSONObject()
            .put("action", "loadTrack")
            .put("localPath", track.localPath)
            .put("gatewayId", track.gatewayId)
            .put("title", track.title)
            .put("artist", track.artist)
            .put("source", track.source)
            .put("autoPlay", autoPlay)
        modPostJson("/api/v1/deck/$deck/cmd", j)
    }

    suspend fun sendMixerCmd(channel: Int, param: String, value: Float, action: String = "mixerSet") {
        val j = JSONObject()
            .put("channel", channel)
            .put("action", action)
            .put("param", param)
            .put("value", value.toDouble())
        modPostJson("/api/v1/mixer/cmd", j)
    }

    // --- Booth Screen Lock ---

    suspend fun updateScreenLock(
        locked: Boolean? = null,
        message: String? = null,
        pin: String? = null,
        dimMode: Boolean? = null
    ): ScreenLockState {
        val j = JSONObject()
        if (locked != null) j.put("locked", locked)
        if (message != null) j.put("message", message)
        if (pin != null) j.put("pin", pin)
        if (dimMode != null) j.put("dimMode", dimMode)
        val out = modPostJson("/api/v1/screen-lock", j)
        return ScreenLockState(
            locked = out.optBoolean("locked", false),
            message = out.optString("message", "Cabina bloqueada · EngineX Remote Pro"),
            pin = out.optString("pin", "2468"),
            dimMode = out.optBoolean("dimMode", false),
            lockedAt = out.optLong("lockedAt", 0L)
        )
    }

    // --- Queue, AutoMix & Saved Playlists ---

    suspend fun addToQueue(track: TrackItem, playNext: Boolean = false) {
        val t = JSONObject()
            .put("source", track.source)
            .put("title", track.title)
            .put("artist", track.artist)
            .put("album", track.album)
            .put("bpm", track.bpm)
            .put("key", track.key)
            .put("durationSec", track.durationSec)
            .put("localPath", track.localPath)
            .put("drive", track.drive)
            .put("gatewayId", track.gatewayId)
            .put("trackId", track.trackId)
        val body = JSONObject().put("track", t).put("playNext", playNext)
        modPostJson("/api/v1/queue/add", body)
    }

    suspend fun removeFromQueue(id: String) {
        modDelete("/api/v1/queue/${enc(id)}")
    }

    suspend fun moveInQueue(from: Int, to: Int) {
        modPostJson("/api/v1/queue/move", JSONObject().put("from", from).put("to", to))
    }

    suspend fun shuffleQueue() { modPostJson("/api/v1/queue/shuffle") }
    suspend fun clearQueue() { modPostJson("/api/v1/queue/clear") }
    suspend fun triggerMixNow() { modPostJson("/api/v1/queue/mix-now") }
    suspend fun cancelMix() { modPostJson("/api/v1/queue/cancel-mix") }

    suspend fun updateAutoMix(
        enabled: Boolean? = null,
        bars: Int? = null,
        syncBpm: Boolean? = null,
        glideReturn: Boolean? = null,
        leadSec: Int? = null,
        loopQueue: Boolean? = null
    ) {
        val j = JSONObject()
        if (enabled != null) j.put("enabled", enabled)
        if (bars != null) j.put("bars", bars)
        if (syncBpm != null) j.put("syncBpm", syncBpm)
        if (glideReturn != null) j.put("glideReturn", glideReturn)
        if (leadSec != null) j.put("leadSec", leadSec)
        if (loopQueue != null) j.put("loopQueue", loopQueue)
        modPostJson("/api/v1/queue/automix", j)
    }

    suspend fun listSavedPlaylists(): List<SavedPlaylist> {
        val j = modGetJson("/api/v1/playlists")
        val arr = j.optJSONArray("playlists") ?: JSONArray()
        return (0 until arr.length()).map { idx ->
            val o = arr.getJSONObject(idx)
            val itemsArr = o.optJSONArray("items") ?: JSONArray()
            SavedPlaylist(
                id = o.optString("id"),
                name = o.optString("name"),
                createdAt = o.optLong("createdAt"),
                items = parseQueueItems(itemsArr)
            )
        }
    }

    suspend fun saveQueueAsPlaylist(name: String) {
        modPostJson("/api/v1/playlists", JSONObject().put("name", name))
    }

    suspend fun deleteSavedPlaylist(id: String) {
        modDelete("/api/v1/playlists/${enc(id)}")
    }

    suspend fun enqueueSavedPlaylist(id: String, replace: Boolean) {
        modPostJson("/api/v1/playlists/${enc(id)}/enqueue", JSONObject().put("replace", replace))
    }

    // --- Unified Local USB & Streaming Browser ---

    suspend fun listStreamingSources(): List<StreamingSourceInfo> {
        val j = modGetJson("/api/v1/streaming/sources")
        val arr = j.optJSONArray("sources") ?: JSONArray()
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            StreamingSourceInfo(
                id = o.optString("id"),
                name = o.optString("name"),
                loggedIn = o.optBoolean("loggedIn", true),
                active = o.optBoolean("active", false)
            )
        }
    }

    suspend fun listPlaylists(source: String): List<PlaylistInfo> {
        val j = if (source == "usb") {
            modGetJson("/api/v1/library/playlists")
        } else {
            modGetJson("/api/v1/streaming/playlists?source=${enc(source)}")
        }
        val arr = j.optJSONArray("playlists") ?: JSONArray()
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            PlaylistInfo(
                id = o.optString("id"),
                name = o.optString("name"),
                source = o.optString("source", source),
                trackCount = o.optInt("trackCount", 0)
            )
        }
    }

    suspend fun listTracks(source: String, playlistId: String = "", query: String = ""): List<TrackItem> {
        val j = when {
            source == "usb" -> {
                modGetJson("/api/v1/library/tracks?playlist=${enc(playlistId)}&q=${enc(query)}")
            }
            query.isNotBlank() && source != "offline" -> {
                modGetJson("/api/v1/streaming/search?source=${enc(source)}&q=${enc(query)}")
            }
            else -> {
                modGetJson("/api/v1/streaming/tracks?source=${enc(source)}&playlist=${enc(playlistId)}")
            }
        }
        val arr = j.optJSONArray("tracks") ?: JSONArray()
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            TrackItem(
                id = o.optString("id"),
                source = o.optString("source", source),
                title = o.optString("title"),
                artist = o.optString("artist"),
                album = o.optString("album"),
                bpm = o.optDouble("bpm", 0.0),
                key = o.optString("key"),
                durationSec = o.optInt("durationSec", 0),
                localPath = o.optString("localPath"),
                drive = o.optString("drive"),
                gatewayId = o.optLong("gatewayId", 0L),
                trackId = o.optString("trackId"),
                cached = o.optBoolean("cached", false)
            )
        }
    }

    // --- Native EngineX :8080 Settings API (Works even WITHOUT the Mod!) ---

    suspend fun fetchSettings(): EngineXSettings = withContext(Dispatchers.IO) {
        val j = if (modAvailable) {
            runCatching { modGetJson("/api/v1/settings") }.getOrElse { webuiGetJson("/api/ui") }
        } else {
            webuiGetJson("/api/ui")
        }
        val logged = mutableListOf<String>()
        j.optJSONArray("loggedIn")?.let { arr ->
            for (i in 0 until arr.length()) logged += arr.optString(i)
        }
        EngineXSettings(
            version = j.optString("version", "5.4.0.5"),
            performanceMode = j.optString("performanceMode", "standard"),
            outputEq = j.optBoolean("outputEq", false),
            outputEqBooth = j.optBoolean("outputEqBooth", false),
            outputEqLow = j.optInt("outputEqLow", 0),
            outputEqMid = j.optInt("outputEqMid", 0),
            outputEqHigh = j.optInt("outputEqHigh", 0),
            headphoneGain = j.optInt("headphoneGain", 0),
            masterLimiter = j.optBoolean("masterLimiter", false),
            autoGain = j.optBoolean("autoGain", false),
            pioneerFx = j.optString("pioneerFx", "off"),
            colorFxSlot = j.optString("colorFxSlot", "all"),
            upfaderEcho = j.optBoolean("upfaderEcho", false),
            stemsTarget = j.optString("stemsTarget", "official"),
            stemsQuality = j.optString("stemsQuality", "standard"),
            stemsEqMode = j.optBoolean("stemsEqMode", false),
            stemsEqPast = j.optString("stemsEqPast", "louder"),
            instantStems = j.optBoolean("instantStems", false),
            dvsDeck1 = j.optString("dvsDeck1", "off"),
            dvsDeck2 = j.optString("dvsDeck2", "off"),
            dvsDeck3 = j.optString("dvsDeck3", "off"),
            dvsDeck4 = j.optString("dvsDeck4", "off"),
            waveform = j.optString("waveform", "blue"),
            analyzer = j.optString("analyzer", "beatgridx"),
            prolinkShare = j.optBoolean("prolinkShare", false),
            broadcastEnabled = j.optBoolean("broadcastEnabled", false),
            autoMixNative = j.optBoolean("autoMix", false),
            autoMixBarsNative = j.optString("autoMixBars", "4"),
            trackGain = j.optString("trackGain", "off"),
            loggedIn = logged
        )
    }

    suspend fun updateSetting(key: String, value: String): EngineXSettings = withContext(Dispatchers.IO) {
        if (modAvailable) {
            runCatching { modPostJson("/api/v1/settings", JSONObject().put(key, value)) }
                .onFailure { webuiPostQuery("/api/ui?${enc(key)}=${enc(value)}") }
        } else {
            webuiPostQuery("/api/ui?${enc(key)}=${enc(value)}")
        }
        fetchSettings()
    }

    suspend fun setBroadcastEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        webuiPostQuery("/api/broadcast?enabled=${if (enabled) "1" else "0"}")
    }

    private fun webuiGetJson(path: String): JSONObject {
        val req = Request.Builder().url("${webuiBase()}$path").get().build()
        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("WebUI HTTP ${resp.code}")
            return JSONObject(raw.ifBlank { "{}" })
        }
    }

    private fun webuiPostQuery(path: String) {
        val req = Request.Builder()
            .url("${webuiBase()}$path")
            .post("".toRequestBody(null))
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("WebUI POST HTTP ${resp.code}")
        }
    }

    // --- JSON Parsers ---

    private fun parseFullState(j: JSONObject): FullRemoteState {
        val snap = j.optJSONObject("snapshot") ?: JSONObject()
        val decksArr = snap.optJSONArray("decks") ?: JSONArray()
        val decks = if (decksArr.length() > 0) {
            (0 until decksArr.length()).map { parseDeck(decksArr.getJSONObject(it)) }
        } else {
            (1..4).map { DeckState(deck = it) }
        }
        val am = j.optJSONObject("autoMix") ?: JSONObject()
        val sl = j.optJSONObject("screenLock") ?: JSONObject()
        return FullRemoteState(
            bridgeOnline = j.optBoolean("bridgeOnline", false),
            deckModel = j.optString("deckModel", "PRIME 4"),
            enginexVersion = j.optString("enginexVersion", "5.4.0.5"),
            modVersion = j.optString("modVersion", ""),
            decks = decks,
            crossfader = snap.optDouble("crossfader", 0.5).toFloat(),
            mixActive = snap.optBoolean("mixActive", false),
            mixPhase = snap.optString("mixPhase", "idle"),
            autoMix = AutoMixState(
                enabled = am.optBoolean("enabled", false),
                bars = am.optInt("bars", 4),
                syncBpm = am.optBoolean("syncBpm", true),
                glideReturn = am.optBoolean("glideReturn", true),
                leadSec = am.optInt("leadSec", 40),
                loopQueue = am.optBoolean("loopQueue", false),
                phase = am.optString("phase", "idle"),
                statusText = am.optString("statusText", "Listo"),
                activeDeck = am.optInt("activeDeck", 0),
                nextDeck = am.optInt("nextDeck", 0),
                nextItemId = am.optString("nextItemId", ""),
                countdownSec = am.optInt("countdownSec", 0)
            ),
            screenLock = ScreenLockState(
                locked = sl.optBoolean("locked", false),
                message = sl.optString("message", "Cabina bloqueada · EngineX Remote Pro"),
                pin = sl.optString("pin", "2468"),
                dimMode = sl.optBoolean("dimMode", false),
                lockedAt = sl.optLong("lockedAt", 0L)
            ),
            queue = parseQueueItems(j.optJSONArray("queue") ?: JSONArray()),
            history = parseQueueItems(j.optJSONArray("history") ?: JSONArray())
        )
    }

    private fun parseDeck(o: JSONObject): DeckState {
        val st = o.optJSONObject("stems") ?: JSONObject()
        val mx = o.optJSONObject("mixer") ?: JSONObject()
        return DeckState(
            deck = o.optInt("deck", 1),
            loaded = o.optBoolean("loaded", false),
            loading = o.optBoolean("loading", false),
            playing = o.optBoolean("playing", false),
            title = o.optString("title", ""),
            artist = o.optString("artist", ""),
            key = o.optString("key", ""),
            uri = o.optString("uri", ""),
            posMs = o.optLong("posMs", 0L),
            lenMs = o.optLong("lenMs", 0L),
            bpm = o.optDouble("bpm", 0.0),
            originalBpm = o.optDouble("originalBpm", 0.0),
            pitch = o.optDouble("pitch", 0.5).toFloat(),
            syncMode = o.optString("syncMode", "Off"),
            keyLock = o.optBoolean("keyLock", false),
            slip = o.optBoolean("slip", false),
            loopActive = o.optBoolean("loopActive", false),
            beatNumber = o.optInt("beatNumber", 0),
            stems = StemStates(
                vocal = st.optBoolean("vocal", true),
                drums = st.optBoolean("drums", true),
                bass = st.optBoolean("bass", true),
                melody = st.optBoolean("melody", true)
            ),
            mixer = ChannelMixer(
                volume = mx.optDouble("volume", 0.8).toFloat(),
                trim = mx.optDouble("trim", 0.5).toFloat(),
                eqLow = mx.optDouble("eqLow", 0.5).toFloat(),
                eqMid = mx.optDouble("eqMid", 0.5).toFloat(),
                eqHigh = mx.optDouble("eqHigh", 0.5).toFloat(),
                sweepFx = mx.optDouble("sweepFx", 0.5).toFloat(),
                postLevel = mx.optDouble("postLevel", 0.0).toFloat(),
                lineIn = mx.optBoolean("lineIn", false)
            )
        )
    }

    private fun parseQueueItems(arr: JSONArray): List<QueueItem> {
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            QueueItem(
                id = o.optString("id"),
                source = o.optString("source", "usb"),
                title = o.optString("title"),
                artist = o.optString("artist"),
                album = o.optString("album"),
                bpm = o.optDouble("bpm", 0.0),
                key = o.optString("key"),
                durationSec = o.optInt("durationSec", 0),
                localPath = o.optString("localPath"),
                drive = o.optString("drive"),
                gatewayId = o.optLong("gatewayId", 0L),
                trackId = o.optString("trackId"),
                status = o.optString("status", "queued"),
                loadedDeck = o.optInt("loadedDeck", 0),
                error = o.optString("error", "")
            )
        }
    }
}
