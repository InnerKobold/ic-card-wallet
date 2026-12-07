package com.iccardwallet.app.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iccardwallet.app.model.IcTransaction
import com.iccardwallet.app.model.TransactionCategory
import com.iccardwallet.app.ui.theme.PositiveDeltaDark
import com.iccardwallet.app.ui.theme.PositiveDeltaLight

@Composable
fun TransactionRow(
    transaction: IcTransaction,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val positiveColor = if (isDark) PositiveDeltaDark else PositiveDeltaLight
    val (icon, iconTint, containerColor) = categoryVisuals(transaction.category)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = containerColor,
            shape = CircleShape,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = transaction.actionLabel,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = transaction.actionLabel,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val secondaryParts = buildList {
                if (!transaction.locationHint.isNullOrBlank()) {
                    add(transaction.locationHint)
                } else {
                    add(transaction.terminalLabel)
                }
                add(formatIsoDate(transaction.dateIso))
                if (!transaction.timeText.isNullOrBlank()) {
                    add(transaction.timeText)
                }
            }
            Text(
                text = secondaryParts.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(horizontalAlignment = Alignment.End) {
            val delta = transaction.deltaYen
            if (delta != null) {
                val deltaColor = when {
                    delta > 0 -> positiveColor
                    delta < 0 -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = formatSignedYen(delta),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = deltaColor,
                )
                Text(
                    text = "Bal ${formatYen(transaction.balanceYen)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = formatYen(transaction.balanceYen),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Balance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun categoryVisuals(category: TransactionCategory): Triple<ImageVector, Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    return when (category) {
        TransactionCategory.TRAIN -> Triple(
            Icons.Rounded.Train,
            scheme.primary,
            scheme.primaryContainer,
        )
        TransactionCategory.BUS -> Triple(
            Icons.Rounded.DirectionsBus,
            if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
            if (isDark) Color(0xFF0C354D) else Color(0xFFE0F2FE),
        )
        TransactionCategory.TOP_UP -> Triple(
            Icons.Rounded.AddCard,
            if (isDark) PositiveDeltaDark else PositiveDeltaLight,
            if (isDark) Color(0xFF0D382B) else Color(0xFFD1FAE5),
        )
        TransactionCategory.SHOPPING -> Triple(
            Icons.Rounded.ShoppingBag,
            if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
            if (isDark) Color(0xFF42220B) else Color(0xFFFFEDD5),
        )
        TransactionCategory.VENDING -> Triple(
            Icons.Rounded.LocalCafe,
            if (isDark) Color(0xFFD8B4FE) else Color(0xFF7E22CE),
            if (isDark) Color(0xFF2D1844) else Color(0xFFF3E8FF),
        )
        TransactionCategory.ADJUSTMENT -> Triple(
            Icons.Rounded.Tune,
            scheme.onSurfaceVariant,
            scheme.surfaceContainer,
        )
        TransactionCategory.ISSUE -> Triple(
            Icons.Rounded.CreditCard,
            scheme.primary,
            scheme.primaryContainer,
        )
        TransactionCategory.OTHER -> Triple(
            Icons.AutoMirrored.Rounded.ReceiptLong,
            scheme.onSurfaceVariant,
            scheme.surfaceContainer,
        )
    }
}
