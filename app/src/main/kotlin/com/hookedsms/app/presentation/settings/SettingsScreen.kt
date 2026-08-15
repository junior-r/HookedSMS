package com.hookedsms.app.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hookedsms.app.R
import com.hookedsms.app.presentation.theme.Blue40
import com.hookedsms.app.presentation.theme.Red40
import com.hookedsms.app.presentation.util.AppLanguage
import com.hookedsms.app.presentation.util.currentAppLanguage
import com.hookedsms.app.presentation.util.setAppLanguage

/** Exposed so instrumented tests can scroll this LazyColumn to bring off-screen items into composition. */
const val SETTINGS_LIST_TEST_TAG = "settings_list"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingValues)
                .padding(16.dp)
                .testTag(SETTINGS_LIST_TEST_TAG),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { LanguageSection() }
            item { HorizontalDivider() }
            item { AllowedSendersSection(uiState, viewModel::addSender, viewModel::removeSender) }
            item { HorizontalDivider() }
            item { StorageSection(uiState, viewModel::updateMaxStoredMessages) }
            item { HorizontalDivider() }
            item { ServerSection(uiState, viewModel::updateServerUrl) }
            item { HorizontalDivider() }
            item { AuthSection(uiState, viewModel::updateHmacSecretKey, viewModel::addHeader, viewModel::removeHeader) }
            item { HorizontalDivider() }
            item { TestConnectionSection(uiState, viewModel::testConnectionClicked) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSection() {
    var selected by remember { mutableStateOf(currentAppLanguage()) }
    val languages = AppLanguage.entries

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.settings_section_language))
        SingleChoiceSegmentedButtonRow {
            languages.forEachIndexed { index, language ->
                SegmentedButton(
                    selected = selected == language,
                    onClick = {
                        selected = language
                        setAppLanguage(language)
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = languages.size),
                    label = { Text(stringResource(language.displayNameRes)) },
                )
            }
        }
    }
}

@Composable
private fun AllowedSendersSection(
    uiState: SettingsUiState,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    var newSender by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.settings_section_senders))

        if (uiState.allowedSenders.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_senders_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            uiState.allowedSenders.forEach { sender ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = sender, style = MaterialTheme.typography.bodyLarge)
                    IconButton(onClick = { onRemove(sender) }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.settings_remove_sender_action))
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = newSender,
                onValueChange = { newSender = it },
                label = { Text(stringResource(R.string.settings_add_sender_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = {
                    if (newSender.isNotBlank()) {
                        onAdd(newSender.trim())
                        newSender = ""
                    }
                },
            ) { Text(stringResource(R.string.settings_add_sender_action)) }
        }
    }
}

@Composable
private fun StorageSection(uiState: SettingsUiState, onCommit: (Int) -> Unit) {
    var text by remember(uiState.maxStoredMessages) { mutableStateOf(uiState.maxStoredMessages.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.settings_section_storage))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.settings_max_messages_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.settings_max_messages_helper),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { text.toIntOrNull()?.let(onCommit) }) {
            Text(stringResource(R.string.settings_save_action))
        }
    }
}

@Composable
private fun ServerSection(uiState: SettingsUiState, onCommit: (String) -> Unit) {
    var text by remember(uiState.serverUrl) { mutableStateOf(uiState.serverUrl) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.settings_section_server))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.settings_server_url_label)) },
            placeholder = { Text(stringResource(R.string.settings_server_url_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        if (uiState.fieldError != null) {
            Text(text = uiState.fieldError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(onClick = { onCommit(text) }) {
            Text(stringResource(R.string.settings_save_action))
        }
    }
}

@Composable
private fun AuthSection(
    uiState: SettingsUiState,
    onCommitSecret: (String) -> Unit,
    onAddHeader: (String, String) -> Unit,
    onRemoveHeader: (String) -> Unit,
) {
    var secretText by remember(uiState.hmacSecretKey) { mutableStateOf(uiState.hmacSecretKey) }
    var headerKey by remember { mutableStateOf("") }
    var headerValue by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.settings_section_auth))
        OutlinedTextField(
            value = secretText,
            onValueChange = { secretText = it },
            label = { Text(stringResource(R.string.settings_hmac_secret_label)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.settings_hmac_secret_helper),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { onCommitSecret(secretText) }) {
            Text(stringResource(R.string.settings_save_action))
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(text = stringResource(R.string.settings_headers_label), style = MaterialTheme.typography.titleMedium)

        uiState.customHeaders.forEach { (key, value) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "$key: $value", style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = { onRemoveHeader(key) }) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.settings_remove_header_action))
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = headerKey,
                onValueChange = { headerKey = it },
                label = { Text(stringResource(R.string.settings_add_header_key_hint)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = headerValue,
                onValueChange = { headerValue = it },
                label = { Text(stringResource(R.string.settings_add_header_value_hint)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedButton(
            onClick = {
                if (headerKey.isNotBlank()) {
                    onAddHeader(headerKey.trim(), headerValue.trim())
                    headerKey = ""
                    headerValue = ""
                }
            },
        ) { Text(stringResource(R.string.settings_add_header_action)) }
    }
}

@Composable
private fun TestConnectionSection(uiState: SettingsUiState, onTestConnection: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onTestConnection, enabled = uiState.testConnectionState != TestConnectionState.InProgress) {
            Text(stringResource(R.string.settings_test_connection_action))
        }

        when (val state = uiState.testConnectionState) {
            TestConnectionState.Idle -> Unit
            TestConnectionState.InProgress -> StatusRow {
                CircularProgressIndicator(modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.settings_test_connection_in_progress))
            }
            TestConnectionState.Success -> StatusRow {
                StatusIcon(Icons.Filled.CheckCircle, Blue40)
                Text(stringResource(R.string.settings_test_connection_success), color = Blue40)
            }
            is TestConnectionState.Failure -> StatusRow {
                StatusIcon(Icons.Filled.Error, Red40)
                Text(stringResource(R.string.settings_test_connection_failure, state.reason), color = Red40)
            }
        }
    }
}

@Composable
private fun StatusRow(content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
    }
}

@Composable
private fun StatusIcon(icon: ImageVector, tint: androidx.compose.ui.graphics.Color) {
    Icon(icon, contentDescription = stringResource(R.string.content_description_status_icon), tint = tint)
}
