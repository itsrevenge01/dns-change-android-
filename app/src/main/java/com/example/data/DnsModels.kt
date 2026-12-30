package com.example.data

enum class DnsMode(val systemValue: String, val label: String, val shortLabel: String) {
  OFF("off", "Desactivado", "Off"),
  OPPORTUNISTIC("opportunistic", "Automático", "Auto"),
  HOSTNAME("hostname", "Privado", "Privado");

  companion object {
    fun fromSystemValue(value: String?): DnsMode =
      when (value?.lowercase()) {
        "off" -> OFF
        "hostname" -> HOSTNAME
        "opportunistic" -> OPPORTUNISTIC
        else -> OPPORTUNISTIC
      }
  }
}

enum class DnsCategory(val label: String) {
  SPEED("Velocidad"),
  ADBLOCK("Bloqueo Ads"),
  PRIVACY("Privacidad"),
  SECURITY("Seguridad"),
  CUSTOM("Propio"),
}

enum class WidgetStyle(val id: String, val label: String) {
  OBSIDIAN("obsidian", "Obsidiana"),
  EMERALD("emerald", "Esmeralda"),
  LIGHT("light", "Claro"),
  GLASS("glass", "Cristal");

  companion object {
    fun fromId(id: String?): WidgetStyle = entries.firstOrNull { it.id == id } ?: OBSIDIAN
  }
}

data class DnsProvider(
  val id: String,
  val name: String,
  val hostname: String,
  val description: String,
  val category: DnsCategory,
  val isCustom: Boolean = false,
  val latencyMs: Int? = null,
  val latencyFailed: Boolean = false,
)

data class NetworkSnapshot(
  val transportLabel: String = "Sin conexión",
  val isConnected: Boolean = false,
  val systemMode: DnsMode = DnsMode.OPPORTUNISTIC,
  val systemPrivateDnsHost: String? = null,
  val isPrivateDnsActiveOnLink: Boolean = false,
  val linkPrivateDnsServer: String? = null,
  val linkDnsServers: List<String> = emptyList(),
  val hasDirectWritePermission: Boolean = false,
)

data class DnsLogEntry(
  val id: Long,
  val timestampMs: Long,
  val mode: DnsMode,
  val providerLabel: String,
  val source: String,
  val appliedDirectly: Boolean,
)

sealed class ToggleResult {
  data class Applied(val mode: DnsMode, val hostname: String?) : ToggleResult()

  data class NeedsManualSettings(val mode: DnsMode, val hostname: String?) : ToggleResult()

  data class Error(val message: String) : ToggleResult()
}

object DefaultDnsProviders {
  val builtIn: List<DnsProvider> =
    listOf(
      DnsProvider(
        id = "adguard",
        name = "AdGuard DNS",
        hostname = "dns.adguard-dns.com",
        description = "Bloquea anuncios, rastreadores y dominios maliciosos.",
        category = DnsCategory.ADBLOCK,
      ),
      DnsProvider(
        id = "cloudflare",
        name = "Cloudflare",
        hostname = "1dot1dot1dot1.cloudflare-dns.com",
        description = "Resolución ultrarrápida con enfoque en privacidad.",
        category = DnsCategory.SPEED,
      ),
      DnsProvider(
        id = "quad9",
        name = "Quad9",
        hostname = "dns.quad9.net",
        description = "Filtra malware y phishing usando inteligencia de amenazas.",
        category = DnsCategory.SECURITY,
      ),
      DnsProvider(
        id = "google",
        name = "Google DNS",
        hostname = "dns.google",
        description = "Red global de baja latencia y alta disponibilidad.",
        category = DnsCategory.SPEED,
      ),
      DnsProvider(
        id = "controld",
        name = "Control D",
        hostname = "p2.freedns.controld.com",
        description = "Bloquea anuncios y rastreadores sin registro de cuenta.",
        category = DnsCategory.ADBLOCK,
      ),
      DnsProvider(
        id = "mullvad",
        name = "Mullvad DNS",
        hostname = "dns.mullvad.net",
        description = "Sin registros y operado por defensores de la privacidad.",
        category = DnsCategory.PRIVACY,
      ),
    )
}
