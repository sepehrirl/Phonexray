package com.sepehrirl.phonexray.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.LinkProperties
import android.net.wifi.WifiInfo
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext

data class NetworkSnapshot(
    val connected: Boolean,
    val transport: String,
    val hasInternetCapability: Boolean,
    val validated: Boolean,
    val captivePortal: Boolean,
    val metered: Boolean,
    val roaming: Boolean,
    val vpnActive: Boolean,
    val downstreamEstimateKbps: Int?,
    val upstreamEstimateKbps: Int?,
    val interfaceName: String?,
    val dnsServers: List<String>,
    val localAddresses: List<String>,
    val wifiRssiDbm: Int?,
    val wifiLinkSpeedMbps: Int?,
    val wifiFrequencyMhz: Int?,
    val proxyConfigured: Boolean,
    val privateDnsActive: Boolean?
) {
    companion object {
        fun disconnected() = NetworkSnapshot(
            connected = false,
            transport = "None",
            hasInternetCapability = false,
            validated = false,
            captivePortal = false,
            metered = true,
            roaming = false,
            vpnActive = false,
            downstreamEstimateKbps = null,
            upstreamEstimateKbps = null,
            interfaceName = null,
            dnsServers = emptyList(),
            localAddresses = emptyList(),
            wifiRssiDbm = null,
            wifiLinkSpeedMbps = null,
            wifiFrequencyMhz = null,
            proxyConfigured = false,
            privateDnsActive = null
        )
    }
}

data class NetworkEndpointCheck(
    val name: String,
    val success: Boolean,
    val latencyMillis: Long?,
    val responseCode: Int?,
    val detail: String? = null
)

data class NetworkConnectivityReport(
    val dnsResolved: Boolean,
    val dnsLatencyMillis: Long?,
    val resolvedAddressCount: Int,
    val endpoints: List<NetworkEndpointCheck>
)

data class SpeedTestProgress(
    val stage: String,
    val fraction: Float,
    val currentMbps: Double,
    val transferredBytes: Long
)

data class NetworkStabilityProgress(
    val completedSamples: Int,
    val totalSamples: Int,
    val currentLatencyMillis: Double?,
    val fraction: Float
)

data class NetworkStabilityResult(
    val serverName: String,
    val minimumLatencyMillis: Double,
    val averageLatencyMillis: Double,
    val maximumLatencyMillis: Double,
    val jitterMillis: Double,
    val requestLossPercent: Double,
    val successfulSamples: Int,
    val totalSamples: Int,
    val durationMillis: Long
)

data class SpeedTestResult(
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMillis: Double,
    val jitterMillis: Double,
    val packetLossPercent: Double,
    val serverName: String,
    val serverSponsor: String?,
    val serverHost: String,
    val durationMillis: Long,
    val transferredBytes: Long,
    val downloadDataLimitReached: Boolean,
    val uploadDataLimitReached: Boolean,
    val completedAtEpochMillis: Long
)

private data class SpeedTestServer(
    val name: String,
    val baseUrl: String,
    val downloadPath: String,
    val uploadPath: String,
    val pingPath: String,
    val sponsor: String?
)

class NetworkDiagnosticsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun snapshot(): NetworkSnapshot {
        val network = connectivityManager.activeNetwork ?: return NetworkSnapshot.disconnected()
        val capabilities = connectivityManager.getNetworkCapabilities(network)
            ?: return NetworkSnapshot.disconnected()
        val properties: LinkProperties? = connectivityManager.getLinkProperties(network)
        val wifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            capabilities.transportInfo as? WifiInfo
        } else null

        val transport = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
            else -> "Other"
        }

        return NetworkSnapshot(
            connected = true,
            transport = transport,
            hasInternetCapability = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
            validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            captivePortal = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL),
            metered = !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            roaming = !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING),
            vpnActive = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            downstreamEstimateKbps = capabilities.linkDownstreamBandwidthKbps.takeIf { it > 0 },
            upstreamEstimateKbps = capabilities.linkUpstreamBandwidthKbps.takeIf { it > 0 },
            interfaceName = properties?.interfaceName,
            dnsServers = properties?.dnsServers.orEmpty().mapNotNull { it.hostAddress },
            localAddresses = properties?.linkAddresses.orEmpty().mapNotNull { it.address.hostAddress },
            wifiRssiDbm = wifiInfo?.rssi?.takeIf { it > -127 },
            wifiLinkSpeedMbps = wifiInfo?.linkSpeed?.takeIf { it > 0 },
            wifiFrequencyMhz = wifiInfo?.frequency?.takeIf { it > 0 },
            proxyConfigured = properties?.httpProxy != null,
            privateDnsActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                properties?.isPrivateDnsActive
            } else null
        )
    }

    suspend fun runConnectivityChecks(): NetworkConnectivityReport = withContext(Dispatchers.IO) {
        val dnsStart = System.nanoTime()
        var resolvedCount = 0
        val dnsLatency = try {
            coroutineContext.ensureActive()
            resolvedCount = InetAddress.getAllByName("one.one.one.one").size
            ((System.nanoTime() - dnsStart) / 1_000_000L).coerceAtLeast(0L)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

        val endpoints = listOf(
            "Cloudflare" to "https://cp.cloudflare.com/generate_204",
            "Google" to "https://connectivitycheck.gstatic.com/generate_204"
        ).map { (name, endpoint) ->
            coroutineContext.ensureActive()
            checkEndpoint(name, endpoint)
        }

        NetworkConnectivityReport(
            dnsResolved = dnsLatency != null,
            dnsLatencyMillis = dnsLatency,
            resolvedAddressCount = resolvedCount,
            endpoints = endpoints
        )
    }

    private fun checkEndpoint(name: String, endpoint: String): NetworkEndpointCheck {
        var connection: HttpURLConnection? = null
        val start = System.nanoTime()
        return try {
            connection = URL(endpoint).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 3_500
            connection.readTimeout = 3_500
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Cache-Control", "no-cache")
            val code = connection.responseCode
            NetworkEndpointCheck(
                name = name,
                success = code in 200..299,
                latencyMillis = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(0L),
                responseCode = code
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            NetworkEndpointCheck(
                name = name,
                success = false,
                latencyMillis = null,
                responseCode = null,
                detail = failure.javaClass.simpleName
            )
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun runStabilityTest(
        onProgress: (NetworkStabilityProgress) -> Unit
    ): NetworkStabilityResult = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        val servers = loadServers()
        if (servers.isEmpty()) throw IOException("No secure stability-test servers are currently available.")
        val selected = selectServer(servers)
            ?: throw IOException("No stability-test server responded.")

        val samples = mutableListOf<Double?>()
        repeat(STABILITY_SAMPLE_COUNT) { index ->
            coroutineContext.ensureActive()
            val latency = measurePing(selected)
            samples += latency
            onProgress(
                NetworkStabilityProgress(
                    completedSamples = index + 1,
                    totalSamples = STABILITY_SAMPLE_COUNT,
                    currentLatencyMillis = latency,
                    fraction = (index + 1).toFloat() / STABILITY_SAMPLE_COUNT
                )
            )
            if (index < STABILITY_SAMPLE_COUNT - 1) delay(STABILITY_INTERVAL_MILLIS)
        }

        val successful = samples.filterNotNull()
        if (successful.isEmpty()) throw IOException("No successful latency samples were received.")
        NetworkStabilityResult(
            serverName = selected.name,
            minimumLatencyMillis = successful.minOrNull() ?: 0.0,
            averageLatencyMillis = successful.average(),
            maximumLatencyMillis = successful.maxOrNull() ?: 0.0,
            jitterMillis = NetworkSpeedTestMath.jitterMillis(successful),
            requestLossPercent = NetworkSpeedTestMath.packetLossPercent(samples.size, successful.size),
            successfulSamples = successful.size,
            totalSamples = samples.size,
            durationMillis = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
        )
    }

    suspend fun runSpeedTest(
        onProgress: (SpeedTestProgress) -> Unit
    ): SpeedTestResult = withContext(Dispatchers.IO) {
        val startedAt = System.nanoTime()
        val servers = loadServers()
        if (servers.isEmpty()) throw IOException("No secure speed-test servers are currently available.")

        onProgress(SpeedTestProgress("server", 0f, 0.0, 0L))
        val selected = selectServer(servers)
            ?: throw IOException("No speed-test server responded.")

        val pingSamples = mutableListOf<Double>()
        var sent = 0
        repeat(PING_SAMPLE_COUNT) {
            coroutineContext.ensureActive()
            sent++
            measurePing(selected)?.let(pingSamples::add)
            onProgress(
                SpeedTestProgress(
                    stage = "ping",
                    fraction = (it + 1).toFloat() / PING_SAMPLE_COUNT,
                    currentMbps = 0.0,
                    transferredBytes = 0L
                )
            )
        }
        if (pingSamples.isEmpty()) throw IOException("The selected speed-test server stopped responding.")
        val ping = NetworkSpeedTestMath.median(pingSamples) ?: 0.0
        val jitter = NetworkSpeedTestMath.jitterMillis(pingSamples)
        val packetLoss = NetworkSpeedTestMath.packetLossPercent(sent, pingSamples.size)

        val downloadStarted = System.nanoTime()
        val downloadBytes = transferDownload(selected) { bytes, fraction ->
            val elapsed = ((System.nanoTime() - downloadStarted) / 1_000_000L).coerceAtLeast(1L)
            onProgress(
                SpeedTestProgress(
                    stage = "download",
                    fraction = fraction,
                    currentMbps = NetworkSpeedTestMath.megabitsPerSecond(bytes, elapsed),
                    transferredBytes = bytes
                )
            )
        }
        val downloadDuration = ((System.nanoTime() - downloadStarted) / 1_000_000L).coerceAtLeast(1L)
        if (downloadBytes <= 0L) throw IOException("The download test transferred no data.")
        val downloadMbps = NetworkSpeedTestMath.megabitsPerSecond(downloadBytes, downloadDuration)

        val uploadStarted = System.nanoTime()
        val uploadBytes = transferUpload(selected) { bytes, fraction ->
            val elapsed = ((System.nanoTime() - uploadStarted) / 1_000_000L).coerceAtLeast(1L)
            onProgress(
                SpeedTestProgress(
                    stage = "upload",
                    fraction = fraction,
                    currentMbps = NetworkSpeedTestMath.megabitsPerSecond(bytes, elapsed),
                    transferredBytes = bytes
                )
            )
        }
        val uploadDuration = ((System.nanoTime() - uploadStarted) / 1_000_000L).coerceAtLeast(1L)
        if (uploadBytes <= 0L) throw IOException("The upload test transferred no data.")
        val uploadMbps = NetworkSpeedTestMath.megabitsPerSecond(uploadBytes, uploadDuration)

        val totalDuration = ((System.nanoTime() - startedAt) / 1_000_000L).coerceAtLeast(1L)
        onProgress(SpeedTestProgress("complete", 1f, 0.0, downloadBytes + uploadBytes))
        SpeedTestResult(
            downloadMbps = downloadMbps,
            uploadMbps = uploadMbps,
            pingMillis = ping,
            jitterMillis = jitter,
            packetLossPercent = packetLoss,
            serverName = selected.name,
            serverSponsor = selected.sponsor,
            serverHost = URI(selected.baseUrl).host.orEmpty(),
            durationMillis = totalDuration,
            transferredBytes = downloadBytes + uploadBytes,
            downloadDataLimitReached = downloadBytes >= MAX_DOWNLOAD_BYTES,
            uploadDataLimitReached = uploadBytes >= MAX_UPLOAD_BYTES,
            completedAtEpochMillis = System.currentTimeMillis()
        )
    }

    private suspend fun loadServers(): List<SpeedTestServer> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = URL(SERVER_LIST_URL).openConnection() as HttpURLConnection
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.setRequestProperty("Accept", "application/json")
            val body = readLimitedUtf8(connection.inputStream, MAX_SERVER_DIRECTORY_BYTES)
            val json = JSONArray(body)
            buildList {
                for (index in 0 until json.length()) {
                    val item = json.optJSONObject(index) ?: continue
                    val base = item.optString("server").trim().trimEnd('/')
                    val uri = runCatching { URI(base) }.getOrNull() ?: continue
                    if (uri.scheme != "https" || uri.host.isNullOrBlank() || uri.userInfo != null) continue
                    val download = safeRelativePath(item.optString("dlURL")) ?: continue
                    val upload = safeRelativePath(item.optString("ulURL")) ?: continue
                    val ping = safeRelativePath(item.optString("pingURL")) ?: continue
                    add(
                        SpeedTestServer(
                            name = item.optString("name").ifBlank { uri.host },
                            baseUrl = base,
                            downloadPath = download,
                            uploadPath = upload,
                            pingPath = ping,
                            sponsor = item.optString("sponsorName").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }.take(MAX_SERVER_CANDIDATES)
        } finally {
            connection?.disconnect()
        }
    }

    private fun safeRelativePath(value: String): String? {
        val path = value.trim()
        if (path.isBlank() || path.startsWith("/") || path.contains("..") || path.contains("://")) return null
        return path
    }

    private suspend fun selectServer(servers: List<SpeedTestServer>): SpeedTestServer? =
        coroutineScope {
            val selectionSlots = Semaphore(SERVER_SELECTION_CONCURRENCY)
            servers.map { server ->
                async(Dispatchers.IO) {
                    selectionSlots.withPermit {
                        val samples = mutableListOf<Double>()
                        repeat(SERVER_SELECTION_PINGS) {
                            coroutineContext.ensureActive()
                            measurePing(server)?.let(samples::add)
                        }
                        server to NetworkSpeedTestMath.median(samples)
                    }
                }
            }.awaitAll()
                .filter { it.second != null }
                .minByOrNull { it.second!! }
                ?.first
        }

    private fun measurePing(server: SpeedTestServer): Double? {
        var connection: HttpURLConnection? = null
        val start = System.nanoTime()
        return try {
            connection = URL(
                endpoint(server, server.pingPath) + "?x=" + System.nanoTime()
            ).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 2_500
            connection.readTimeout = 2_500
            connection.setRequestProperty("Cache-Control", "no-cache, no-store")
            connection.setRequestProperty("Connection", "keep-alive")
            val code = connection.responseCode
            if (code !in 200..299) {
                connection.errorStream?.use { readLimitedBytes(it, MAX_PING_RESPONSE_BYTES) }
                null
            } else {
                connection.inputStream.use { readLimitedBytes(it, MAX_PING_RESPONSE_BYTES) }
                ((System.nanoTime() - start) / 1_000_000.0).coerceAtLeast(0.0)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun transferDownload(
        server: SpeedTestServer,
        onProgress: (Long, Float) -> Unit
    ): Long = coroutineScope {
        val started = System.nanoTime()
        val transferred = AtomicLong(0L)
        val reserved = AtomicLong(0L)
        val lock = Any()
        var lastProgressAtNanos = 0L
        (0 until TRANSFER_STREAMS).map {
            async(Dispatchers.IO) {
                while (coroutineContext.isActive &&
                    elapsedMillis(started) < TRANSFER_DURATION_MILLIS &&
                    reserved.get() < MAX_DOWNLOAD_BYTES
                ) {
                    var connection: HttpURLConnection? = null
                    try {
                        val url = endpoint(server, server.downloadPath) +
                            "?ckSize=16&x=" + System.nanoTime()
                        connection = URL(url).openConnection() as HttpURLConnection
                        connection.connectTimeout = 5_000
                        connection.readTimeout = 5_000
                        connection.setRequestProperty("Accept-Encoding", "identity")
                        connection.setRequestProperty("Cache-Control", "no-cache, no-store")
                        connection.inputStream.use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (coroutineContext.isActive && elapsedMillis(started) < TRANSFER_DURATION_MILLIS) {
                                val allowance = reserveTransferChunk(reserved, MAX_DOWNLOAD_BYTES, buffer.size)
                                if (allowance <= 0) break
                                val count = try {
                                    input.read(buffer, 0, allowance)
                                } catch (cancelled: CancellationException) {
                                    // The reservation is intentionally retained: a failed read may have
                                    // consumed an unknown partial amount from the socket.
                                    throw cancelled
                                } catch (failure: Exception) {
                                    // Retain the reservation on an indeterminate partial read so other
                                    // streams cannot push the aggregate transfer over its hard ceiling.
                                    throw failure
                                }
                                if (count <= 0) {
                                    reserved.addAndGet(-allowance.toLong())
                                    if (count < 0) break else continue
                                }
                                reserved.addAndGet(-(allowance - count).toLong())
                                val total = transferred.addAndGet(count.toLong())
                                synchronized(lock) {
                                    val now = System.nanoTime()
                                    if (now - lastProgressAtNanos >= 200_000_000L || total >= MAX_DOWNLOAD_BYTES) {
                                        lastProgressAtNanos = now
                                        onProgress(total.coerceAtMost(MAX_DOWNLOAD_BYTES), (elapsedMillis(started).toFloat() / TRANSFER_DURATION_MILLIS).coerceIn(0f, 1f))
                                    }
                                }
                            }
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        break
                    } finally {
                        connection?.disconnect()
                    }
                }
            }
        }.awaitAll()
        transferred.get().coerceAtMost(MAX_DOWNLOAD_BYTES)
    }

    private suspend fun transferUpload(
        server: SpeedTestServer,
        onProgress: (Long, Float) -> Unit
    ): Long = coroutineScope {
        val started = System.nanoTime()
        val transferred = AtomicLong(0L)
        val reserved = AtomicLong(0L)
        val lock = Any()
        val payload = ByteArray(UPLOAD_CHUNK_BYTES) { index -> (index * 31).toByte() }
        (0 until TRANSFER_STREAMS).map {
            async(Dispatchers.IO) {
                while (coroutineContext.isActive &&
                    elapsedMillis(started) < TRANSFER_DURATION_MILLIS &&
                    reserved.get() < MAX_UPLOAD_BYTES
                ) {
                    val chunkBytes = reserveTransferChunk(reserved, MAX_UPLOAD_BYTES, payload.size)
                    if (chunkBytes <= 0) break
                    var bodyWriteStarted = false
                    var connection: HttpURLConnection? = null
                    try {
                        connection = URL(endpoint(server, server.uploadPath) + "?x=" + System.nanoTime())
                            .openConnection() as HttpURLConnection
                        connection.requestMethod = "POST"
                        connection.doOutput = true
                        connection.connectTimeout = 5_000
                        connection.readTimeout = 5_000
                        connection.setFixedLengthStreamingMode(chunkBytes)
                        connection.setRequestProperty("Content-Type", "application/octet-stream")
                        connection.setRequestProperty("Cache-Control", "no-cache, no-store")
                        connection.outputStream.use {
                            bodyWriteStarted = true
                            it.write(payload, 0, chunkBytes)
                        }
                        val total = transferred.addAndGet(chunkBytes.toLong())
                        val code = connection.responseCode
                        if (code !in 200..299) throw IOException("Upload endpoint returned HTTP $code")
                        synchronized(lock) {
                            onProgress(total.coerceAtMost(MAX_UPLOAD_BYTES), (elapsedMillis(started).toFloat() / TRANSFER_DURATION_MILLIS).coerceIn(0f, 1f))
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        break
                    } finally {
                        if (!bodyWriteStarted) reserved.addAndGet(-chunkBytes.toLong())
                        connection?.disconnect()
                    }
                }
            }
        }.awaitAll()
        transferred.get().coerceAtMost(MAX_UPLOAD_BYTES)
    }

    private fun reserveTransferChunk(reserved: AtomicLong, maximum: Long, chunkSize: Int): Int {
        while (true) {
            val current = reserved.get()
            val grant = NetworkSpeedTestMath.nextTransferChunkBytes(current, maximum, chunkSize)
            if (grant <= 0) return 0
            if (reserved.compareAndSet(current, current + grant)) return grant
        }
    }

    private fun endpoint(server: SpeedTestServer, path: String): String =
        server.baseUrl.trimEnd('/') + "/" + path.trimStart('/')

    private fun elapsedMillis(startedNanos: Long): Long =
        ((System.nanoTime() - startedNanos) / 1_000_000L).coerceAtLeast(0L)

    companion object {
        private const val SERVER_LIST_URL = "https://librespeed.org/backend-servers/servers.php"
        private const val MAX_SERVER_CANDIDATES = 12
        private const val SERVER_SELECTION_CONCURRENCY = 4
        private const val SERVER_SELECTION_PINGS = 3
        private const val MAX_SERVER_DIRECTORY_BYTES = 256 * 1024
        private const val MAX_PING_RESPONSE_BYTES = 8 * 1024
        private const val PING_SAMPLE_COUNT = 10
        private const val STABILITY_SAMPLE_COUNT = 20
        private const val STABILITY_INTERVAL_MILLIS = 1_000L
        private const val TRANSFER_STREAMS = 4
        private const val TRANSFER_DURATION_MILLIS = 8_000L
        private const val MAX_DOWNLOAD_BYTES = 128L * 1024L * 1024L
        private const val MAX_UPLOAD_BYTES = 64L * 1024L * 1024L
        private const val UPLOAD_CHUNK_BYTES = 2 * 1024 * 1024
    }
}
