package com.iccardwallet.app.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iccardwallet.app.data.JsonFileCardStorage
import com.iccardwallet.app.data.WidgetCardResolver
import com.iccardwallet.app.data.WidgetConfig
import com.iccardwallet.app.data.WidgetConfigStore
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.ui.components.OneUiCollapsingScaffold
import com.iccardwallet.app.ui.components.OneUiGroupCard
import com.iccardwallet.app.ui.components.OneUiInsetDivider
import com.iccardwallet.app.ui.components.OneUiPillButton
import com.iccardwallet.app.ui.components.OneUiSectionHeader
import com.iccardwallet.app.ui.components.OneUiSwitchRow
import com.iccardwallet.app.ui.components.formatRelativeScan
import com.iccardwallet.app.ui.components.formatYen
import com.iccardwallet.app.ui.theme.ICCardWalletTheme
import java.io.File
import kotlin.math.roundToInt

class IcCardWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val store = WidgetConfigStore(this)
        val cards = JsonFileCardStorage(File(filesDir, "saved_ic_cards.json")).loadCards()
        val savedConfig = store.load(appWidgetId)
        val initialCardIdm = when {
            savedConfig.cardIdmHex != null -> savedConfig.cardIdmHex
            cards.size == 1 -> cards.first().idmHex
            else -> null
        }

        enableEdgeToEdge()
        setContent {
            ICCardWalletTheme {
                WidgetConfigScreen(
                    cards = cards,
                    initialConfig = savedConfig.copy(cardIdmHex = initialCardIdm),
                    onBack = { finish() },
                    onSave = { config ->
                        store.save(appWidgetId, config)
                        val manager = AppWidgetManager.getInstance(this)
                        IcCardWidgetProvider.updateWidget(this, manager, appWidgetId)
                        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(RESULT_OK, resultValue)
                        finish()
                    },
                )
            }
        }
    }
}

private val OPACITY_PRESETS = listOf(25, 65, 92, 100)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetConfigScreen(
    cards: List<SavedIcCard>,
    initialConfig: WidgetConfig,
    onBack: () -> Unit,
    onSave: (WidgetConfig) -> Unit,
) {
    var selectedCardIdm by remember { mutableStateOf(initialConfig.cardIdmHex) }
    var opacityPercent by remember { mutableIntStateOf(initialConfig.opacityPercent) }
    var useBrandColor by remember { mutableStateOf(initialConfig.useBrandColor) }

    val previewCard = WidgetCardResolver.resolveWidgetCard(cards, selectedCardIdm)

    OneUiCollapsingScaffold(
        title = "Widget settings",
        subtitle = "Customize balance widget",
        onNavigateBack = onBack,
        floatingBar = {
            OneUiPillButton(
                text = "Save widget",
                icon = Icons.Rounded.Check,
                onClick = {
                    onSave(
                        WidgetConfig(
                            cardIdmHex = selectedCardIdm,
                            opacityPercent = opacityPercent,
                            useBrandColor = useBrandColor,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 6.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 16.dp,
            ),
        ) {
            item(key = "preview") {
                OneUiSectionHeader(title = "Preview")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF3A6EA5), Color(0xFF6B4E71), Color(0xFF1F3B4D))
                            )
                        )
                        .padding(18.dp),
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.14f),
                            radius = size.height * 0.45f,
                            center = Offset(size.width * 0.15f, size.height * 0.25f),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.1f),
                            radius = size.height * 0.55f,
                            center = Offset(size.width * 0.85f, size.height * 0.8f),
                        )
                    }
                    WidgetPreviewCard(
                        card = previewCard,
                        opacityPercent = opacityPercent,
                        useBrandColor = useBrandColor,
                    )
                }
            }

            item(key = "card_selection") {
                OneUiSectionHeader(title = "Card to display")
                OneUiGroupCard {
                    CardSelectRow(
                        title = "Most recently scanned card",
                        subtitle = "Automatically updates when you scan any saved card",
                        selected = selectedCardIdm == null,
                        dotColor = MaterialTheme.colorScheme.primary,
                        onClick = { selectedCardIdm = null },
                    )
                    cards.forEach { card ->
                        OneUiInsetDivider(startIndent = 58.dp)
                        CardSelectRow(
                            title = card.nickname,
                            subtitle = "${card.brand.displayName} • ${formatYen(card.balanceYen)}",
                            selected = selectedCardIdm.equals(card.idmHex, ignoreCase = true),
                            dotColor = Color(card.brand.primaryColorHex),
                            onClick = { selectedCardIdm = card.idmHex },
                        )
                    }
                    if (cards.isEmpty()) {
                        OneUiInsetDivider(startIndent = 58.dp)
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Scan a card in the app anytime and it will appear automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "appearance") {
                OneUiSectionHeader(title = "Appearance")
                OneUiGroupCard {
                    OneUiSwitchRow(
                        title = "Use card brand color",
                        subtitle = "Tint widget with the card's Suica/PASMO/ICOCA color instead of One UI surface",
                        checked = useBrandColor,
                        onCheckedChange = { useBrandColor = it },
                    )
                    OneUiInsetDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Background opacity",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$opacityPercent%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = opacityPercent.toFloat(),
                            onValueChange = { value ->
                                opacityPercent = WidgetCardResolver.clampWidgetOpacity(value.roundToInt())
                            },
                            valueRange = WidgetConfig.MIN_OPACITY_PERCENT.toFloat()..WidgetConfig.MAX_OPACITY_PERCENT.toFloat(),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OPACITY_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = opacityPercent == preset,
                                    onClick = { opacityPercent = preset },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    label = { Text("$preset%") },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardSelectRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    dotColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}

@Composable
private fun WidgetPreviewCard(
    card: SavedIcCard?,
    opacityPercent: Int,
    useBrandColor: Boolean,
) {
    val isDark = isSystemInDarkTheme()
    val alpha = (opacityPercent / 100f).coerceIn(0.15f, 1f)
    val useLightSurface = !useBrandColor && !isDark

    val baseBg = when {
        card != null && useBrandColor -> Color(card.brand.primaryColorHex)
        isDark -> Color(0xFF17171A)
        else -> Color.White
    }.copy(alpha = alpha)

    val primaryText = if (useLightSurface) Color(0xFF010102) else Color.White
    val secondaryText = if (useLightSurface) Color(0xFF636366) else Color.White.copy(alpha = 0.85f)
    val brandText = when {
        useLightSurface -> card?.let { Color(it.brand.primaryColorHex) } ?: MaterialTheme.colorScheme.primary
        !useBrandColor && isDark -> Color(0xFF3E91FF)
        else -> Color.White
    }

    Surface(
        color = baseBg,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = card?.brand?.displayName ?: "IC Card Wallet",
                        color = brandText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Contactless,
                    contentDescription = null,
                    tint = primaryText,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column {
                Text(
                    text = card?.nickname ?: "Tokyo Suica",
                    color = secondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = card?.let { formatYen(it.balanceYen) } ?: "¥2,840",
                    color = primaryText,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = card?.let { "Last scanned: ${formatRelativeScan(it.lastScannedAtEpochMillis)}" }
                        ?: "Last scanned: Just now",
                    color = secondaryText,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = card?.maskedIdm() ?: "0114 •••• 8F2A",
                    color = secondaryText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                )
            }
        }
    }
}
