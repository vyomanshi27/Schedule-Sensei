package com.example.schedulesensei.ui.onboarding

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.schedulesensei.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
        }
    }
}

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.all { it }) {
            scope.launch { pagerState.animateScrollToPage(3) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            userScrollEnabled = false
        ) { page ->
            when (page) {
                0 -> OnboardingStep(
                    title = "Meet Schedule Sensei",
                    description = "Your personal assistant that automatically turns notifications into calendar events.",
                    buttonText = "Get Started",
                    showSkip = true,
                    onButtonClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                    onSkip = { viewModel.completeOnboarding(); onFinished() }
                )
                1 -> OnboardingStep(
                    title = "Notification Access",
                    description = "Sensei needs to read notifications from WhatsApp, Gmail, and SMS to find your schedules. Your data never leaves this device.",
                    buttonText = "Grant Access",
                    onButtonClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        // Manual step: user needs to come back and click next or we detect
                        scope.launch { pagerState.animateScrollToPage(2) }
                    }
                )
                2 -> OnboardingStep(
                    title = "Calendar Access",
                    description = "To save events directly to your phone, we need permission to write to your calendar.",
                    buttonText = "Allow Calendar",
                    onButtonClick = {
                        calendarPermissionLauncher.launch(
                            arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                        )
                    }
                )
                3 -> OnboardingStep(
                    title = "You're all set!",
                    description = "Sensei is now monitoring your messages. High confidence events will be added automatically, while others will wait for your review.",
                    buttonText = "Go to App",
                    onButtonClick = {
                        viewModel.completeOnboarding()
                        onFinished()
                    }
                )
            }
        }

        // Indicators
        Row(
            Modifier.height(50.dp).fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(4) { iteration ->
                val color = if (pagerState.currentPage == iteration) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                Box(
                    modifier = Modifier.padding(2.dp).size(8.dp).background(color, MaterialTheme.shapes.small)
                )
            }
        }
    }
}

@Composable
fun OnboardingStep(
    title: String,
    description: String,
    buttonText: String,
    showSkip: Boolean = false,
    onButtonClick: () -> Unit,
    onSkip: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Text(description, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(48.dp))
        Button(onClick = onButtonClick, modifier = Modifier.fillMaxWidth()) {
            Text(buttonText)
        }
        if (showSkip) {
            TextButton(onClick = onSkip) {
                Text("Skip")
            }
        }
    }
}


