package com.example.schedulesensei.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.schedulesensei.data.repository.SettingsRepository
import com.example.schedulesensei.data.repository.EventRepository
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val eventRepository: EventRepository // Inject repository instead of another ViewModel
) : ViewModel() {
    val defaultDuration = settingsRepository.defaultDurationMin.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), 60)
    val confidenceThreshold = settingsRepository.confidenceThreshold.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), 0.7f)
    val showUndoSnackbar = settingsRepository.showUndoSnackbar.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), true)
    val timezoneWarnings = settingsRepository.timezoneWarnings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), true)

    fun setDefaultDuration(min: Int) = viewModelScope.launch { settingsRepository.setDefaultDuration(min) }
    fun setConfidenceThreshold(value: Float) = viewModelScope.launch { settingsRepository.setConfidenceThreshold(value) }
    fun setShowUndoSnackbar(show: Boolean) = viewModelScope.launch { settingsRepository.setShowUndoSnackbar(show) }
    fun setTimezoneWarnings(enabled: Boolean) = viewModelScope.launch { settingsRepository.setTimezoneWarnings(enabled) }
    
    // Call the repository directly
    fun clearHistory() {
        viewModelScope.launch {
            eventRepository.clearHistory()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val duration by viewModel.defaultDuration.collectAsState()
    val threshold by viewModel.confidenceThreshold.collectAsState()
    val undoEnabled by viewModel.showUndoSnackbar.collectAsState()
    val tzWarnings by viewModel.timezoneWarnings.collectAsState()

    var showDurationMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        SettingsSection(title = "Calendar Defaults") {
            Box {
                OutlinedCard(onClick = { showDurationMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Default Event Duration")
                        Text(formatDuration(duration), color = MaterialTheme.colorScheme.primary)
                    }
                }
                DropdownMenu(expanded = showDurationMenu, onDismissRequest = { showDurationMenu = false }) {
                    listOf(15, 30, 60, 120).forEach { mins ->
                        DropdownMenuItem(
                            text = { Text(formatDuration(mins)) },
                            onClick = {
                                viewModel.setDefaultDuration(mins)
                                showDurationMenu = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        SettingsSection(title = "Automation") {
            Text("Auto-add Threshold: ${(threshold * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = threshold,
                onValueChange = { viewModel.setConfidenceThreshold(it) },
                valueRange = 0.0f..1.0f,
                steps = 10
            )
            Text(
                "Events with confidence above this will be automatically added to your calendar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(24.dp))

        SettingsSection(title = "Notifications & Warnings") {
            ToggleSetting(
                label = "Show Undo Snackbar",
                description = "Keep 'Undo' button visible for 10s after auto-adding an event.",
                checked = undoEnabled,
                onCheckedChange = { viewModel.setShowUndoSnackbar(it) }
            )
            
            Spacer(Modifier.height(16.dp))

            ToggleSetting(
                label = "Timezone Warnings",
                description = "Alert when a message contains a different timezone than your device.",
                checked = tzWarnings,
                onCheckedChange = { viewModel.setTimezoneWarnings(it) }
            )
        }

        Spacer(Modifier.height(24.dp))

        SettingsSection(title = "System Permissions") {
            Button(
                onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Notifications, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Notification Access")
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = android.net.Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.filledTonalButtonColors()
            ) {
                Text("App Permissions (SMS/Calendar)")
            }
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = { viewModel.clearHistory() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Clear All History")
        }
        
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        content()
    }
}

@Composable
fun ToggleSetting(label: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatDuration(mins: Int): String = when {
    mins < 60 -> "$mins min"
    mins == 60 -> "1 hour"
    else -> "${mins / 60} hours"
}
