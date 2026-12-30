package com.example.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.DefaultDnsProviders
import com.example.data.DnsLogEntry
import com.example.data.DnsMode
import com.example.data.DnsProvider
import com.example.data.DnsRepository
import com.example.data.NetworkSnapshot
import com.example.data.ToggleResult
import com.example.data.WidgetStyle
import com.example.widget.DnsCompactWidgetProvider
import com.example.widget.DnsDashboardWidgetProvider
import com.example.widget.DnsWidgetUpdater
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
  CONTROL("control"),
  PROVIDERS("providers"),
  WIDGETS("widgets"),
}

data class DnsUiState(
  val effectiveMode: DnsMode = DnsMode.OPPORTUNISTIC,
  val network: NetworkSnapshot = NetworkSnapshot(),
  val providers: List<DnsProvider> = DefaultDnsProviders.builtIn,
  val selectedProviderId: String = DefaultDnsProviders.builtIn.first().id,
  val widgetStyle: WidgetStyle = WidgetStyle.OBSIDIAN,
  val logs: List<DnsLogEntry> = emptyList(),
  val isProbingActive: Boolean = false,
  val isProbingAll: Boolean = false,
  val activeLatencyMs: Int? = null,
  val activeLatencyFailed: Boolean = false,
  val showAdbGuideDialog: Boolean = false,
  val editingProvider: DnsProvider? = null,
  val showProviderDialog: Boolean = false,
) {
  val selectedProvider: DnsProvider
    get() = providers.firstOrNull { it.id == selectedProviderId } ?: DefaultDnsProviders.builtIn.first()
}

sealed class DnsUiEvent {
  data class ShowMessage(val text: String, val actionLabel: String? = null, val openSettingsOnAction: Boolean = false) :
    DnsUiEvent()
}

class DnsViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository: DnsRepository = DnsWidgetUpdater.repositoryOf(appContext)

  private val _uiState = MutableStateFlow(buildInitialState())
  val uiState: StateFlow<DnsUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<DnsUiEvent>(extraBufferCapacity = 4)
  val events: SharedFlow<DnsUiEvent> = _events.asSharedFlow()

  init {
    viewModelScope.launch {
      repository.customProviders.collect { refreshProvidersOnly() }
    }
    viewModelScope.launch {
      repository.selectedProviderId.collect { id ->
        _uiState.update { it.copy(selectedProviderId = id) }
      }
    }
    viewModelScope.launch {
      repository.widgetStyle.collect { style ->
        _uiState.update { it.copy(widgetStyle = style) }
      }
    }
    viewModelScope.launch {
      repository.logs.collect { entries ->
        _uiState.update { it.copy(logs = entries) }
      }
    }
    viewModelScope.launch {
      repository.networkSnapshot.collect { snapshot ->
        _uiState.update {
          it.copy(
            network = snapshot,
            effectiveMode = repository.getEffectiveMode(),
          )
        }
      }
    }
  }

  private fun buildInitialState(): DnsUiState {
    val snapshot = repository.refreshSystemState()
    return DnsUiState(
      effectiveMode = repository.getEffectiveMode(),
      network = snapshot,
      providers = repository.allProviders(),
      selectedProviderId = repository.selectedProviderId.value,
      widgetStyle = repository.getWidgetStyle(),
      logs = repository.logs.value,
      activeLatencyMs = repository.lastLatencyMs.value,
    )
  }

  fun refreshNetwork() {
    val snapshot = repository.refreshSystemState()
    _uiState.update {
      it.copy(
        network = snapshot,
        effectiveMode = repository.getEffectiveMode(),
      )
    }
    DnsWidgetUpdater.updateAll(appContext)
  }

  fun verifyPermission() {
    val snapshot = repository.refreshSystemState()
    _uiState.update { it.copy(network = snapshot, effectiveMode = repository.getEffectiveMode()) }
    DnsWidgetUpdater.updateAll(appContext)
    val msg =
      if (snapshot.hasDirectWritePermission) {
        appContext.getString(R.string.msg_permission_granted)
      } else {
        appContext.getString(R.string.msg_permission_still_missing)
      }
    _events.tryEmit(DnsUiEvent.ShowMessage(msg))
  }

  fun togglePrimary(source: String = "App") {
    val result = repository.togglePrimary(source)
    handleToggleResult(result)
  }

  fun setMode(mode: DnsMode, source: String = "App") {
    val result = repository.setDnsMode(mode, source)
    handleToggleResult(result)
  }

  private fun handleToggleResult(result: ToggleResult) {
    _uiState.update {
      it.copy(
        effectiveMode = repository.getEffectiveMode(),
        network = repository.networkSnapshot.value,
      )
    }
    DnsWidgetUpdater.updateAll(appContext)

    when (result) {
      is ToggleResult.Applied -> {
        val text =
          when (result.mode) {
            DnsMode.HOSTNAME ->
              appContext.getString(R.string.msg_switched_private, result.hostname.orEmpty())
            DnsMode.OPPORTUNISTIC -> appContext.getString(R.string.msg_switched_auto)
            DnsMode.OFF -> appContext.getString(R.string.msg_switched_off)
          }
        _events.tryEmit(DnsUiEvent.ShowMessage(text))
      }
      is ToggleResult.NeedsManualSettings -> {
        val host = result.hostname ?: _uiState.value.selectedProvider.hostname
        val msg =
          when (result.mode) {
            DnsMode.HOSTNAME -> appContext.getString(R.string.msg_open_settings_hint, host)
            DnsMode.OPPORTUNISTIC -> "Copiado · Elige «Automático» en Ajustes de DNS privado"
            DnsMode.OFF -> "Para desactivar, selecciona «Desactivado» en Ajustes de DNS privado"
          }
        _events.tryEmit(
          DnsUiEvent.ShowMessage(
            text = msg,
            actionLabel = appContext.getString(R.string.action_open_settings),
            openSettingsOnAction = true,
          )
        )
      }
      is ToggleResult.Error -> {
        _events.tryEmit(DnsUiEvent.ShowMessage(result.message))
      }
    }
  }

  fun openPrivateDnsSettings() {
    val ok = repository.systemController.openPrivateDnsSettings(newTask = true)
    if (!ok) {
      _events.tryEmit(DnsUiEvent.ShowMessage(appContext.getString(R.string.msg_settings_error)))
    }
  }

  fun copyHostname(hostname: String) {
    repository.systemController.copyToClipboard("DNS Hostname", hostname)
    _events.tryEmit(DnsUiEvent.ShowMessage(appContext.getString(R.string.msg_host_copied, hostname)))
  }

  fun copyAdbCommand() {
    val cmd = repository.systemController.buildAdbGrantCommand()
    repository.systemController.copyToClipboard("ADB Command", cmd)
    _events.tryEmit(DnsUiEvent.ShowMessage(appContext.getString(R.string.msg_cmd_copied)))
  }

  fun adbCommandText(): String = repository.systemController.buildAdbGrantCommand()

  fun selectProvider(provider: DnsProvider, applyIfPrivate: Boolean = true) {
    repository.selectProvider(provider.id)
    _uiState.update { it.copy(selectedProviderId = provider.id) }
    if (applyIfPrivate && _uiState.value.network.hasDirectWritePermission && _uiState.value.effectiveMode == DnsMode.HOSTNAME) {
      repository.setDnsMode(DnsMode.HOSTNAME, source = "DNS")
    }
    DnsWidgetUpdater.updateAll(appContext)
    _events.tryEmit(
      DnsUiEvent.ShowMessage(appContext.getString(R.string.msg_provider_selected, provider.name))
    )
  }

  fun setWidgetStyle(style: WidgetStyle) {
    repository.setWidgetStyle(style)
    _uiState.update { it.copy(widgetStyle = style) }
    DnsWidgetUpdater.updateAll(appContext)
    _events.tryEmit(DnsUiEvent.ShowMessage(appContext.getString(R.string.msg_widget_style_applied)))
  }

  fun pinWidget(isDashboard: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      _events.tryEmit(DnsUiEvent.ShowMessage(appContext.getString(R.string.pin_not_supported)))
      return
    }
    val manager = AppWidgetManager.getInstance(appContext)
    if (!manager.isRequestPinAppWidgetSupported) {
      _events.tryEmit(DnsUiEvent.ShowMessage(appContext.getString(R.string.pin_not_supported)))
      return
    }
    val component =
      ComponentName(
        appContext,
        if (isDashboard) DnsDashboardWidgetProvider::class.java else DnsCompactWidgetProvider::class.java,
      )
    val requested = manager.requestPinAppWidget(component, null, null)
    _events.tryEmit(
      DnsUiEvent.ShowMessage(
        if (requested) appContext.getString(R.string.pin_requested)
        else appContext.getString(R.string.pin_not_supported)
      )
    )
  }

  fun probeActiveLatency() {
    if (_uiState.value.isProbingActive) return
    val target = _uiState.value.selectedProvider
    viewModelScope.launch {
      _uiState.update { it.copy(isProbingActive = true, activeLatencyFailed = false) }
      val ms = repository.systemController.probeDotLatencyMs(target.hostname)
      repository.saveLastLatency(ms)
      _uiState.update { state ->
        state.copy(
          isProbingActive = false,
          activeLatencyMs = ms,
          activeLatencyFailed = ms == null,
          providers =
            state.providers.map { p ->
              if (p.id == target.id) p.copy(latencyMs = ms, latencyFailed = ms == null) else p
            },
        )
      }
      if (ms == null) {
        _events.tryEmit(DnsUiEvent.ShowMessage(appContext.getString(R.string.msg_latency_failed)))
      }
    }
  }

  fun probeSingleProvider(provider: DnsProvider) {
    viewModelScope.launch {
      val ms = repository.systemController.probeDotLatencyMs(provider.hostname)
      _uiState.update { state ->
        val updatedActive = provider.id == state.selectedProviderId
        state.copy(
          activeLatencyMs = if (updatedActive) ms else state.activeLatencyMs,
          activeLatencyFailed = if (updatedActive) ms == null else state.activeLatencyFailed,
          providers =
            state.providers.map { p ->
              if (p.id == provider.id) p.copy(latencyMs = ms, latencyFailed = ms == null) else p
            },
        )
      }
    }
  }

  fun probeAllProviders() {
    if (_uiState.value.isProbingAll) return
    val currentList = _uiState.value.providers
    viewModelScope.launch {
      _uiState.update { it.copy(isProbingAll = true) }
      val results =
        currentList
          .map { provider ->
            async {
              provider.id to repository.systemController.probeDotLatencyMs(provider.hostname)
            }
          }
          .awaitAll()
          .toMap()

      _uiState.update { state ->
        val activeMs = results[state.selectedProviderId]
        if (activeMs != null) repository.saveLastLatency(activeMs)
        state.copy(
          isProbingAll = false,
          activeLatencyMs = activeMs ?: state.activeLatencyMs,
          activeLatencyFailed = activeMs == null && results.containsKey(state.selectedProviderId),
          providers =
            state.providers.map { p ->
              val ms = results[p.id]
              p.copy(latencyMs = ms, latencyFailed = results.containsKey(p.id) && ms == null)
            },
        )
      }
    }
  }

  fun showAddProviderDialog() {
    _uiState.update { it.copy(editingProvider = null, showProviderDialog = true) }
  }

  fun showEditProviderDialog(provider: DnsProvider) {
    _uiState.update { it.copy(editingProvider = provider, showProviderDialog = true) }
  }

  fun dismissProviderDialog() {
    _uiState.update { it.copy(editingProvider = null, showProviderDialog = false) }
  }

  fun saveCustomProvider(name: String, hostname: String, description: String) {
    val editing = _uiState.value.editingProvider
    if (editing == null) {
      repository.addCustomProvider(name, hostname, description)
    } else {
      repository.updateCustomProvider(editing.id, name, hostname, description)
    }
    dismissProviderDialog()
    refreshProvidersOnly()
    DnsWidgetUpdater.updateAll(appContext)
  }

  fun deleteCustomProvider(id: String) {
    repository.deleteCustomProvider(id)
    refreshProvidersOnly()
    DnsWidgetUpdater.updateAll(appContext)
    _events.tryEmit(DnsUiEvent.ShowMessage(appContext.getString(R.string.msg_provider_deleted)))
  }

  fun clearLogs() {
    repository.clearLogs()
  }

  fun setAdbGuideVisible(visible: Boolean) {
    _uiState.update { it.copy(showAdbGuideDialog = visible) }
  }

  private fun refreshProvidersOnly() {
    val existingLatencies = _uiState.value.providers.associate { it.id to (it.latencyMs to it.latencyFailed) }
    val merged =
      repository.allProviders().map { p ->
        val cached = existingLatencies[p.id]
        if (cached != null) p.copy(latencyMs = cached.first, latencyFailed = cached.second) else p
      }
    _uiState.update { it.copy(providers = merged, selectedProviderId = repository.selectedProviderId.value) }
  }
}
