package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.AdbSetupDialog
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.ProvidersScreen
import com.example.ui.screens.WidgetsScreen

private data class NavDestinationItem(
  val tab: AppTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val Destinations =
  listOf(
    NavDestinationItem(
      tab = AppTab.CONTROL,
      labelRes = R.string.nav_control,
      selectedIcon = Icons.Rounded.PowerSettingsNew,
      unselectedIcon = Icons.Outlined.PowerSettingsNew,
      testTag = "nav_control",
    ),
    NavDestinationItem(
      tab = AppTab.PROVIDERS,
      labelRes = R.string.nav_providers,
      selectedIcon = Icons.Rounded.Dns,
      unselectedIcon = Icons.Outlined.Dns,
      testTag = "nav_providers",
    ),
    NavDestinationItem(
      tab = AppTab.WIDGETS,
      labelRes = R.string.nav_widgets,
      selectedIcon = Icons.Rounded.Widgets,
      unselectedIcon = Icons.Outlined.Widgets,
      testTag = "nav_widgets",
    ),
  )

@Composable
fun PulsoDnsAppRoot(
  openDnsSettingsHint: Boolean = false,
  vm: DnsViewModel = viewModel(),
) {
  val state by vm.uiState.collectAsStateWithLifecycle()
  var currentTab by rememberSaveable { mutableStateOf(AppTab.CONTROL) }
  val snackbarHostState = remember { SnackbarHostState() }
  val lifecycleOwner = LocalLifecycleOwner.current

  // Auto-refresh Android Private DNS state when returning from system Settings
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        vm.refreshNetwork()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(openDnsSettingsHint) {
    if (openDnsSettingsHint && !state.network.hasDirectWritePermission) {
      vm.openPrivateDnsSettings()
    }
  }

  LaunchedEffect(Unit) {
    vm.events.collect { event ->
      when (event) {
        is DnsUiEvent.ShowMessage -> {
          val result =
            snackbarHostState.showSnackbar(
              message = event.text,
              actionLabel = event.actionLabel,
              duration = SnackbarDuration.Short,
            )
          if (result == SnackbarResult.ActionPerformed && event.openSettingsOnAction) {
            vm.openPrivateDnsSettings()
          }
        }
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            Destinations.forEach { item ->
              val selected = currentTab == item.tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = item.tab },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = stringResource(item.labelRes),
                  )
                },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            Spacer(Modifier.weight(0.2f))
            Destinations.forEach { item ->
              val selected = currentTab == item.tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = item.tab },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = stringResource(item.labelRes),
                  )
                },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
            Spacer(Modifier.weight(1f))
          }
        }

        Crossfade(
          targetState = currentTab,
          label = "tabTransition",
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) { tab ->
          when (tab) {
            AppTab.CONTROL ->
              ControlScreen(
                state = state,
                onTogglePrimary = { vm.togglePrimary(source = "App") },
                onSelectMode = { mode -> vm.setMode(mode, source = "App") },
                onRefresh = vm::refreshNetwork,
                onProbeLatency = vm::probeActiveLatency,
                onCopyHost = vm::copyHostname,
                onOpenSettings = vm::openPrivateDnsSettings,
                onShowAdbGuide = { vm.setAdbGuideVisible(true) },
                onClearLogs = vm::clearLogs,
                onGoToProviders = { currentTab = AppTab.PROVIDERS },
              )
            AppTab.PROVIDERS ->
              ProvidersScreen(
                state = state,
                onSelectProvider = { provider -> vm.selectProvider(provider) },
                onCopyHost = vm::copyHostname,
                onProbeProvider = vm::probeSingleProvider,
                onProbeAll = vm::probeAllProviders,
                onAddCustom = vm::showAddProviderDialog,
                onEditCustom = vm::showEditProviderDialog,
                onDeleteCustom = vm::deleteCustomProvider,
                onSaveCustom = vm::saveCustomProvider,
                onDismissDialog = vm::dismissProviderDialog,
              )
            AppTab.WIDGETS ->
              WidgetsScreen(
                state = state,
                onSelectStyle = vm::setWidgetStyle,
                onTogglePreview = { vm.togglePrimary(source = "Vista previa") },
                onSelectModePreview = { mode -> vm.setMode(mode, source = "Vista previa") },
                onPinCompact = { vm.pinWidget(isDashboard = false) },
                onPinDashboard = { vm.pinWidget(isDashboard = true) },
                onShowAdbGuide = { vm.setAdbGuideVisible(true) },
                onVerifyPermission = vm::verifyPermission,
              )
          }
        }
      }
    }
  }

  if (state.showAdbGuideDialog) {
    AdbSetupDialog(
      adbCommand = vm.adbCommandText(),
      hasPermission = state.network.hasDirectWritePermission,
      onCopyCommand = vm::copyAdbCommand,
      onVerify = vm::verifyPermission,
      onDismiss = { vm.setAdbGuideVisible(false) },
    )
  }
}
