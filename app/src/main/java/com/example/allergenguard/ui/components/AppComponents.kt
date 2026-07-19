package com.example.allergenguard.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.allergenguard.R
import com.example.allergenguard.domain.model.Diet
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.ScanHistoryEntry
import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.theme.AppSpacing
import com.example.allergenguard.theme.AppShapes
import com.example.allergenguard.theme.colors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ProfileSummaryCard(
    profile: UserProfile,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val restrictions = buildList {
        addAll(profile.allergens.map { it.displayName })
    }
    val emptyProfileText = stringResource(R.string.scanner_profile_empty)
    val restrictionsText = buildAnnotatedString {
        if (restrictions.isEmpty() && profile.diet == Diet.NONE) {
            append(emptyProfileText)
            return@buildAnnotatedString
        }
        append(restrictions.joinToString(" · "))
        if (profile.diet != Diet.NONE) {
            if (restrictions.isNotEmpty()) append(" · ")
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            ) {
                append(profile.diet.displayName)
            }
        }
    }

    AppSectionCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = stringResource(R.string.scanner_profile_summary),
                icon = Icons.Default.Person,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onEdit) { Text(stringResource(R.string.action_edit)) }
        }
        Text(
            text = restrictionsText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AppSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AppSpacing.card),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.content),
            content = content
        )
    }
}

@Composable
fun StatusBadge(status: SafetyStatus, modifier: Modifier = Modifier) {
    val palette = status.colors()
    val label = when (status) {
        SafetyStatus.DANGER -> stringResource(R.string.result_danger)
        SafetyStatus.WARNING -> stringResource(R.string.result_warning)
        SafetyStatus.SAFE -> stringResource(R.string.result_safe)
        SafetyStatus.UNKNOWN -> stringResource(R.string.result_unknown)
    }
    Surface(
        modifier = modifier,
        shape = AppShapes.compact,
        color = palette.container,
        contentColor = palette.content
    ) {
        Text(
            label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.content)
    ) {
        Surface(
            modifier = Modifier.size(34.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun HistoryItem(
    entry: ScanHistoryEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFavoriteToggle: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val palette = entry.status.colors()
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = AppShapes.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.content)
            )
            Spacer(modifier = Modifier.width(12.dp))
            if (entry.imageUrl != null) {
                AsyncImage(
                    model = entry.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))
                )
            } else {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.container,
                    contentColor = palette.content
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.History, contentDescription = null)
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
            ) {
                Text(
                    text = entry.productName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusBadge(entry.status)
                Text(
                    text = formatTimestamp(entry.scannedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (onFavoriteToggle != null || onDelete != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    onFavoriteToggle?.let { toggleFavorite ->
                        IconButton(
                            onClick = toggleFavorite,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (entry.isFavorite) {
                                    Icons.Default.Favorite
                                } else {
                                    Icons.Default.FavoriteBorder
                                },
                                contentDescription = stringResource(
                                    if (entry.isFavorite) {
                                        R.string.action_remove_favorite
                                    } else {
                                        R.string.action_add_favorite
                                    }
                                ),
                                tint = if (entry.isFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    onDelete?.let { delete ->
                        IconButton(
                            onClick = delete,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = stringResource(R.string.action_delete)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            Icons.Default.History,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun formatTimestamp(timestamp: Long): String = DateTimeFormatter
    .ofPattern("dd.MM.yyyy, HH:mm")
    .withZone(ZoneId.systemDefault())
    .format(Instant.ofEpochMilli(timestamp))
