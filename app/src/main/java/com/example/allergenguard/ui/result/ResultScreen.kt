package com.example.allergenguard.ui.result

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.allergenguard.R
import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.ProductDataCompleteness
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.theme.AppSpacing
import com.example.allergenguard.theme.AppShapes
import com.example.allergenguard.theme.colors
import com.example.allergenguard.ui.components.AppSectionCard
import com.example.allergenguard.ui.components.SectionHeader
import com.example.allergenguard.ui.components.formatTimestamp
import java.text.NumberFormat
import kotlin.math.roundToInt

private val ResultDetailShape = RoundedCornerShape(14.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    onNavigateBack: () -> Unit,
    onScanNext: () -> Unit,
    viewModel: ResultViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.result_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    val success = state as? ResultUiState.Success
                    if (success != null) {
                        IconButton(onClick = viewModel::toggleFavorite) {
                            Icon(
                                imageVector = if (success.product.isFavorite) {
                                    Icons.Default.Favorite
                                } else {
                                    Icons.Default.FavoriteBorder
                                },
                                contentDescription = stringResource(
                                    if (success.product.isFavorite) {
                                        R.string.action_remove_favorite
                                    } else {
                                        R.string.action_add_favorite
                                    }
                                )
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = state,
            modifier = Modifier.fillMaxSize().padding(padding),
            transitionSpec = {
                fadeIn(tween(durationMillis = 180)) togetherWith
                    fadeOut(tween(durationMillis = 120))
            },
            contentKey = { it::class },
            label = "result-state"
        ) { current ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (current) {
                ResultUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is ResultUiState.Error -> ErrorContent(
                    message = current.message,
                    onRetry = viewModel::retry,
                    modifier = Modifier.align(Alignment.Center)
                )
                is ResultUiState.Success -> ResultContent(current, onScanNext)
                }
            }
        }
    }
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Text(message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        Button(onClick = onRetry) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_retry))
        }
    }
}

@Composable
private fun ResultContent(state: ResultUiState.Success, onScanNext: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.analysis.status) {
        if (state.analysis.status == SafetyStatus.DANGER) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val expanded = maxWidth >= 840.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.section)
        ) {
            AnimatedVisibility(
                visible = state.notice != null,
                enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(120))
            ) {
                state.notice?.let { NoticeCard(it, state.isStale, state.isRefreshing) }
            }

            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.screen),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(0.9f),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.section)
                    ) {
                        StatusCard(state)
                        ReasonsCard(state)
                        SourceCard(state.product)
                        ResultActions(onScanNext)
                    }
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.section)
                    ) {
                        ProductCard(state.product)
                        NutritionCard(state.product, state.dailyCalories)
                        DisclaimerCard()
                    }
                }
            } else {
                StatusCard(state)
                ReasonsCard(state)
                ProductCard(state.product)
                NutritionCard(state.product, state.dailyCalories)
                SourceCard(state.product)
                DisclaimerCard()
                ResultActions(onScanNext)
            }
        }
    }
}

@Composable
private fun StatusCard(state: ResultUiState.Success) {
    val status = state.analysis.status
    val palette = status.colors()
    val (icon, title) = when (status) {
        SafetyStatus.DANGER -> Icons.Default.Warning to stringResource(R.string.result_summary_danger)
        SafetyStatus.WARNING -> Icons.Default.Info to stringResource(R.string.result_summary_warning)
        SafetyStatus.SAFE -> Icons.Default.CheckCircle to stringResource(R.string.result_summary_safe)
        SafetyStatus.UNKNOWN -> Icons.Default.Info to stringResource(R.string.result_summary_unknown)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = palette.container),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(tween(durationMillis = 180))
            .semantics { liveRegion = LiveRegionMode.Assertive }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.content)
        ) {
            Surface(
                modifier = Modifier.size(84.dp),
                shape = CircleShape,
                color = palette.content.copy(alpha = 0.12f),
                contentColor = palette.content
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(44.dp))
                }
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                state.analysis.message,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.content,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReasonsCard(state: ResultUiState.Success) {
    AppSectionCard {
        SectionHeader(
            title = stringResource(R.string.result_why),
            icon = Icons.Default.HealthAndSafety
        )
        if (state.analysis.matchedAllergens.isNotEmpty()) {
            ReasonText(
                stringResource(
                    R.string.result_allergens,
                    state.analysis.matchedAllergens.joinToString { it.displayName }
                ),
                isError = true
            )
        }
        if (state.analysis.matchedTraces.isNotEmpty()) {
            ReasonText(
                stringResource(
                    R.string.result_traces,
                    state.analysis.matchedTraces.joinToString { it.displayName }
                )
            )
        }
        if (state.analysis.dietWarnings.isNotEmpty()) {
            Text(
                stringResource(R.string.result_diet_notes),
                style = MaterialTheme.typography.labelLarge
            )
            state.analysis.dietWarnings.forEach { ReasonText(it, isError = true) }
        }
        DataCompletenessRow(state.analysis.dataCompleteness)
        state.analysis.dataWarnings.forEach { ReasonText(it) }
    }
}

@Composable
private fun DataCompletenessRow(completeness: ProductDataCompleteness) {
    val visuals = when (completeness) {
        ProductDataCompleteness.COMPLETE -> CompletenessVisuals(
            label = stringResource(R.string.result_data_complete),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        ProductDataCompleteness.PARTIAL -> CompletenessVisuals(
            label = stringResource(R.string.result_data_partial),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        ProductDataCompleteness.LIMITED -> CompletenessVisuals(
            label = stringResource(R.string.result_data_limited),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ResultDetailShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.result_data_completeness),
                style = MaterialTheme.typography.labelLarge
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = visuals.containerColor,
                contentColor = visuals.contentColor
            ) {
                Text(
                    text = visuals.label,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

private data class CompletenessVisuals(
    val label: String,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
private fun ReasonText(text: String, isError: Boolean = false) {
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ResultDetailShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 7.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(contentColor)
            )
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ProductCard(product: Product) {
    AppSectionCard {
        SectionHeader(
            title = stringResource(R.string.result_product),
            icon = Icons.Default.Inventory2
        )
        product.imageUrl?.let { url ->
            SubcomposeAsyncImage(
                model = url,
                contentDescription = stringResource(R.string.result_image_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp)),
                loading = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                },
                error = {
                    Box(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.result_image_error))
                    }
                },
                success = { SubcomposeAsyncImageContent() }
            )
        }
        Text(product.name, style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.result_barcode, product.barcode),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider()
        Text(stringResource(R.string.result_ingredients), style = MaterialTheme.typography.labelLarge)
        Text(
            product.ingredients.ifBlank { stringResource(R.string.result_no_ingredients) },
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun NutritionCard(product: Product, dailyCalories: Int) {
    val macroNutrients = listOfNotNull(
        product.proteins?.let {
            NutritionMetric(
                label = stringResource(R.string.nutrition_protein),
                amount = it,
                unit = "g",
                accent = NutritionAccent.PROTEIN
            )
        },
        product.carbohydrates?.let {
            NutritionMetric(
                label = stringResource(R.string.nutrition_carbohydrates),
                amount = it,
                unit = "g",
                accent = NutritionAccent.CARBOHYDRATES
            )
        },
        product.fats?.let {
            NutritionMetric(
                label = stringResource(R.string.nutrition_fat),
                amount = it,
                unit = "g",
                accent = NutritionAccent.FAT
            )
        }
    )
    val energy = product.kcal?.let {
        EnergyMetric(
            amount = it,
            dailyRatio = if (dailyCalories > 0) it / dailyCalories.toDouble() else 0.0
        )
    }
    if (macroNutrients.isEmpty() && energy == null) return

    AppSectionCard {
        SectionHeader(
            title = stringResource(R.string.result_nutrition),
            icon = Icons.Default.Restaurant
        )
        if (macroNutrients.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                macroNutrients.forEach { metric ->
                    NutritionMetricItem(
                        metric = metric,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        energy?.let { EnergyMetricItem(it) }
    }
}

private data class NutritionMetric(
    val label: String,
    val amount: Double,
    val unit: String,
    val accent: NutritionAccent
)

private enum class NutritionAccent {
    PROTEIN,
    CARBOHYDRATES,
    FAT
}

private data class EnergyMetric(
    val amount: Double,
    val dailyRatio: Double
)

@Composable
private fun NutritionMetricItem(
    metric: NutritionMetric,
    modifier: Modifier = Modifier
) {
    val accentColor = when (metric.accent) {
        NutritionAccent.PROTEIN -> MaterialTheme.colorScheme.primary
        NutritionAccent.CARBOHYDRATES -> MaterialTheme.colorScheme.secondary
        NutritionAccent.FAT -> MaterialTheme.colorScheme.tertiary
    }
    val progress by animateFloatAsState(
        targetValue = (metric.amount / 100.0).coerceIn(0.0, 1.0).toFloat(),
        animationSpec = tween(durationMillis = 650),
        label = "macroNutrientProgress"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(80.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(color = accentColor.copy(alpha = 0.06f))
                drawArc(
                    color = accentColor.copy(alpha = 0.20f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = progress * 360f,
                    useCenter = false,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = "${formatNutritionAmount(metric.amount)} ${metric.unit}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = metric.label,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EnergyMetricItem(metric: EnergyMetric) {
    val progress by animateFloatAsState(
        targetValue = metric.dailyRatio.coerceIn(0.0, 1.0).toFloat(),
        animationSpec = tween(durationMillis = 650),
        label = "energyProgress"
    )
    val percentage = (metric.dailyRatio.coerceAtLeast(0.0) * 100).roundToInt()
    val progressColor = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val trackColor = contentColor.copy(alpha = 0.14f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor.copy(alpha = 0.62f),
        contentColor = contentColor,
        border = BorderStroke(1.dp, progressColor.copy(alpha = 0.20f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.nutrition_energy),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${formatNutritionAmount(metric.amount)} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.72f)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$percentage%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = progressColor
                    )
                    Text(
                        text = stringResource(R.string.nutrition_daily_goal_share),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.72f)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(trackColor)
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(progressColor)
                )
            }
        }
    }
}

private fun formatNutritionAmount(value: Double): String = NumberFormat
    .getNumberInstance()
    .apply { maximumFractionDigits = 1 }
    .format(value)

@Composable
private fun SourceCard(product: Product) {
    AppSectionCard {
        SectionHeader(
            title = stringResource(R.string.result_data_source),
            icon = Icons.Default.Cloud
        )
        Text(stringResource(R.string.result_source), style = MaterialTheme.typography.bodyMedium)
        product.lastUpdated?.let {
            Text(
                stringResource(R.string.result_updated, formatTimestamp(it)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun DisclaimerCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = AppShapes.card,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AppSpacing.section),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.content)
        ) {
            Icon(
                Icons.Default.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                stringResource(R.string.result_disclaimer),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun NoticeCard(message: String, isStale: Boolean, isRefreshing: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().animateContentSize(tween(durationMillis = 180))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
            } else if (isStale) {
                Icon(Icons.Default.Info, contentDescription = null)
                Spacer(Modifier.width(10.dp))
            }
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ResultActions(onScanNext: () -> Unit) {
    Button(
        onClick = onScanNext,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    ) {
        Icon(Icons.Default.Refresh, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.action_scan_next))
    }
}
