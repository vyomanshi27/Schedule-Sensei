package com.example.schedulesensei.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.schedulesensei.R
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.ui.viewmodel.EventViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PendingScreen(viewModel: EventViewModel) {
    val pendingEvents by viewModel.pendingEvents.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Pending Review",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp)
        )

        if (pendingEvents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_pending_events))
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(pendingEvents) { event ->
                    PendingEventCard(
                        event = event,
                        onConfirm = { viewModel.confirmEvent(it) },
                        onDismiss = { viewModel.dismissEvent(it) },
                        onUpdate = { viewModel.updateEvent(it) }
                    )
                }
            }
        }
    }
}

@Composable
fun PendingEventCard(
    event: ScheduleEvent,
    onConfirm: (ScheduleEvent) -> Unit,
    onDismiss: (ScheduleEvent) -> Unit,
    onUpdate: (ScheduleEvent) -> Unit
) {
    var isEditing by remember { mutableStateOf(false) }
    var editedTitle by remember { mutableStateOf(event.title) }
    var editedLocation by remember { mutableStateOf(event.location ?: "") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .animateContentSize()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (isEditing) {
                OutlinedTextField(
                    value = editedTitle,
                    onValueChange = { editedTitle = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = editedLocation,
                    onValueChange = { editedLocation = it },
                    label = { Text("Location") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { isEditing = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(onClick = {
                        onUpdate(event.copy(title = editedTitle, location = editedLocation.ifBlank { null }))
                        isEditing = false
                    }) {
                        Text(stringResource(R.string.save))
                    }
                }
            } else {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                val date = Date(event.startTime)
                val format = SimpleDateFormat("EEEE, MMM dd, HH:mm", Locale.getDefault())
                Text(text = format.format(date), style = MaterialTheme.typography.bodyMedium)
                
                if (event.location != null) {
                    Text(text = "📍 ${event.location}", style = MaterialTheme.typography.bodySmall)
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = event.confidence,
                    modifier = Modifier.fillMaxWidth(),
                    color = if (event.confidence > 0.7f) Color.Green else Color.Yellow
                )
                Text(
                    text = "Confidence: ${(event.confidence * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Source: ${event.originalText}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { onDismiss(event) }) {
                        Icon(Icons.Default.Clear, contentDescription = "Dismiss", tint = Color.Red)
                    }
                    IconButton(onClick = { isEditing = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                    Button(
                        onClick = { onConfirm(event) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.confirm))
                    }
                }
            }
        }
    }
}