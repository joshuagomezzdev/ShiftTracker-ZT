package com.joshuagomez.shifttracker.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joshuagomez.shifttracker.R
import com.joshuagomez.shifttracker.data.model.ShiftPaymentStatus
import com.joshuagomez.shifttracker.data.model.ShiftSummaryRow
import com.joshuagomez.shifttracker.domain.ChartBucket
import com.joshuagomez.shifttracker.domain.PeriodMode
import com.joshuagomez.shifttracker.domain.ShiftCalculator
import com.joshuagomez.shifttracker.ui.theme.HtmlBlue
import com.joshuagomez.shifttracker.ui.theme.HtmlLine
import com.joshuagomez.shifttracker.ui.theme.HtmlMute
import com.joshuagomez.shifttracker.ui.theme.HtmlNavy
import com.joshuagomez.shifttracker.ui.theme.HtmlOk
import com.joshuagomez.shifttracker.ui.theme.HtmlOkBg
import com.joshuagomez.shifttracker.ui.theme.HtmlSoft
import com.joshuagomez.shifttracker.ui.theme.HtmlWarn
import com.joshuagomez.shifttracker.ui.theme.HtmlWarnBg
import java.math.BigDecimal
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

@Composable
fun HtmlCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(padding)) {
            content()
        }
    }
}

@Composable
fun PeriodSelectorBar(
    selectedMode: PeriodMode,
    offset: Int,
    periodLabel: String,
    includeAll: Boolean,
    darkHeader: Boolean,
    onSelectMode: (PeriodMode) -> Unit,
    onStep: (Int) -> Unit
) {
    val modes = if (includeAll) {
        listOf(PeriodMode.DAY, PeriodMode.WEEK, PeriodMode.MONTH, PeriodMode.YEAR, PeriodMode.ALL)
    } else {
        listOf(PeriodMode.DAY, PeriodMode.WEEK, PeriodMode.MONTH, PeriodMode.YEAR)
    }

    val trackBg = if (darkHeader) Color.White.copy(alpha = 0.12f) else Color(0xFFE1E6F1)
    val inactiveFg = if (darkHeader) Color.White.copy(alpha = 0.85f) else HtmlMute
    val navBtnBg = if (darkHeader) Color.White.copy(alpha = 0.14f) else Color.White
    val navBtnFg = if (darkHeader) Color.White else HtmlNavy
    val labelFg = if (darkHeader) Color.White else MaterialTheme.colorScheme.onSurface

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(trackBg)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            modes.forEach { mode ->
                val isSelected = mode == selectedMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) Color.White else Color.Transparent)
                        .clickable { onSelectMode(mode) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.labelEs,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) HtmlNavy else inactiveFg,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val prevEnabled = selectedMode != PeriodMode.ALL
            val nextEnabled = selectedMode != PeriodMode.ALL && offset < 0

            IconButton(
                onClick = { onStep(-1) },
                enabled = prevEnabled,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(navBtnBg.copy(alpha = if (prevEnabled) 1f else 0.4f))
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Periodo anterior",
                    tint = navBtnFg.copy(alpha = if (prevEnabled) 1f else 0.4f)
                )
            }

            Text(
                text = periodLabel,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = labelFg
            )

            IconButton(
                onClick = { onStep(1) },
                enabled = nextEnabled,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(navBtnBg.copy(alpha = if (nextEnabled) 1f else 0.4f))
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Periodo siguiente",
                    tint = navBtnFg.copy(alpha = if (nextEnabled) 1f else 0.4f)
                )
            }
        }
    }
}

@Composable
fun InteractiveIncomeBarChart(
    buckets: List<ChartBucket>,
    selectedIndex: Int?,
    onSelectBucket: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (buckets.isEmpty()) return
    val maxVal = buckets.maxOfOrNull { it.amount.toFloat() }?.coerceAtLeast(1f) ?: 1f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .pointerInput(buckets) {
                detectTapGestures { offset ->
                    val bw = size.width / buckets.size.toFloat()
                    val idx = (offset.x / bw).toInt().coerceIn(0, buckets.lastIndex)
                    onSelectBucket(idx)
                }
            }
    ) {
        val pb = 22.dp.toPx()
        val pt = 8.dp.toPx()
        val chartH = size.height - pb
        val n = buckets.size
        val bw = size.width / n.toFloat()
        val barW = max(3.dp.toPx(), min(24.dp.toPx(), bw * 0.64f))
        val step = ceil(n / 8.0).toInt().coerceAtLeast(1)

        // Baseline
        drawLine(
            color = HtmlLine,
            start = Offset(0f, chartH),
            end = Offset(size.width, chartH),
            strokeWidth = 1.dp.toPx()
        )

        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#667391")
            textSize = 9.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }

        buckets.forEachIndexed { i, b ->
            val v = b.amount.toFloat()
            val h = if (v > 0f) max(3.dp.toPx(), (v / maxVal) * (chartH - pt)) else 2.dp.toPx()
            val x = i * bw + (bw - barW) / 2f
            val color = when {
                selectedIndex == i -> HtmlNavy
                v > 0f -> HtmlBlue
                else -> Color(0xFFCFD6E4)
            }
            val rx = min(5.dp.toPx(), barW / 2f)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, chartH - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(rx, rx)
            )
            if (i % step == 0) {
                drawContext.canvas.nativeCanvas.drawText(
                    b.shortLabel,
                    x + barW / 2f,
                    size.height - 5.dp.toPx(),
                    textPaint
                )
            }
        }
    }
}

@Composable
fun StatusPillBadge(status: ShiftPaymentStatus) {
    val (bg, fg) = when (status) {
        ShiftPaymentStatus.PAID -> HtmlOkBg to HtmlOk
        ShiftPaymentStatus.PARTIAL -> HtmlSoft to HtmlBlue
        ShiftPaymentStatus.PENDING -> HtmlWarnBg to HtmlWarn
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = status.labelEs,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
fun ShiftItemRow(
    row: ShiftSummaryRow,
    currencyCode: String,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val s = row.shift
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (isSelected) HtmlBlue else Color.Transparent)
                        .then(
                            if (!isSelected) Modifier.background(Color(0xFFB9C3D8).copy(alpha = 0.25f))
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ShiftCalculator.formatDayHeader(s.clockInEpochMillis),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val outText = s.clockOutEpochMillis?.let { ShiftCalculator.formatTime(it) } ?: "--:--"
                Text(
                    text = "${ShiftCalculator.formatTime(s.clockInEpochMillis)} – $outText · ${ShiftCalculator.formatDurationLong(row.paidMinutes)}",
                    fontSize = 12.sp,
                    color = HtmlMute,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val tagSuffix = if (s.tags.isNotEmpty()) " · ${s.tags.joinToString(", ")}" else ""
                val manualSuffix = if (s.isManual) " · Manual" else ""
                Text(
                    text = "${row.jobName}$tagSuffix$manualSuffix",
                    fontSize = 12.sp,
                    color = HtmlMute,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = ShiftCalculator.formatMoney(row.grossPayCrc, currencyCode),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPillBadge(status = row.paymentStatus)
            }
        }
    }
}

@Composable
fun BakeryLogoAvatar(
    logoUriString: String?,
    bakeryName: String,
    size: Dp = 44.dp
) {
    val context = LocalContext.current
    val bitmap = remember(logoUriString) {
        if (!logoUriString.isNullOrBlank()) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(logoUriString))?.use {
                    BitmapFactory.decodeStream(it)
                }
            }.getOrNull()
        } else null
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(HtmlBlue),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Logo de $bakeryName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.ic_placeholder_bakery),
                contentDescription = "Logo ShiftTracker",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun EmptyDashedBox(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 26.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            color = HtmlMute,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun CreditFooter() {
    Spacer(modifier = Modifier.height(14.dp))
    Text(
        text = "ShiftTracker · Made by Joshua Gómez",
        fontSize = 11.sp,
        color = Color(0xFF8794B0),
        modifier = Modifier.fillMaxWidth(),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}
