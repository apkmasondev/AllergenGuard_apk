package com.example.allergenguard.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.allergenguard.R
import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.Diet
import com.example.allergenguard.theme.AppShapes
import com.example.allergenguard.theme.AppSpacing
import com.example.allergenguard.ui.components.AppSectionCard
import com.example.allergenguard.ui.components.SectionHeader
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile = state.profile
    val snackbarHostState = remember { SnackbarHostState() }
    var wasSaving by remember { mutableStateOf(false) }
    val savedMessage = stringResource(R.string.profile_saved)

    LaunchedEffect(state.isSaving, state.errorMessage) {
        if (wasSaving && !state.isSaving && state.errorMessage == null) {
            snackbarHostState.showSnackbar(savedMessage)
        }
        wasSaving = state.isSaving
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            val expanded = maxWidth >= 700.dp
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 960.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(AppSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.section)
            ) {
                ProfileNotice(
                    message = stringResource(R.string.profile_subtitle),
                    icon = Icons.Default.Lock
                )

                if (profile.allergens.isEmpty() && profile.diet == Diet.NONE) {
                    ProfileNotice(
                        message = stringResource(R.string.profile_empty_warning),
                        icon = Icons.Default.Info,
                        useSecondaryColors = true
                    )
                }

                if (expanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        AllergenSection(
                            selected = profile.allergens.toSet(),
                            onToggle = viewModel::toggleAllergen,
                            modifier = Modifier.weight(1f)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            DietSection(
                                selected = profile.diet,
                                onSelect = viewModel::setDiet
                            )
                            DailyCaloriesSection(
                                kcal = profile.dailyCalories,
                                onKcalChange = viewModel::setDailyCalories
                            )
                        }
                    }
                } else {
                    AllergenSection(
                        selected = profile.allergens.toSet(),
                        onToggle = viewModel::toggleAllergen
                    )
                    DietSection(selected = profile.diet, onSelect = viewModel::setDiet)
                    DailyCaloriesSection(
                        kcal = profile.dailyCalories,
                        onKcalChange = viewModel::setDailyCalories
                    )
                }

                state.errorMessage?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllergenSection(
    selected: Set<Allergen>,
    onToggle: (Allergen) -> Unit,
    modifier: Modifier = Modifier
) {
    ProfileSectionCard(
        title = stringResource(R.string.profile_allergens),
        icon = Icons.Default.HealthAndSafety,
        modifier = modifier
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Allergen.entries.forEach { allergen ->
                val isSelected = allergen in selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggle(allergen) },
                    label = { Text(allergen.displayName) },
                    shape = AppShapes.compact,
                    colors = profileChipColors(),
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun DietSection(
    selected: Diet,
    onSelect: (Diet) -> Unit,
    modifier: Modifier = Modifier
) {
    ProfileSectionCard(
        title = stringResource(R.string.profile_diet),
        icon = Icons.Default.Restaurant,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Diet.entries.forEach { diet ->
                FilterChip(
                    selected = selected == diet,
                    onClick = { onSelect(diet) },
                    label = { Text(diet.displayName) },
                    leadingIcon = if (selected == diet) {
                        { Icon(Icons.Default.Check, contentDescription = null) }
                    } else null,
                    shape = AppShapes.compact,
                    colors = profileChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    AppSectionCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.content)
        ) {
            SectionHeader(
                title = title,
                icon = icon,
                modifier = Modifier.weight(1f)
            )
            trailingContent?.invoke()
        }
        content()
    }
}

@Composable
fun DailyCaloriesSection(
    kcal: Int,
    onKcalChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var sliderValue by remember(kcal) { mutableFloatStateOf(kcal.toFloat()) }
    val displayedCalories = sliderValue.roundToInt()

    ProfileSectionCard(
        title = stringResource(R.string.profile_calories),
        icon = Icons.Default.LocalFireDepartment,
        modifier = modifier,
        trailingContent = {
            Text(
                text = stringResource(R.string.profile_calories_unit, displayedCalories),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    ) {
        Column {
            Slider(
                value = sliderValue,
                onValueChange = { value ->
                    sliderValue = (value / CALORIE_STEP).roundToInt() * CALORIE_STEP
                },
                onValueChangeFinished = { onKcalChange(displayedCalories) },
                valueRange = MIN_DAILY_CALORIES..MAX_DAILY_CALORIES
            )
        }
    }
}

@Composable
private fun ProfileNotice(
    message: String,
    icon: ImageVector,
    useSecondaryColors: Boolean = false
) {
    val containerColor = if (useSecondaryColors) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (useSecondaryColors) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.control,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(AppSpacing.section),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.content)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun profileChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
)

private const val MIN_DAILY_CALORIES = 1_000f
private const val MAX_DAILY_CALORIES = 4_000f
private const val CALORIE_STEP = 100f
