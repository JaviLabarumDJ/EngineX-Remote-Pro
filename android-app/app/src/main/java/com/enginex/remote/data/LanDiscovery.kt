package com.enginex.remote.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit

object LanDiscovery {
    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(700, TimeUnit.MILLISECONDS)
        .readTimeout(900, TimeUnit.MILLISECONDS)
        .build()

    /**
     * Discovers EngineX OS decks on the local Wi-Fi network in ~1.2s:
     * 1) UDP broadcast on port 17911 (answered immediately by enginex-remoted)
     * 2) Parallel HTTP check of known/likely IPs (including last saved IP & common local subnet)
     */
    suspend fun discover(hintIps: List<String> = emptyList()): List<DiscoveredDeck> = withContext(Dispatchers.IO) {
        val found = LinkedHashMap<String, DiscoveredDeck>()

        // 1. UDP Broadcast on 17911
        runCatching {
            DatagramSocket().use { sock ->
                sock.broadcast = true
                sock.soTimeout = 900
                val payload = "ENGINEX_DISCOVER".toByteArray()
                val targets = mutableListOf(InetAddress.getByName("255.255.255.255"))
                localBroadcastAddresses().forEach { targets += it }
                for (t in targets.distinct()) {
                    runCatching {
                        sock.send(DatagramPacket(payload, payload.size, t, 17911))
                    }
                }
                val deadline = System.currentTimeMillis() + 1000
                val buf = ByteArray(1024)
                while (System.currentTimeMillis() < deadline) {
                    val pkt = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(pkt)
                        val txt = String(pkt.data, 0, pkt.length).trim()
                        val json = JSONObject(txt)
                        val ip = json.optString("ip", pkt.address.hostAddress ?: "")
                        if (ip.isNotBlank()) {
                            found[ip] = DiscoveredDeck(
                                ip = ip,
                                model = json.optString("deckModel", "Denon Prime 4"),
                                version = json.optString("enginexVersion", "5.4.0.5"),
                                webuiPort = json.optInt("webuiPort", 8080),
                                remotePort = json.optInt("remotePort", 17910),
                                hasMod = true
                            )
                        }
                    } catch (_: Exception) {
                        break
                    }
                }
            }
        }

        // 2. Direct HTTP probe on hint IPs (catches decks even before the Mod is installed!)
        val candidates = (hintIps + listOf("192.168.0.13")).map { it.trim() }.filter { it.isNotBlank() }.distinct()
        coroutineScope {
            candidates.filter { !found.containsKey(it) }.map { ip ->
                async { probeHost(ip) }
            }.awaitAll().filterNotNull().forEach { deck ->
                found[deck.ip] = deck
            }
        }

        found.values.toList()
    }

    private fun probeHost(ip: String): DiscoveredDeck? {
        // First try Mod health (:17910)
        runCatching {
            val req = Request.Builder().url("http://$ip:17910/health").get().build()
            probeClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val j = JSONObject(resp.body?.string() ?: "{}")
                    if (j.optBoolean("ok", false)) {
                        return DiscoveredDeck(
                            ip = ip,
                            model = j.optString("deckModel", "Denon Prime 4"),
                            version = j.optString("enginexVersion", "5.4.0.5"),
                            webuiPort = j.optInt("webuiPort", 8080),
                            remotePort = j.optInt("remotePort", 17910),
                            hasMod = true
                        )
                    }
                }
            }
        }
        // Fallback: try stock EngineX WebUI (:8080/boot-status or /)
        runCatching {
            val req = Request.Builder().url("http://$ip:8080/boot-status").get().build()
            probeClient.newCall(req).execute().use { resp ->
                if (resp.code in 200..499) {
                    val body = resp.body?.string().orEmpty()
                    if (body.contains("EngineX", ignoreCase = true) || resp.code == 200 || resp.code == 401) {
                        return DiscoveredDeck(
                            ip = ip,
                            model = "EngineX Deck",
                            version = "5.4.0.5",
                            webuiPort = 8080,
                            remotePort = 17910,
                            hasMod = false
                        )
                    }
                }
            }
        }
        return null
    }

    private fun localBroadcastAddresses(): List<InetAddress> {
        val out = mutableListOf<InetAddress>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return out
            for (iface in ifaces.toList()) {
                if (!iface.isUp || iface.isLoopback) continue
                for (ia in iface.interfaceAddresses) {
                    val addr = ia.address
                    val bc = ia.broadcast
                    if (addr is Inet4Address && bc != null) {
                        out += bc
                    }
                }
            }
        }
        return out
    }
}
