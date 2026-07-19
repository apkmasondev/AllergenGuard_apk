package com.example.allergenguard.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.allergenguard.R
import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.Diet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isComplete) {
        if (state.isComplete) onComplete()
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.step > 0) {
                    IconButton(onClick = viewModel::previous) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { (state.step + 1) / 4f },
                    modifier = Modifier.weight(1f)
                )
            }

            when (state.step) {
                0 -> WelcomeStep()
                1 -> {
                    StepHeader(
                        title = stringResource(R.string.onboarding_allergens_title),
                        body = stringResource(R.string.onboarding_allergens_body)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Allergen.entries.forEach { allergen ->
                            val selected = allergen in state.allergens
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.toggleAllergen(allergen) },
                                label = { Text(allergen.displayName) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Default.Check, contentDescription = null) }
                                } else null
                            )
                        }
                    }
                }
                2 -> {
                    StepHeader(
                        title = stringResource(R.string.onboarding_diet_title),
                        body = stringResource(R.string.onboarding_diet_body)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Diet.entries.forEach { diet ->
                            FilterChip(
                                selected = state.diet == diet,
                                onClick = { viewModel.selectDiet(diet) },
                                label = { Text(diet.displayName) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                else -> CaloriesStep(
                    kcal = state.dailyCalories,
                    onKcalChange = viewModel::setDailyCalories
                )
            }

            state.errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = viewModel::next,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(
                        if (state.step == 3) R.string.action_finish else R.string.action_next
                    )
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Icon(
            Icons.Default.HealthAndSafety,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        StepHeader(
            title = stringResource(R.string.onboarding_welcome_title),
            body = stringResource(R.string.onboarding_welcome_body),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StepHeader(title: String, body: String, textAlign: TextAlign = TextAlign.Start) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CaloriesStep(kcal: Int, onKcalChange: (Int) -> Unit) {
    StepHeader(
        title = stringResource(R.string.onboarding_calories_title),
        body = stringResource(R.string.onboarding_calories_body)
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
    ) {
        Text(
            stringResource(R.string.profile_calories_unit, kcal),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Slider(
            value = kcal.toFloat(),
            onValueChange = { onKcalChange(it.toInt()) },
            valueRange = 1000f..4000f,
            steps = 29
        )
    }
}
