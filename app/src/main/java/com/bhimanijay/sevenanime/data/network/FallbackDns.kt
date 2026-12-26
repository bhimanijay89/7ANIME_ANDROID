package com.bhimanijay.sevenanime.data.network

import android.util.Log
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Resilient OkHttp [Dns] implementation.
 *
 * Tries standard system DNS lookup first. If an [UnknownHostException] or resolution error
 * occurs (common on certain Android emulators/mobile network configs), it uses a secure fallback
 * DNS-over-HTTPS lookup (e.g. Google/Cloudflare DoH) to resolve IP addresses for the hostname.
 *
 * CRITICAL: The resolved IP addresses are returned associated with the original hostname so that
 * standard TLS SNI, hostname verification, and certificate validation remain 100% intact.
 */
object FallbackDns : Dns {

    private const val TAG = "FallbackDns"

    // Lightweight client dedicated to DoH fallback queries
    private val dohClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    override fun lookup(hostname: String): List<InetAddress> {
        // 1. Primary: System DNS
        try {
            val systemAddresses = Dns.SYSTEM.lookup(hostname)
            if (systemAddresses.isNotEmpty()) {
                return systemAddresses
            }
        } catch (e: Exception) {
            Log.w(TAG, "System DNS lookup failed for $hostname: ${e.message}. Attempting DoH fallback...")
        }

        // 2. Fallback: Secure DNS-over-HTTPS lookup
        try {
            val resolvedIps = resolveViaDoH(hostname)
            if (resolvedIps.isNotEmpty()) {
                val inetAddresses = resolvedIps.mapNotNull { ipStr ->
                    try {
                        InetAddress.getByAddress(hostname, InetAddress.getByName(ipStr).address)
                    } catch (e: Exception) {
                        null
                    }
                }
                if (inetAddresses.isNotEmpty()) {
                    Log.i(TAG, "DoH resolved $hostname -> ${inetAddresses.map { it.hostAddress }}")
                    return inetAddresses
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "DoH fallback resolution failed for $hostname", e)
        }

        throw UnknownHostException("Unable to resolve host \"$hostname\": System DNS and DoH fallback both failed.")
    }

    private fun resolveViaDoH(hostname: String): List<String> {
        val dohUrl = "https://dns.google/resolve?name=$hostname&type=A"
        val request = Request.Builder()
            .url(dohUrl)
            .header("Accept", "application/dns-json")
            .build()

        dohClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val bodyString = response.body?.string() ?: return emptyList()
            val json = JSONObject(bodyString)
            val answerArray = json.optJSONArray("Answer") ?: return emptyList()

            val ips = mutableListOf<String>()
            for (i in 0 until answerArray.length()) {
                val item = answerArray.getJSONObject(i)
                val data = item.optString("data")
                if (data.isNotBlank()) {
                    ips.add(data)
                }
            }
            return ips
        }
    }
}
