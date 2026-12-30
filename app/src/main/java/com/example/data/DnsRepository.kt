package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single source of truth shared safely across Compose UI, AppWidgetProviders, and Quick Settings
 * TileService. Backed by SharedPreferences for fast synchronous IPC reads inside widgets.
 */
class DnsRepository(
  private val context: Context,
  val systemController: DnsSystemController = DnsSystemController(context),
) {
  companion object {
    private const val PREFS_NAME = "pulso_dns_prefs"
    private const val KEY_SELECTED_PROVIDER_ID = "selected_provider_id"
    private const val KEY_DESIRED_MODE = "desired_mode"
    private const val KEY_WIDGET_STYLE = "widget_style"
    private const val KEY_CUSTOM_PROVIDERS = "custom_providers_json"
    private const val KEY_LOGS = "activity_logs_json"
    private const val KEY_LAST_LATENCY_MS = "last_latency_ms"
    private const val MAX_LOGS = 20

    fun isValidHostname(input: String): Boolean {
      val host = input.trim().lowercase()
      if (host.length !in 4..253 || host.contains(" ") || host.contains("://")) return false
      val labelRegex = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+$")
      return labelRegex.matches(host)
    }
  }

  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _customProviders = MutableStateFlow(loadCustomProviders())
  val customProviders: StateFlow<List<DnsProvider>> = _customProviders.asStateFlow()

  private val _selectedProviderId = MutableStateFlow(loadSelectedProviderId())
  val selectedProviderId: StateFlow<String> = _selectedProviderId.asStateFlow()

  private val _widgetStyle = MutableStateFlow(loadWidgetStyle())
  val widgetStyle: StateFlow<WidgetStyle> = _widgetStyle.asStateFlow()

  private val _logs = MutableStateFlow(loadLogs())
  val logs: StateFlow<List<DnsLogEntry>> = _logs.asStateFlow()

  private val _networkSnapshot = MutableStateFlow(systemController.readNetworkSnapshot())
  val networkSnapshot: StateFlow<NetworkSnapshot> = _networkSnapshot.asStateFlow()

  private val _lastLatencyMs = MutableStateFlow(prefs.getInt(KEY_LAST_LATENCY_MS, -1).takeIf { it > 0 })
  val lastLatencyMs: StateFlow<Int?> = _lastLatencyMs.asStateFlow()

  private val prefListener =
    SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
      when (key) {
        KEY_SELECTED_PROVIDER_ID -> _selectedProviderId.value = loadSelectedProviderId()
        KEY_WIDGET_STYLE -> _widgetStyle.value = loadWidgetStyle()
        KEY_CUSTOM_PROVIDERS -> _customProviders.value = loadCustomProviders()
        KEY_LOGS -> _logs.value = loadLogs()
        KEY_LAST_LATENCY_MS ->
          _lastLatencyMs.value = prefs.getInt(KEY_LAST_LATENCY_MS, -1).takeIf { it > 0 }
      }
    }

  init {
    prefs.registerOnSharedPreferenceChangeListener(prefListener)
  }

  fun allProviders(): List<DnsProvider> = _customProviders.value + DefaultDnsProviders.builtIn

  fun getSelectedProvider(): DnsProvider {
    val all = allProviders()
    val currentId = loadSelectedProviderId()
    return all.firstOrNull { it.id == currentId } ?: DefaultDnsProviders.builtIn.first()
  }

  fun getWidgetStyle(): WidgetStyle = loadWidgetStyle()

  /**
   * Returns the effective displayed DNS mode.
   * When direct permission is active, Android's actual system setting is authoritative.
   * Otherwise we show the real system setting if readable, falling back to user's last choice.
   */
  fun getEffectiveMode(): DnsMode {
    val snapshot = systemController.readNetworkSnapshot()
    return if (snapshot.hasDirectWritePermission) {
      snapshot.systemMode
    } else {
      val stored = prefs.getString(KEY_DESIRED_MODE, null)
      if (stored != null) DnsMode.fromSystemValue(stored) else snapshot.systemMode
    }
  }

  fun refreshSystemState(): NetworkSnapshot {
    val snapshot = systemController.readNetworkSnapshot()
    _networkSnapshot.value = snapshot
    if (snapshot.hasDirectWritePermission) {
      prefs.edit().putString(KEY_DESIRED_MODE, snapshot.systemMode.systemValue).apply()
    }
    return snapshot
  }

  fun selectProvider(providerId: String): DnsProvider {
    prefs.edit().putString(KEY_SELECTED_PROVIDER_ID, providerId).apply()
    _selectedProviderId.value = providerId
    return getSelectedProvider()
  }

  fun setWidgetStyle(style: WidgetStyle) {
    prefs.edit().putString(KEY_WIDGET_STYLE, style.id).apply()
    _widgetStyle.value = style
  }

  fun saveLastLatency(latencyMs: Int?) {
    prefs.edit().putInt(KEY_LAST_LATENCY_MS, latencyMs ?: -1).apply()
    _lastLatencyMs.value = latencyMs
  }

  fun addCustomProvider(name: String, hostname: String, description: String): DnsProvider {
    val cleanHost = hostname.trim().lowercase()
    val cleanName = name.trim()
    val cleanDesc = description.trim().ifEmpty { "Servidor DNS-over-TLS personalizado." }
    val provider =
      DnsProvider(
        id = "custom_${System.currentTimeMillis()}",
        name = cleanName,
        hostname = cleanHost,
        description = cleanDesc,
        category = DnsCategory.CUSTOM,
        isCustom = true,
      )
    val updated = listOf(provider) + loadCustomProviders()
    persistCustomProviders(updated)
    selectProvider(provider.id)
    return provider
  }

  fun updateCustomProvider(id: String, name: String, hostname: String, description: String) {
    val cleanHost = hostname.trim().lowercase()
    val cleanName = name.trim()
    val cleanDesc = description.trim().ifEmpty { "Servidor DNS-over-TLS personalizado." }
    val updated =
      loadCustomProviders().map { item ->
        if (item.id == id) item.copy(name = cleanName, hostname = cleanHost, description = cleanDesc)
        else item
      }
    persistCustomProviders(updated)
  }

  fun deleteCustomProvider(id: String) {
    val updated = loadCustomProviders().filterNot { it.id == id }
    persistCustomProviders(updated)
    if (loadSelectedProviderId() == id) {
      selectProvider(DefaultDnsProviders.builtIn.first().id)
    }
  }

  fun setDnsMode(targetMode: DnsMode, source: String): ToggleResult {
    val provider = getSelectedProvider()
    val result = systemController.applySystemDnsMode(targetMode, provider.hostname)
    when (result) {
      is ToggleResult.Applied -> {
        prefs.edit().putString(KEY_DESIRED_MODE, targetMode.systemValue).apply()
        appendLog(
          mode = targetMode,
          providerLabel = if (targetMode == DnsMode.HOSTNAME) provider.name else targetMode.label,
          source = source,
          appliedDirectly = true,
        )
      }
      is ToggleResult.NeedsManualSettings -> {
        // Save preferred toggle state for quick preview consistency & copy host to clipboard
        if (targetMode == DnsMode.HOSTNAME) {
          systemController.copyToClipboard("DNS Hostname", provider.hostname)
        }
        prefs.edit().putString(KEY_DESIRED_MODE, targetMode.systemValue).apply()
        appendLog(
          mode = targetMode,
          providerLabel = if (targetMode == DnsMode.HOSTNAME) provider.name else targetMode.label,
          source = source,
          appliedDirectly = false,
        )
      }
      is ToggleResult.Error -> Unit
    }
    refreshSystemState()
    return result
  }

  /**
   * Primary binary toggle used by widgets and main button:
   * OFF or AUTO -> HOSTNAME (active private DNS)
   * HOSTNAME -> OFF
   */
  fun togglePrimary(source: String): ToggleResult {
    val current = getEffectiveMode()
    val next = if (current == DnsMode.HOSTNAME) DnsMode.OFF else DnsMode.HOSTNAME
    return setDnsMode(next, source)
  }

  /**
   * Cycles through OFF -> AUTO -> HOSTNAME -> OFF (used by Quick Settings Tile optional cycle).
   */
  fun cycleMode(source: String): ToggleResult {
    val next =
      when (getEffectiveMode()) {
        DnsMode.OFF -> DnsMode.OPPORTUNISTIC
        DnsMode.OPPORTUNISTIC -> DnsMode.HOSTNAME
        DnsMode.HOSTNAME -> DnsMode.OFF
      }
    return setDnsMode(next, source)
  }

  fun clearLogs() {
    prefs.edit().remove(KEY_LOGS).apply()
    _logs.value = emptyList()
  }

  private fun appendLog(
    mode: DnsMode,
    providerLabel: String,
    source: String,
    appliedDirectly: Boolean,
  ) {
    val entry =
      DnsLogEntry(
        id = System.nanoTime(),
        timestampMs = System.currentTimeMillis(),
        mode = mode,
        providerLabel = providerLabel,
        source = source,
        appliedDirectly = appliedDirectly,
      )
    val updated = (listOf(entry) + loadLogs()).take(MAX_LOGS)
    val array = JSONArray()
    updated.forEach { log ->
      array.put(
        JSONObject().apply {
          put("id", log.id)
          put("timestampMs", log.timestampMs)
          put("mode", log.mode.systemValue)
          put("providerLabel", log.providerLabel)
          put("source", log.source)
          put("appliedDirectly", log.appliedDirectly)
        }
      )
    }
    prefs.edit().putString(KEY_LOGS, array.toString()).apply()
    _logs.value = updated
  }

  private fun loadSelectedProviderId(): String =
    prefs.getString(KEY_SELECTED_PROVIDER_ID, DefaultDnsProviders.builtIn.first().id)
      ?: DefaultDnsProviders.builtIn.first().id

  private fun loadWidgetStyle(): WidgetStyle =
    WidgetStyle.fromId(prefs.getString(KEY_WIDGET_STYLE, WidgetStyle.OBSIDIAN.id))

  private fun persistCustomProviders(list: List<DnsProvider>) {
    val array = JSONArray()
    list.forEach { p ->
      array.put(
        JSONObject().apply {
          put("id", p.id)
          put("name", p.name)
          put("hostname", p.hostname)
          put("description", p.description)
        }
      )
    }
    prefs.edit().putString(KEY_CUSTOM_PROVIDERS, array.toString()).apply()
    _customProviders.value = list
  }

  private fun loadCustomProviders(): List<DnsProvider> {
    val raw = prefs.getString(KEY_CUSTOM_PROVIDERS, null) ?: return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          add(
            DnsProvider(
              id = obj.getString("id"),
              name = obj.getString("name"),
              hostname = obj.getString("hostname"),
              description = obj.optString("description", "Servidor DNS-over-TLS personalizado."),
              category = DnsCategory.CUSTOM,
              isCustom = true,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun loadLogs(): List<DnsLogEntry> {
    val raw = prefs.getString(KEY_LOGS, null) ?: return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          add(
            DnsLogEntry(
              id = obj.getLong("id"),
              timestampMs = obj.getLong("timestampMs"),
              mode = DnsMode.fromSystemValue(obj.getString("mode")),
              providerLabel = obj.getString("providerLabel"),
              source = obj.getString("source"),
              appliedDirectly = obj.optBoolean("appliedDirectly", false),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}
