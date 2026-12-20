package com.joshuagomez.shifttracker.ui.screens

import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.background
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.clickable
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.Arrangement
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.Box
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.Column
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.PaddingValues
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.Row
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.Spacer
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.fillMaxSize
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.fillMaxWidth
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.height
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.offset
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.padding
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.size
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.statusBarsPadding
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.layout.width
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.lazy.LazyColumn
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.lazy.items
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.shape.RoundedCornerShape
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.foundation.text.KeyboardOptions
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material.icons.Icons
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material.icons.filled.AccessTime
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material.icons.filled.ArrowDownward
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material.icons.filled.ArrowUpward
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.AlertDialog
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.Button
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.ButtonDefaults
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.DropdownMenu
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.DropdownMenuItem
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.Icon
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.MaterialTheme
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.OutlinedButton
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.OutlinedTextField
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.Text
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.material3.TextButton
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.runtime.Composable
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.runtime.getValue
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.runtime.mutableIntStateOf
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.runtime.mutableStateOf
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.runtime.remember
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.runtime.setValue
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.Alignment
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.Modifier
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.draw.clip
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.draw.drawBehind
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.geometry.Offset
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.graphics.Brush
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.graphics.Color
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.text.font.FontWeight
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.text.input.KeyboardType
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.unit.dp
import com.joshuagomez.shifttracker.ui.theme.HtmlBg
import androidx.compose.ui.unit.sp
import com.joshuagomez.shifttracker.data.model.ShiftSummaryRow
import com.joshuagomez.shifttracker.domain.PeriodMode
import com.joshuagomez.shifttracker.domain.ShiftCalculator
import com.joshuagomez.shifttracker.ui.components.BakeryLogoAvatar
import com.joshuagomez.shifttracker.ui.components.CreditFooter
import com.joshuagomez.shifttracker.ui.components.EmptyDashedBox
import com.joshuagomez.shifttracker.ui.components.HtmlCard
import com.joshuagomez.shifttracker.ui.components.InteractiveIncomeBarChart
import com.joshuagomez.shifttracker.ui.components.PeriodSelectorBar
import com.joshuagomez.shifttracker.ui.components.ShiftItemRow
import com.joshuagomez.shifttracker.ui.theme.HtmlAmberBorder
import com.joshuagomez.shifttracker.ui.theme.HtmlBlue
import com.joshuagomez.shifttracker.ui.theme.HtmlErr
import com.joshuagomez.shifttracker.ui.theme.HtmlMute
import com.joshuagomez.shifttracker.ui.theme.HtmlNavy
import com.joshuagomez.shifttracker.ui.theme.HtmlNavy2
import com.joshuagomez.shifttracker.ui.theme.HtmlOk
import com.joshuagomez.shifttracker.ui.theme.HtmlOkBg
import com.joshuagomez.shifttracker.ui.theme.HtmlSoft
import com.joshuagomez.shifttracker.ui.viewmodel.ShiftUiState
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun DashboardScreen(
    state: ShiftUiState,
    onSelectPeriodMode: (PeriodMode) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onSelectJob: (String) -> Unit,
    onClockIn: () -> Unit,
    onClockOut: (unpaidBreakMinutes: Int, notes: String, fixedEndMillis: Long) -> Unit,
    onOpenManualShift: () -> Unit,
    onOpenShiftDetail: (ShiftSummaryRow) -> Unit,
    onOpenPendingShifts: () -> Unit,
    onGoAllShifts: () -> Unit,
    onOpenAguinaldo: () -> Unit
) {
    val cur = state.settings.currencyCode
    val isWorking = state.activeShift != null

    // Cálculo del periodo actual y periodo anterior (como en vHome de HTML)
    val (sCur, eCur) = ShiftCalculator.periodBoundsMillis(state.homePeriodMode, state.homePeriodOffset, state.nowMillis)
    val (sPrev, ePrev) = ShiftCalculator.periodBoundsMillis(state.homePeriodMode, state.homePeriodOffset - 1, state.nowMillis)

    val curRows = state.shiftRows.filter { it.shift.clockInEpochMillis in sCur until eCur }
    val prevRows = state.shiftRows.filter { it.shift.clockInEpochMillis in sPrev until ePrev }

    var curGross = curRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.grossPayCrc) }
    var curPaid = curRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.paidAmount) }
    var curPend = curRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.balanceDue) }
    var curMins = curRows.sumOf { it.paidMinutes }
    var curPaidMins = curRows.sumOf { r ->
        if (r.grossPayCrc > BigDecimal.ZERO) {
            (r.paidMinutes * r.paidAmount.toDouble() / r.grossPayCrc.toDouble()).toLong()
        } else r.paidMinutes
    }

    // Incluye el turno activo si cae dentro del periodo visible
    state.activeShift?.let { active ->
        if (active.clockInEpochMillis in sCur until eCur) {
            val g = ShiftCalculator.calculateGrossPay(active, state.settings, state.nowMillis)
            val m = ShiftCalculator.paidMinutes(active, state.nowMillis)
            curGross = curGross.add(g)
            curPend = curPend.add(g)
            curMins += m
        }
    }

    val prevGross = prevRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.grossPayCrc) }
    val prevMins = prevRows.sumOf { it.paidMinutes }

    val diffGross = curGross.subtract(prevGross)
    val diffHours = (curMins - prevMins) / 60.0
    val periodDeductions = state.deductions
        .filter { it.dateEpochMillis in sCur until eCur }
        .fold(BigDecimal.ZERO) { acc, d -> acc.add(d.amountCrc) }
    val netPeriod = curGross.subtract(periodDeductions)

    val buckets = remember(state.homePeriodMode, state.homePeriodOffset, state.completedShifts, state.settings) {
        ShiftCalculator.buildChartBuckets(state.homePeriodMode, state.homePeriodOffset, state.completedShifts, state.settings, state.nowMillis)
    }
    var selectedBarIdx by remember(state.homePeriodMode, state.homePeriodOffset) { mutableStateOf<Int?>(null) }

    // Contador de 5 toques en el logo ShiftTracker para desbloquear Aguinaldo (igual que HTML)
    var brandTapCount by remember { mutableIntStateOf(0) }

    // Diálogo CLOCK OUT con hora fijada exactamente al pulsar el botón (igual que HTML)
    var clockOutFixedMillis by remember { mutableStateOf<Long?>(null) }
    if (clockOutFixedMillis != null && state.activeShift != null) {
        val fixedEnd = clockOutFixedMillis!!
        val active = state.activeShift
        val totalMins = ((fixedEnd - active.clockInEpochMillis) / 60_000L).coerceAtLeast(0L)
        var breakText by remember { mutableStateOf("0") }
        var noteText by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        val breakInt = breakText.toIntOrNull() ?: 0
        val paidMins = (totalMins - breakInt).coerceAtLeast(0L)
        val previewGross = ShiftCalculator.calculateGrossPay(
            active.copy(isActive = false, clockOutEpochMillis = fixedEnd, unpaidBreakMinutes = breakInt),
            state.settings
        )

        AlertDialog(
            onDismissRequest = { clockOutFixedMillis = null },
            title = { Text("CLOCK OUT", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(HtmlSoft)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "CLOCK IN ${ShiftCalculator.formatTime(active.clockInEpochMillis)} → CLOCK OUT ${ShiftCalculator.formatTime(fixedEnd)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HtmlNavy
                        )
                    }
                    OutlinedTextField(
                        value = breakText,
                        onValueChange = { breakText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Descanso no pagado (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(100) },
                        label = { Text("Nota (opcional)") },
                        placeholder = { Text("Ej. Producción y cierre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Duración ${ShiftCalculator.formatDurationLong(paidMins)} · Monto ${ShiftCalculator.formatMoney(previewGross, cur)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (errorMsg != null) {
                        Text(text = errorMsg!!, color = HtmlErr, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (totalMins >= 1L && breakInt >= totalMins) {
                            errorMsg = "El descanso debe ser menor que la duración del turno."
                            return@Button
                        }
                        clockOutFixedMillis = null
                        onClockOut(breakInt, noteText, fixedEnd)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlErr, contentColor = Color.White)
                ) {
                    Text("Confirmar CLOCK OUT", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { clockOutFixedMillis = null }) { Text("Cancelar") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. HERO NAVY GRADIENT HEADER (idéntico al HTML .hero)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                    .background(Brush.linearGradient(listOf(HtmlNavy, HtmlNavy2)))
                    .statusBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 56.dp)
            ) {
                // Top brand row + Panadería/Empleado
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.clickable {
                            brandTapCount++
                            if (brandTapCount >= 5) {
                                brandTapCount = 0
                                onOpenAguinaldo()
                            }
                        }
                    ) {
                        BakeryLogoAvatar(
                            logoUriString = state.settings.logoUriString,
                            bakeryName = state.settings.bakeryName,
                            size = 36.dp
                        )
                        Column {
                            Text(
                                text = "ShiftTracker",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "${state.settings.bakeryName} · ${state.settings.employeeName}",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Text(
                        text = ShiftCalculator.formatDayHeader(state.nowMillis),
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                PeriodSelectorBar(
                    selectedMode = state.homePeriodMode,
                    offset = state.homePeriodOffset,
                    periodLabel = ShiftCalculator.periodLabel(state.homePeriodMode, state.homePeriodOffset, state.nowMillis),
                    includeAll = false,
                    darkHeader = true,
                    onSelectMode = onSelectPeriodMode,
                    onStep = onStepPeriod
                )

                Text(
                    text = "Ganado en el periodo",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = ShiftCalculator.formatMoney(curGross, cur),
                    color = Color.White,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp
                )

                // Comparativa contra periodo anterior
                val isUp = diffGross >= BigDecimal.ZERO
                val pctText = if (prevGross > BigDecimal.ZERO) {
                    val pct = diffGross.abs().multiply(BigDecimal(100)).divide(prevGross, 0, RoundingMode.HALF_UP)
                    " (${if (isUp) "+" else "−"}$pct%)"
                } else ""
                val signStr = if (isUp) "+" else "−"
                val hSignStr = if (diffHours >= 0.0) "+" else "−"

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isUp) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = if (isUp) Color(0xFF7DF0C0) else Color(0xFFFFA3A8),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$signStr${ShiftCalculator.formatMoney(diffGross.abs(), cur)}$pctText · $hSignStr${String.format("%.1f", kotlin.math.abs(diffHours))} h",
                        color = if (isUp) Color(0xFF7DF0C0) else Color(0xFFFFA3A8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Periodo anterior: ${ShiftCalculator.formatMoney(prevGross, cur)} · ${ShiftCalculator.formatHoursShort(prevMins)}\n" +
                        "${ShiftCalculator.formatHoursShort(curMins)} trabajadas · Deducciones ${ShiftCalculator.formatMoney(periodDeductions, cur)} · Neto ${ShiftCalculator.formatMoney(netPeriod, cur)}",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // 2. STACK FLOTANTE SOBRE EL HERO (-34.dp)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-34).dp)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tarjeta del Reloj CLOCK IN / CLOCK OUT
                HtmlCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (isWorking) HtmlOkBg else HtmlBg)
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (isWorking) "Turno activo" else "Sin turno activo",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isWorking) HtmlOk else HtmlMute
                            )
                        }

                        if (!isWorking && state.jobs.size > 1) {
                            var jobMenuOpen by remember { mutableStateOf(false) }
                            val curJob = state.jobs.find { it.id == state.settings.selectedJobId } ?: state.jobs.first()
                            Box {
                                OutlinedButton(
                                    onClick = { jobMenuOpen = true },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(curJob.name, fontSize = 12.sp, maxLines = 1)
                                }
                                DropdownMenu(expanded = jobMenuOpen, onDismissRequest = { jobMenuOpen = false }) {
                                    state.jobs.forEach { j ->
                                        DropdownMenuItem(
                                            text = { Text(j.name) },
                                            onClick = {
                                                jobMenuOpen = false
                                                onSelectJob(j.id)
                                            }
                                        )
                                    }
                                }
                            }
                        } else if (isWorking && state.activeShift != null) {
                            val activeJobName = state.jobs.find { it.id == state.activeShift.jobId }?.name ?: "General"
                            Text(text = activeJobName, fontSize = 12.sp, color = HtmlMute)
                        }
                    }

                    Text(
                        text = ShiftCalculator.formatHms(state.activeElapsedSeconds),
                        fontSize = 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 6.dp)
                    )

                    Text(
                        text = if (state.activeShift != null) {
                            "CLOCK IN: ${ShiftCalculator.formatDayHeader(state.activeShift.clockInEpochMillis)} · ${ShiftCalculator.formatTime(state.activeShift.clockInEpochMillis)}"
                        } else {
                            "Pulsa CLOCK IN para registrar tu entrada."
                        },
                        fontSize = 12.sp,
                        color = HtmlMute,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 12.dp)
                    )

                    Button(
                        onClick = {
                            if (!isWorking) {
                                onClockIn()
                            } else {
                                clockOutFixedMillis = System.currentTimeMillis()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(70.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isWorking) HtmlErr else HtmlBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (isWorking) "CLOCK OUT" else "CLOCK IN",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                            letterSpacing = 1.5.sp
                        )
                    }

                    TextButton(
                        onClick = onOpenManualShift,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 4.dp)
                    ) {
                        Text(
                            text = "Añadir turno manual",
                            color = HtmlBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                // Tarjeta Gráfico de Barras Interactivo
                HtmlCard {
                    Text(
                        text = "Ingresos por ${if (state.homePeriodMode == PeriodMode.YEAR) "mes" else "día"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    InteractiveIncomeBarChart(
                        buckets = buckets,
                        selectedIndex = selectedBarIdx,
                        onSelectBucket = { selectedBarIdx = it }
                    )
                    val selectedBucket = selectedBarIdx?.let { buckets.getOrNull(it) }
                    val caption = if (selectedBucket != null) {
                        "${selectedBucket.fullLabel} · ${ShiftCalculator.formatMoney(selectedBucket.amount, cur)}"
                    } else {
                        "Toca una barra para ver el monto${if (state.homePeriodMode == PeriodMode.DAY) " · se muestran los últimos 7 días" else ""}"
                    }
                    Text(
                        text = caption,
                        fontSize = 12.sp,
                        fontWeight = if (selectedBucket != null) FontWeight.Bold else FontWeight.Normal,
                        color = HtmlMute,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                // Tarjetas gemelas Pagado vs Pendiente de pago
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HtmlCard(
                        modifier = Modifier
                            .weight(1f)
                            .drawBehind {
                                drawLine(
                                    color = HtmlOk,
                                    start = Offset(0f, 0f),
                                    end = Offset(0f, size.height),
                                    strokeWidth = 4.dp.toPx()
                                )
                            },
                        padding = 14.dp
                    ) {
                        Text("Pagado", fontSize = 12.sp, color = HtmlMute)
                        Text(
                            text = ShiftCalculator.formatMoney(curPaid, cur),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(ShiftCalculator.formatHoursShort(curPaidMins), fontSize = 12.sp, color = HtmlMute)
                    }

                    HtmlCard(
                        modifier = Modifier
                            .weight(1f)
                            .drawBehind {
                                drawLine(
                                    color = HtmlAmberBorder,
                                    start = Offset(0f, 0f),
                                    end = Offset(0f, size.height),
                                    strokeWidth = 4.dp.toPx()
                                )
                            },
                        padding = 14.dp
                    ) {
                        Text("Pendiente de pago", fontSize = 12.sp, color = HtmlMute)
                        Text(
                            text = ShiftCalculator.formatMoney(curPend, cur),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            ShiftCalculator.formatHoursShort((curMins - curPaidMins).coerceAtLeast(0L)),
                            fontSize = 12.sp,
                            color = HtmlMute
                        )
                    }
                }

                // Acceso directo a Turnos Pendientes
                HtmlCard(modifier = Modifier.clickable(onClick = onOpenPendingShifts)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${state.pendingShiftCount} ",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = HtmlNavy
                            )
                            Text(
                                text = "${if (state.pendingShiftCount == 1) "turno pendiente" else "turnos pendientes"} de pago",
                                fontSize = 15.sp,
                                color = HtmlNavy
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = HtmlNavy
                        )
                    }
                }

                // Encabezado Turnos Recientes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Turnos recientes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    TextButton(onClick = onGoAllShifts) {
                        Text("Ver todos", color = HtmlBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                val recentRows = state.shiftRows.take(5)
                if (recentRows.isEmpty()) {
                    EmptyDashedBox("Aún no hay turnos. Pulsa CLOCK IN para registrar tu entrada o añade uno manualmente.")
                } else {
                    recentRows.forEach { row ->
                        ShiftItemRow(
                            row = row,
                            currencyCode = cur,
                            selectionMode = false,
                            isSelected = false,
                            onClick = { onOpenShiftDetail(row) }
                        )
                    }
                }

                CreditFooter()
            }
        }
    }
}
