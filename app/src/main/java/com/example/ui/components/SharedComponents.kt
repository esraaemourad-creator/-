package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.Classroom
import com.example.ui.theme.BrandColorKey

@Composable
fun StudentAvatarBadge(
  name: String,
  colorKey: String,
  size: Dp = 44.dp,
  badgeText: String? = null,
) {
  val accent = BrandColorKey.fromKey(colorKey).color
  val initial = name.trim().firstOrNull()?.toString() ?: "ط"
  Box(contentAlignment = Alignment.Center) {
    Box(
      modifier = Modifier
        .size(size)
        .clip(CircleShape)
        .background(accent.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = initial,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = accent,
      )
    }
    if (badgeText != null) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .size(20.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
fun ClassroomChipSelector(
  classrooms: List<Classroom>,
  selectedClassroomId: String?,
  onSelect: (String?) -> Unit,
  includeAllOption: Boolean = false,
  allLabel: String = "جميع الفصول",
) {
  LazyRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(horizontal = 16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    if (includeAllOption) {
      item(key = "all_classes") {
        FilterChip(
          selected = selectedClassroomId == null,
          onClick = { onSelect(null) },
          label = { Text(allLabel, maxLines = 1) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
          ),
        )
      }
    }
    items(classrooms, key = { it.id }) { classroom ->
      val isSelected = selectedClassroomId == classroom.id
      FilterChip(
        selected = isSelected,
        onClick = { onSelect(classroom.id) },
        label = {
          Text(
            text = classroom.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(
                if (isSelected) MaterialTheme.colorScheme.secondary
                else BrandColorKey.fromKey(classroom.colorKey).color
              ),
          )
        },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = MaterialTheme.colorScheme.primary,
          selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
      )
    }
  }
}

@Composable
fun QuickPointPill(
  label: String,
  containerColor: Color,
  contentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scale by animateFloatAsState(
    targetValue = 1f,
    animationSpec = spring(dampingRatio = 0.55f),
    label = "point_scale",
  )
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .scale(scale)
      .clip(RoundedCornerShape(12.dp))
      .background(containerColor)
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = contentColor,
      maxLines = 1,
    )
  }
}

@Composable
fun EmptyStateCard(
  title: String,
  subtitle: String,
  icon: ImageVector = Icons.Rounded.School,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
      Box(
        modifier = Modifier
          .size(68.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(34.dp),
        )
      }
      Spacer(Modifier.height(16.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(18.dp))
        Button(
          onClick = onAction,
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun ErrorBannerCard(message: String, modifier: Modifier = Modifier) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.errorContainer,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(14.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onErrorContainer,
      )
      Spacer(Modifier.width(10.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
    }
  }
}

@Composable
fun LoadingPanel(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(48.dp),
    contentAlignment = Alignment.Center,
  ) {
    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
  }
}
