package com.example.schedulesensei.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.schedulesensei.R
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.ui.viewmodel.EventViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ScheduleScreen(viewModel: EventViewModel) {
    val events by viewModel.allEvents.collectAsState()
    val confirmedEvents = events.filter { it.status == EventStatus.CONFIRMED }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Your Schedule",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp)
        )
        
        if (confirmedEvents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_upcoming_events))
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(confirmedEvents) { event ->
                    EventItem(event)
                }
            }
        }
        
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = stringResource(R.string.privacy_badge),
                modifier = Modifier.padding(8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun EventItem(event: ScheduleEvent) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            val date = Date(event.startTime)
            val format = SimpleDateFormat("EEEE, MMM dd, HH:mm", Locale.getDefault())
            Text(text = format.format(date), style = MaterialTheme.typography.bodyMedium)
            if (event.location != null) {
                Text(text = "📍 ${event.location}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

