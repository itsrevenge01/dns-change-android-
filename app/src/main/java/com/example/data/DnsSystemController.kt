package com.example.data

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Interacts with real Android network state, Global Private DNS settings, clipboard, and
 * DNS-over-TLS (port 853) latency probes.
 */
class DnsSystemController(private val context: Context) {

  companion object {
    const val KEY_PRIVATE_DNS_MODE = "private_dns_mode"
    const val KEY_PRIVATE_DNS_SPECIFIER = "private_dns_specifier"
    private const val DOT_PORT = 853
    private const val PROBE_TIMEOUT_MS = 2800
  }

  fun hasWriteSecureSettings(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_SECURE_SETTINGS) ==
      PackageManager.PERMISSION_GRANTED

  fun readNetworkSnapshot(): NetworkSnapshot {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val activeNetwork = cm?.activeNetwork
    val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
    val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

    val isConnected =
      caps != null &&
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)

    val transportLabel =
      when {
        caps == null -> "Sin conexión"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Datos móviles"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
        else -> "Red activa"
      }

    val rawMode =
      runCatching { Settings.Global.getString(context.contentResolver, KEY_PRIVATE_DNS_MODE) }
        .getOrNull()
    val rawSpecifier =
      runCatching { Settings.Global.getString(context.contentResolver, KEY_PRIVATE_DNS_SPECIFIER) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }

    val isPrivateDnsActive =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        linkProps?.isPrivateDnsActive ?: false
      } else {
        false
      }

    val linkPrivateHost =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        linkProps?.privateDnsServerName?.takeIf { it.isNotBlank() }
      } else {
        null
      }

    val dnsServers =
      linkProps?.dnsServers?.mapNotNull { it.hostAddress }?.distinct() ?: emptyList()

    val resolvedMode =
      when {
        rawMode != null -> DnsMode.fromSystemValue(rawMode)
        isPrivateDnsActive && !linkPrivateHost.isNullOrBlank() -> DnsMode.HOSTNAME
        isPrivateDnsActive -> DnsMode.OPPORTUNISTIC
        else -> DnsMode.OPPORTUNISTIC
      }

    return NetworkSnapshot(
      transportLabel = transportLabel,
      isConnected = isConnected,
      systemMode = resolvedMode,
      systemPrivateDnsHost = rawSpecifier ?: linkPrivateHost,
      isPrivateDnsActiveOnLink = isPrivateDnsActive,
      linkPrivateDnsServer = linkPrivateHost,
      linkDnsServers = dnsServers,
      hasDirectWritePermission = hasWriteSecureSettings(),
    )
  }

  fun applySystemDnsMode(mode: DnsMode, hostname: String?): ToggleResult {
    val cleanHost = hostname?.trim()?.takeIf { it.isNotBlank() }
    if (!hasWriteSecureSettings()) {
      return ToggleResult.NeedsManualSettings(mode = mode, hostname = cleanHost)
    }

    return try {
      val resolver = context.contentResolver
      when (mode) {
        DnsMode.OFF -> {
          Settings.Global.putString(resolver, KEY_PRIVATE_DNS_MODE, DnsMode.OFF.systemValue)
        }
        DnsMode.OPPORTUNISTIC -> {
          Settings.Global.putString(
            resolver,
            KEY_PRIVATE_DNS_MODE,
            DnsMode.OPPORTUNISTIC.systemValue,
          )
        }
        DnsMode.HOSTNAME -> {
          if (cleanHost == null) {
            return ToggleResult.Error("Selecciona un proveedor DNS válido primero.")
          }
          Settings.Global.putString(resolver, KEY_PRIVATE_DNS_SPECIFIER, cleanHost)
          Settings.Global.putString(resolver, KEY_PRIVATE_DNS_MODE, DnsMode.HOSTNAME.systemValue)
        }
      }
      ToggleResult.Applied(mode = mode, hostname = cleanHost)
    } catch (e: SecurityException) {
      ToggleResult.NeedsManualSettings(mode = mode, hostname = cleanHost)
    } catch (e: Exception) {
      ToggleResult.Error(e.localizedMessage ?: "No se pudo actualizar DNS privado.")
    }
  }

  fun copyToClipboard(label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
  }

  fun buildAdbGrantCommand(): String =
    "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"

  fun openPrivateDnsSettings(newTask: Boolean = false): Boolean {
    val candidates =
      listOf(
        Intent("android.settings.PRIVATE_DNS_SETTINGS"),
        Intent(Settings.ACTION_WIRELESS_SETTINGS),
        Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
      )

    for (intent in candidates) {
      if (newTask) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (intent.resolveActivity(context.packageManager) != null) {
        return runCatching {
          context.startActivity(intent)
          true
        }.getOrDefault(false)
      }
    }
    return false
  }

  /**
   * Measures real TCP reachability latency to a DNS-over-TLS hostname on port 853.
   * Returns elapsed milliseconds, or null if unreachable.
   */
  suspend fun probeDotLatencyMs(hostname: String): Int? =
    withContext(Dispatchers.IO) {
      val cleanHost = hostname.trim()
      if (cleanHost.isEmpty()) return@withContext null
      val startNanos = System.nanoTime()
      runCatching {
        Socket().use { socket ->
          socket.connect(InetSocketAddress(cleanHost, DOT_PORT), PROBE_TIMEOUT_MS)
        }
        ((System.nanoTime() - startNanos) / 1_000_000L).toInt().coerceAtLeast(1)
      }.getOrNull()
    }
}
