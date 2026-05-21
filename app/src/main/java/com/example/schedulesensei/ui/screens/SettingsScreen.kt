package com.example.schedulesensei.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        SettingsSection(title = "Permissions") {
            Button(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Notifications, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Enable Notification Access")
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = android.net.Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("App Permissions (SMS/Calendar)")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        SettingsSection(title = "Sources") {
            var whatsappEnabled by remember { mutableStateOf(true) }
            var smsEnabled by remember { mutableStateOf(true) }
            var gmailEnabled by remember { mutableStateOf(true) }

            ToggleSetting(label = "WhatsApp", checked = whatsappEnabled) { whatsappEnabled = it }
            ToggleSetting(label = "SMS", checked = smsEnabled) { smsEnabled = it }
            ToggleSetting(label = "Gmail", checked = gmailEnabled) { gmailEnabled = it }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        SettingsSection(title = "Processing") {
            var threshold by remember { mutableStateOf(0.8f) }
            Text(text = "Auto-add Threshold: ${(threshold * 100).toInt()}%")
            Slider(
                value = threshold,
                onValueChange = { threshold = it },
                valueRange = 0.5f..0.95f
            )
        }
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
fun ToggleSetting(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}