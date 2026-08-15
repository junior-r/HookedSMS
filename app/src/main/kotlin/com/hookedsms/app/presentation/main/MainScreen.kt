package com.hookedsms.app.presentation.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hookedsms.app.R
import com.hookedsms.app.presentation.components.InfoActionCard
import com.hookedsms.app.presentation.util.SMS_PERMISSIONS
import com.hookedsms.app.presentation.util.appSettingsIntent
import com.hookedsms.app.presentation.util.batteryOptimizationExemptionIntent
import com.hookedsms.app.presentation.util.findActivity
import com.hookedsms.app.presentation.util.hasSmsPermissions
import com.hookedsms.app.presentation.util.isIgnoringBatteryOptimizations

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsStateWithLifecycle()

    var permissionsGranted by remember { mutableStateOf(context.hasSmsPermissions()) }
    var batteryOptimizationExempt by remember { mutableStateOf(context.isIgnoringBatteryOptimizations()) }
    var batteryCardDismissed by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        permissionsGranted = context.hasSmsPermissions()
        batteryOptimizationExempt = context.isIgnoringBatteryOptimizations()
        onPauseOrDispose { }
    }

    // shouldShowRequestPermissionRationale() is false both before the first request AND after a
    // permanent ("don't ask again") denial — this flag is what tells those two cases apart.
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        permissionRequestedOnce = true
        permissionsGranted = result.values.all { it }
    }

    val activity = remember(context) { context.findActivity() }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.main_title)) }) },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!permissionsGranted) {
                val canShowRationale = activity?.let {
                    SMS_PERMISSIONS.any { permission -> it.shouldShowRequestPermissionRationale(permission) }
                } ?: false
                val permanentlyDenied = permissionRequestedOnce && !canShowRationale

                InfoActionCard(
                    title = stringResource(if (permanentlyDenied) R.string.permission_denied_title else R.string.permission_rationale_title),
                    body = stringResource(if (permanentlyDenied) R.string.permission_denied_body else R.string.permission_rationale_body),
                    actionLabel = stringResource(if (permanentlyDenied) R.string.permission_open_settings_action else R.string.permission_grant_action),
                    onAction = {
                        if (permanentlyDenied) {
                            context.startActivity(context.appSettingsIntent())
                        } else {
                            permissionLauncher.launch(SMS_PERMISSIONS)
                        }
                    },
                )
            } else {
                if (!batteryOptimizationExempt && !batteryCardDismissed) {
                    InfoActionCard(
                        title = stringResource(R.string.battery_optimization_title),
                        body = stringResource(R.string.battery_optimization_body),
                        actionLabel = stringResource(R.string.battery_optimization_action),
                        onAction = { context.startActivity(context.batteryOptimizationExemptionIntent()) },
                        dismissLabel = stringResource(R.string.battery_optimization_dismiss),
                        onDismiss = { batteryCardDismissed = true },
                    )
                }

                if (messages.isEmpty()) {
                    EmptyMessagesState(modifier = Modifier.fillMaxSize())
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(messages, key = { it.id }) { message -> MessageItem(message) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMessagesState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = stringResource(R.string.main_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.main_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
