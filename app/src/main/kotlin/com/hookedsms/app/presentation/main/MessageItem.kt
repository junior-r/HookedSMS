package com.hookedsms.app.presentation.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hookedsms.app.R
import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.model.SyncStatus
import java.text.DateFormat
import java.util.Date

@Composable
fun MessageItem(message: SmsMessage, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = message.sender, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                SyncStatusBadge(message.syncStatus, message.syncAttempts)
            }
            Text(
                text = DateFormat.getDateTimeInstance().format(Date(message.timestampMillis)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = message.body,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun SyncStatusBadge(status: SyncStatus, attempts: Int) {
    val (labelRes, color) = when (status) {
        SyncStatus.SYNCED -> R.string.main_sync_status_synced to MaterialTheme.colorScheme.primary
        SyncStatus.FAILED -> R.string.main_sync_status_failed to MaterialTheme.colorScheme.error
        SyncStatus.PENDING -> R.string.main_sync_status_pending to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(horizontalAlignment = Alignment.End) {
        Text(text = stringResource(labelRes), style = MaterialTheme.typography.labelSmall, color = color)
        if (status == SyncStatus.FAILED && attempts > 0) {
            Text(
                text = stringResource(R.string.main_sync_attempts, attempts),
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
    }
}
