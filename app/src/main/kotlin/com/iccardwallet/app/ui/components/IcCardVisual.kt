package com.iccardwallet.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.ui.theme.ICCardWalletTheme
import com.iccardwallet.app.ui.theme.LowBalanceAmber

@Composable
fun IcCardVisual(
    brand: IcCardBrand,
    nickname: String,
    balanceYen: Int,
    maskedIdm: String,
    subtitleRight: String,
    isDemo: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val primary = Color(brand.primaryColorHex)
    val secondary = Color(brand.secondaryColorHex)
    val accent = Color(brand.accentColorHex)

    val shape = RoundedCornerShape(24.dp)
    val cardModifier = modifier
        .fillMaxWidth()
        .height(198.dp)
        .clip(shape)
        .background(
            brush = Brush.linearGradient(
                colors = listOf(primary, secondary),
                start = Offset(0f, 0f),
                end = Offset(920f, 620f),
            )
        )
        .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }

    Box(modifier = cardModifier) {
        // Samsung Wallet style specular sheen & subtle transit rail motif
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = accent.copy(alpha = 0.14f),
                radius = h * 0.65f,
                center = Offset(w * 0.92f, h * 0.14f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = h * 0.42f,
                center = Offset(w * 0.84f, h * 0.96f),
            )
            val railPath = Path().apply {
                moveTo(0f, h * 0.72f)
                cubicTo(w * 0.35f, h * 0.56f, w * 0.65f, h * 0.88f, w, h * 0.62f)
            }
            drawPath(
                path = railPath,
                color = accent.copy(alpha = 0.24f),
                style = Stroke(width = 5f, cap = StrokeCap.Round),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = brand.displayName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = brand.japaneseName,
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                            )
                        }
                    }

                    if (isDemo) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "DEMO",
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    if (balanceYen < 500) {
                        Surface(
                            color = LowBalanceAmber.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "LOW",
                                color = Color(0xFF2B1D00),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.Contactless,
                    contentDescription = "FeliCa contactless IC card",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(26.dp),
                )
            }

            Column {
                Text(
                    text = nickname.ifBlank { brand.displayName },
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatYen(balanceYen),
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(width = 24.dp, height = 16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.26f))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = maskedIdm,
                        color = Color.White.copy(alpha = 0.86f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    )
                }
                Text(
                    text = subtitleRight,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun IcCardVisualPreview() {
    ICCardWalletTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IcCardVisual(
                brand = IcCardBrand.SUICA,
                nickname = "Tokyo Suica",
                balanceYen = 2840,
                maskedIdm = "0114 •••• 8F2A",
                subtitleRight = "Just now",
                isDemo = false,
            )
            IcCardVisual(
                brand = IcCardBrand.PASMO,
                nickname = "Commuter PASMO",
                balanceYen = 420,
                maskedIdm = "0116 •••• 4C19",
                subtitleRight = "2h ago",
                isDemo = true,
            )
        }
    }
}
