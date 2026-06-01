package com.example.schedulesensei.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.schedulesensei.R
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.ui.viewmodel.PendingEventsViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingScreen(
    viewModel: PendingEventsViewModel,
    snackbarHostState: SnackbarHostState
) {
    val pendingEvents by viewModel.pendingEvents.collectAsState()
    val scope = rememberCoroutineScope()
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("WhatsApp", "Gmail", "SMS")

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = selectedTabIndex) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = { Text(title) }
                )
            }
        }

        val filteredEvents = pendingEvents.filter { 
            it.source.contains(tabs[selectedTabIndex], ignoreCase = true) 
        }

        if (filteredEvents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_pending_events))
            }
        } else {
            // Improvement 3: Multi-date handling - Grouping alternate events
            val groupedEvents = filteredEvents.groupBy { it.alternateGroupId }
            
            LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                item { Spacer(Modifier.height(16.dp)) }
                
                groupedEvents.forEach { (groupId, events) ->
                    if (groupId != null && events.size > 1) {
                        item {
                            Text(
                                "Pick one:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(bottom = 8.dp, top = 8.dp)
                            )
                        }
                    }
                    items(events) { event ->
                        PendingEventCard(
                            event = event,
                            onAdd = { 
                                viewModel.addEvent(it)
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Event added to Calendar",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Long
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.undoLastAdd()
                                    }
                                }
                            },
                            onDismiss = { viewModel.dismissEvent(it) },
                            onUpdate = { viewModel.updateEvent(it) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun PendingEventCard(
    event: ScheduleEvent,
    onAdd: (ScheduleEvent) -> Unit,
    onDismiss: (ScheduleEvent) -> Unit,
    onUpdate: (ScheduleEvent) -> Unit
) {
    var showEditSheet by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Improvement 9: Quote box for original message
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "\"${event.originalText}\"",
                    modifier = Modifier.padding(8.dp),
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                ConfidenceBadge(event.confidence)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row {
                Column(modifier = Modifier.weight(1f)) {
                    EventDetailItem(Icons.Default.Event, formatDate(event.startTime))
                    EventDetailItem(Icons.Default.AccessTime, formatTime(event.startTime))
                }
                if (!event.location.isNullOrEmpty()) {
                    EventDetailItem(Icons.Default.LocationOn, event.location!!, Modifier.weight(1f))
                }
            }

            // Improvement 4 & 6: Unified system notes for Timezone and Conflicts
            if (!event.systemNote.isNullOrEmpty()) {
                Text(
                    text = event.systemNote!!,
                    color = Color(0xFFFFA500), // Orange
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onDismiss(event) }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text("Dismiss")
                }
                IconButton(onClick = { showEditSheet = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                }
                Button(onClick = { onAdd(event) }) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
    }

    if (showEditSheet) {
        EditEventBottomSheet(
            event = event,
            onDismiss = { showEditSheet = false },
            onSave = { 
                onUpdate(it)
                showEditSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEventBottomSheet(
    event: ScheduleEvent,
    onDismiss: () -> Unit,
    onSave: (ScheduleEvent) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(event.title) }
    var location by remember { mutableStateOf(event.location ?: "") }
    var startTime by remember { mutableLongStateOf(event.startTime) }
    var endTime by remember { mutableLongStateOf(event.endTime ?: (event.startTime + 3600000)) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth().navigationBarsPadding()) {
            Text("Edit Event", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val calendar = Calendar.getInstance().apply { timeInMillis = startTime }
                        DatePickerDialog(context, { _, y, m, d ->
                            calendar.set(y, m, d)
                            startTime = calendar.timeInMillis
                        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(formatDate(startTime)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val calendar = Calendar.getInstance().apply { timeInMillis = startTime }
                        TimePickerDialog(context, { _, h, min ->
                            calendar.set(Calendar.HOUR_OF_DAY, h)
                            calendar.set(Calendar.MINUTE, min)
                            startTime = calendar.timeInMillis
                        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(formatTime(startTime)) }
            }
            
            Spacer(Modifier.height(16.dp))
            
            Text("Duration", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(15, 30, 60, 120).forEach { mins ->
                    FilterChip(
                        selected = (endTime - startTime) == mins * 60000L,
                        onClick = { endTime = startTime + mins * 60000L },
                        label = { Text("${mins}m") }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { 
                    onSave(event.copy(
                        title = title, 
                        location = location.ifEmpty { null }, 
                        startTime = startTime,
                        endTime = endTime
                    )) 
                }, 
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Changes")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ConfidenceBadge(score: Float) {
    val color = when {
        score >= 0.7f -> Color(0xFF4CAF50)
        score >= 0.4f -> Color(0xFFFFEB3B)
        else -> Color(0xFFF44336)
    }
    Surface(
        color = color,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.padding(start = 8.dp)
    ) {
        Text(
            text = "${(score * 100).toInt()}%",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (score >= 0.4f && score < 0.7f) Color.Black else Color.White
        )
    }
}

@Composable
fun EventDetailItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(vertical = 2.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

private fun formatDate(millis: Long): String = SimpleDateFormat("EEE, MMM dd", Locale.getDefault()).format(Date(millis))
private fun formatTime(millis: Long): String = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))
