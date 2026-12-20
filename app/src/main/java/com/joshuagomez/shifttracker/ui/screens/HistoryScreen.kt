package com.joshuagomez.shifttracker.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joshuagomez.shifttracker.data.model.DeductionCategory
import com.joshuagomez.shifttracker.data.model.JobEntity
import com.joshuagomez.shifttracker.data.model.ShiftEntity
import com.joshuagomez.shifttracker.data.model.ShiftSummaryRow
import com.joshuagomez.shifttracker.domain.PeriodMode
import com.joshuagomez.shifttracker.domain.ShiftCalculator
import com.joshuagomez.shifttracker.ui.components.CreditFooter
import com.joshuagomez.shifttracker.ui.components.EmptyDashedBox
import com.joshuagomez.shifttracker.ui.components.HtmlCard
import com.joshuagomez.shifttracker.ui.components.PeriodSelectorBar
import com.joshuagomez.shifttracker.ui.components.ShiftItemRow
import com.joshuagomez.shifttracker.ui.components.StatusPillBadge
import com.joshuagomez.shifttracker.ui.theme.HtmlBlue
import com.joshuagomez.shifttracker.ui.theme.HtmlErr
import com.joshuagomez.shifttracker.ui.theme.HtmlErrBg
import com.joshuagomez.shifttracker.ui.theme.HtmlMute
import com.joshuagomez.shifttracker.ui.theme.HtmlNavy
import com.joshuagomez.shifttracker.ui.theme.HtmlOk
import com.joshuagomez.shifttracker.ui.theme.HtmlSoft
import com.joshuagomez.shifttracker.ui.theme.HtmlWarn
import com.joshuagomez.shifttracker.ui.viewmodel.ShiftStatusFilter
import com.joshuagomez.shifttracker.ui.viewmodel.ShiftUiState
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

@Composable
fun HistoryScreen(
    state: ShiftUiState,
    externalDetailRow: ShiftSummaryRow?,
    onConsumeExternalDetail: () -> Unit,
    openAddInitially: Boolean,
    onConsumeOpenAddInitially: () -> Unit,
    onSelectPeriodMode: (PeriodMode) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onSelectStatusFilter: (ShiftStatusFilter) -> Unit,
    onSelectTagFilter: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleGroupByTag: () -> Unit,
    onToggleSelectionMode: () -> Unit,
    onToggleShiftSelection: (Long) -> Unit,
    onSelectAllVisible: (List<Long>) -> Unit,
    onMarkShiftsPaid: (Set<Long>) -> Unit,
    onDeleteShifts: (List<ShiftEntity>) -> Unit,
    onAddShift: (Long, Long, Int, BigDecimal, String, String, List<String>, BigDecimal?, DeductionCategory, String) -> Unit,
    onUpdateShift: (Long, Long, Long, Int, BigDecimal, String, String, List<String>) -> Unit,
    onExportWeeklyXlsx: (LocalDate) -> Unit,
    onExportMonthlyXlsx: (LocalDate) -> Unit
) {
    val cur = state.settings.currencyCode
    val zone = ShiftCalculator.zoneId()
    val (sMillis, eMillis) = ShiftCalculator.periodBoundsMillis(state.historyPeriodMode, state.historyPeriodOffset, state.nowMillis)

    val filteredRows = remember(
        state.shiftRows,
        sMillis,
        eMillis,
        state.historyStatusFilter,
        state.historyTagFilter,
        state.historySearchQuery
    ) {
        val q = state.historySearchQuery.trim().lowercase()
        state.shiftRows.filter { r ->
            val inPeriod = r.shift.clockInEpochMillis in sMillis until eMillis
            val matchStatus = when (state.historyStatusFilter) {
                ShiftStatusFilter.ALL -> true
                ShiftStatusFilter.PENDING -> r.balanceDue >= BigDecimal("0.01")
                ShiftStatusFilter.PAID -> r.balanceDue < BigDecimal("0.01")
            }
            val matchTag = state.historyTagFilter.isEmpty() || state.historyTagFilter in r.shift.tags
            val matchQuery = if (q.isEmpty()) true else {
                val blob = "${ShiftCalculator.formatDate(r.shift.clockInEpochMillis)} ${ShiftCalculator.formatShortDate(r.shift.clockInEpochMillis)} ${r.shift.notes} ${r.jobName} ${r.shift.tags.joinToString(" ")}".lowercase()
                q in blob
            }
            inPeriod && matchStatus && matchTag && matchQuery
        }
    }

    var detailRow by remember(externalDetailRow) { mutableStateOf(externalDetailRow) }
    if (externalDetailRow != null) onConsumeExternalDetail()

    var showAddForm by remember(openAddInitially) { mutableStateOf(openAddInitially) }
    if (openAddInitially) onConsumeOpenAddInitially()

    var editingRow by remember { mutableStateOf<ShiftSummaryRow?>(null) }
    var confirmDeleteList by remember { mutableStateOf<List<ShiftEntity>?>(null) }
    var confirmBatchPay by remember { mutableStateOf(false) }

    // Modal de Detalle de Turno (idéntico a shiftSheet en HTML)
    detailRow?.let { row ->
        val freshRow = state.shiftRows.find { it.shift.id == row.shift.id } ?: row
        val s = freshRow.shift
        AlertDialog(
            onDismissRequest = { detailRow = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(freshRow.jobName, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text(ShiftCalculator.formatDayHeader(s.clockInEpochMillis), fontSize = 12.sp, color = HtmlMute)
                    }
                    StatusPillBadge(freshRow.paymentStatus)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = ShiftCalculator.formatMoney(freshRow.grossPayCrc, cur),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    KeyValueRow("CLOCK IN", ShiftCalculator.formatTime(s.clockInEpochMillis))
                    KeyValueRow("CLOCK OUT", s.clockOutEpochMillis?.let { ShiftCalculator.formatTime(it) } ?: "--:--")
                    KeyValueRow(
                        "Horas trabajadas",
                        ShiftCalculator.formatDurationLong(freshRow.paidMinutes) +
                            if (s.unpaidBreakMinutes > 0) " (descanso ${s.unpaidBreakMinutes} min)" else ""
                    )
                    KeyValueRow("Tarifa", "${ShiftCalculator.formatMoney(s.hourlyRateCrc, cur)} / h")
                    KeyValueRow("Pagado", ShiftCalculator.formatMoney(freshRow.paidAmount, cur))
                    KeyValueRow("Pendiente", ShiftCalculator.formatMoney(freshRow.balanceDue, cur))
                    if (freshRow.deductionsCrc > BigDecimal.ZERO) {
                        KeyValueRow("Deducciones", ShiftCalculator.formatMoney(freshRow.deductionsCrc, cur))
                    }
                    if (s.tags.isNotEmpty()) KeyValueRow("Etiquetas", s.tags.joinToString(", "))
                    if (s.notes.isNotBlank()) KeyValueRow("Nota", s.notes)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        detailRow = null
                        editingRow = freshRow
                    }) {
                        Text("Editar")
                    }
                    if (freshRow.balanceDue >= BigDecimal("0.01")) {
                        Button(
                            onClick = {
                                detailRow = null
                                onMarkShiftsPaid(setOf(s.id))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue)
                        ) {
                            Text("Marcar pagado")
                        }
                    }
                    TextButton(onClick = {
                        detailRow = null
                        confirmDeleteList = listOf(s)
                    }) {
                        Text("Eliminar", color = HtmlErr)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { detailRow = null }) { Text("Cerrar") }
            }
        )
    }

    // Modal Añadir / Editar Turno
    if (showAddForm) {
        UnifiedShiftFormDialog(
            title = "Añadir turno",
            jobs = state.jobs,
            allTags = state.allTags,
            currencyCode = cur,
            initialJobId = state.settings.selectedJobId,
            initialDate = LocalDate.now(),
            initialStart = LocalTime.of(8, 0),
            initialEnd = LocalTime.of(17, 0),
            initialBreak = 0,
            initialRate = ShiftCalculator.effectiveHourlyRate(state.settings.selectedJobId, state.jobs, state.settings),
            initialTags = emptyList(),
            initialNote = "",
            showOptionalDeduction = true,
            onDismiss = { showAddForm = false },
            onSave = { inMs, outMs, brk, rate, note, jid, tags, dedAmt, dedCat, dedDesc ->
                showAddForm = false
                onAddShift(inMs, outMs, brk, rate, note, jid, tags, dedAmt, dedCat, dedDesc)
            }
        )
    }

    editingRow?.let { target ->
        val s = target.shift
        val zIn = Instant.ofEpochMilli(s.clockInEpochMillis).atZone(zone)
        val zOut = Instant.ofEpochMilli(s.clockOutEpochMillis ?: s.clockInEpochMillis).atZone(zone)
        UnifiedShiftFormDialog(
            title = "Editar turno",
            jobs = state.jobs,
            allTags = state.allTags,
            currencyCode = cur,
            initialJobId = s.jobId,
            initialDate = zIn.toLocalDate(),
            initialStart = zIn.toLocalTime(),
            initialEnd = zOut.toLocalTime(),
            initialBreak = s.unpaidBreakMinutes,
            initialRate = s.hourlyRateCrc,
            initialTags = s.tags,
            initialNote = s.notes,
            showOptionalDeduction = false,
            onDismiss = { editingRow = null },
            onSave = { inMs, outMs, brk, rate, note, jid, tags, _, _, _ ->
                editingRow = null
                onUpdateShift(s.id, inMs, outMs, brk, rate, note, jid, tags)
            }
        )
    }

    // Confirmaciones de borrado y pago en lote
    confirmDeleteList?.let { list ->
        val n = list.size
        AlertDialog(
            onDismissRequest = { confirmDeleteList = null },
            title = { Text(if (n > 1) "Eliminar $n turnos" else "Eliminar turno", fontWeight = FontWeight.Bold) },
            text = { Text("Esta acción no se puede deshacer. Los pagos aplicados se ajustarán en el historial de pagos.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteList = null
                        onDeleteShifts(list)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlErr)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteList = null }) { Text("Cancelar") }
            }
        )
    }

    if (confirmBatchPay) {
        AlertDialog(
            onDismissRequest = { confirmBatchPay = false },
            title = { Text("Marcar como pagados", fontWeight = FontWeight.Bold) },
            text = { Text("Se registrará el pago del saldo pendiente de ${state.selectedShiftIds.size} turnos seleccionados.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBatchPay = false
                        onMarkShiftsPaid(state.selectedShiftIds)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue)
                ) { Text("Marcar pagados") }
            },
            dismissButton = {
                TextButton(onClick = { confirmBatchPay = false }) { Text("Cancelar") }
            }
        )
    }

    // Totales del listado filtrado
    val totMins = filteredRows.sumOf { it.paidMinutes }
    val totGross = filteredRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.grossPayCrc) }
    val totPaid = filteredRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.paidAmount) }
    val totPend = filteredRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.balanceDue) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 14.dp,
                bottom = if (state.historySelectionMode) 96.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Encabezado estilo HTML .hd
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Turnos", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = onToggleSelectionMode,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (state.historySelectionMode) HtmlNavy else Color.White)
                        ) {
                            Icon(
                                Icons.Default.Checklist,
                                contentDescription = "Seleccionar varios",
                                tint = if (state.historySelectionMode) Color.White else HtmlNavy
                            )
                        }
                        IconButton(
                            onClick = { showAddForm = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(HtmlBlue)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Añadir turno", tint = Color.White)
                        }
                    }
                }
            }

            // Selector de periodo + Exportación Excel Semanal / Mensual
            item {
                HtmlCard(padding = 12.dp) {
                    PeriodSelectorBar(
                        selectedMode = state.historyPeriodMode,
                        offset = state.historyPeriodOffset,
                        periodLabel = ShiftCalculator.periodLabel(state.historyPeriodMode, state.historyPeriodOffset, state.nowMillis),
                        includeAll = true,
                        darkHeader = false,
                        onSelectMode = onSelectPeriodMode,
                        onStep = onStepPeriod
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val anchorDate = Instant.ofEpochMilli(sMillis.coerceAtLeast(0L)).atZone(zone).toLocalDate()
                        val effectiveDate = if (state.historyPeriodMode == PeriodMode.ALL) LocalDate.now() else anchorDate
                        OutlinedButton(
                            onClick = {
                                onExportWeeklyXlsx(effectiveDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Excel Semanal", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onExportMonthlyXlsx(effectiveDate.withDayOfMonth(1)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Excel Mensual", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Barra de búsqueda (.srch)
            item {
                TextField(
                    value = state.historySearchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Buscar fecha, nota, trabajo o etiqueta", fontSize = 14.sp, color = HtmlMute) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = HtmlMute) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Chips de estado (Todos, Pendientes, Pagados)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShiftStatusFilter.entries.forEach { f ->
                        FilterChip(
                            selected = state.historyStatusFilter == f,
                            onClick = { onSelectStatusFilter(f) },
                            label = { Text(f.labelEs, fontWeight = FontWeight.SemiBold) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HtmlNavy,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = HtmlMute
                            )
                        )
                    }
                }
            }

            // Chips de etiquetas + Agrupar
            if (state.allTags.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.historyTagFilter.isEmpty(),
                            onClick = { onSelectTagFilter("") },
                            label = { Text("Todas") },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HtmlNavy,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = HtmlMute
                            )
                        )
                        state.allTags.forEach { tag ->
                            FilterChip(
                                selected = state.historyTagFilter == tag,
                                onClick = { onSelectTagFilter(tag) },
                                label = { Text(tag) },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HtmlNavy,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.White,
                                    labelColor = HtmlMute
                                )
                            )
                        }
                        FilterChip(
                            selected = state.historyGroupByTag,
                            onClick = onToggleGroupByTag,
                            label = { Text("Agrupar") },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HtmlNavy,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = HtmlMute
                            )
                        )
                    }
                }
            }

            // Tarjeta resumen 4 columnas (.tot)
            item {
                HtmlCard(padding = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Horas", fontSize = 12.sp, color = HtmlMute)
                            Text(ShiftCalculator.formatHoursShort(totMins), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ganado", fontSize = 12.sp, color = HtmlMute)
                            Text(ShiftCalculator.formatMoney(totGross, cur), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pagado", fontSize = 12.sp, color = HtmlMute)
                            Text(ShiftCalculator.formatMoney(totPaid, cur), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = HtmlOk)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pendiente", fontSize = 12.sp, color = HtmlMute)
                            Text(ShiftCalculator.formatMoney(totPend, cur), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = HtmlWarn)
                        }
                    }
                }
            }

            // Listado de turnos (normal o agrupado por etiqueta)
            if (filteredRows.isEmpty()) {
                item {
                    EmptyDashedBox(
                        if (state.completedShifts.isNotEmpty()) "No hay turnos con estos filtros."
                        else "Registra tu primer turno con CLOCK IN o añádelo manualmente."
                    )
                }
            } else if (state.historyGroupByTag && state.allTags.isNotEmpty()) {
                val grouped = filteredRows.groupBy { it.shift.tags.firstOrNull() ?: "Sin etiqueta" }
                grouped.forEach { (tagName, groupRows) ->
                    val gGross = groupRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.grossPayCrc) }
                    val gPend = groupRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.balanceDue) }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tagName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                "${ShiftCalculator.formatMoney(gGross, cur)} · pendiente ${ShiftCalculator.formatMoney(gPend, cur)}",
                                fontSize = 12.sp,
                                color = HtmlMute
                            )
                        }
                    }
                    items(groupRows, key = { it.shift.id }) { row ->
                        ShiftItemRow(
                            row = row,
                            currencyCode = cur,
                            selectionMode = state.historySelectionMode,
                            isSelected = row.shift.id in state.selectedShiftIds,
                            onClick = {
                                if (state.historySelectionMode) onToggleShiftSelection(row.shift.id)
                                else detailRow = row
                            }
                        )
                    }
                }
            } else {
                items(filteredRows, key = { it.shift.id }) { row ->
                    ShiftItemRow(
                        row = row,
                        currencyCode = cur,
                        selectionMode = state.historySelectionMode,
                        isSelected = row.shift.id in state.selectedShiftIds,
                        onClick = {
                            if (state.historySelectionMode) onToggleShiftSelection(row.shift.id)
                            else detailRow = row
                        }
                    )
                }
            }

            item { CreditFooter() }
        }

        // Barra flotante de selección múltiple (.selbar)
        if (state.historySelectionMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(HtmlNavy)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${state.selectedShiftIds.size} seleccionados",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { onSelectAllVisible(filteredRows.map { it.shift.id }) },
                    colors = ButtonDefaults.textButtonColors(containerColor = Color.White, contentColor = HtmlNavy)
                ) {
                    Text("Todos", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { confirmBatchPay = true },
                    enabled = state.selectedShiftIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Text("Marcar pagados", fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        confirmDeleteList = filteredRows.filter { it.shift.id in state.selectedShiftIds }.map { it.shift }
                    },
                    enabled = state.selectedShiftIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlErrBg, contentColor = HtmlErr),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Text("Eliminar", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun KeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = HtmlMute)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun UnifiedShiftFormDialog(
    title: String,
    jobs: List<JobEntity>,
    allTags: List<String>,
    currencyCode: String,
    initialJobId: String,
    initialDate: LocalDate,
    initialStart: LocalTime,
    initialEnd: LocalTime,
    initialBreak: Int,
    initialRate: BigDecimal,
    initialTags: List<String>,
    initialNote: String,
    showOptionalDeduction: Boolean,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Int, BigDecimal, String, String, List<String>, BigDecimal?, DeductionCategory, String) -> Unit
) {
    val context = LocalContext.current
    val zone = ShiftCalculator.zoneId()
    val sym = ShiftCalculator.currencySymbol(currencyCode)

    var selectedJobId by remember { mutableStateOf(initialJobId) }
    var date by remember { mutableStateOf(initialDate) }
    var startTime by remember { mutableStateOf(initialStart) }
    var endTime by remember { mutableStateOf(initialEnd) }
    var breakText by remember { mutableStateOf(initialBreak.toString()) }
    var rateText by remember { mutableStateOf(initialRate.toPlainString()) }
    var tagsText by remember { mutableStateOf(initialTags.joinToString(", ")) }
    var noteText by remember { mutableStateOf(initialNote) }
    var dedAmountText by remember { mutableStateOf("") }
    var dedDescText by remember { mutableStateOf("") }
    var dedCat by remember { mutableStateOf(DeductionCategory.ADELANTO) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Selector de Trabajo
                var jobMenu by remember { mutableStateOf(false) }
                val curJob = jobs.find { it.id == selectedJobId } ?: jobs.first()
                OutlinedButton(onClick = { jobMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Trabajo: ${curJob.name}")
                }
                DropdownMenu(expanded = jobMenu, onDismissRequest = { jobMenu = false }) {
                    jobs.forEach { j ->
                        DropdownMenuItem(
                            text = { Text(j.name) },
                            onClick = {
                                jobMenu = false
                                selectedJobId = j.id
                                if (j.hourlyRate > BigDecimal.ZERO) rateText = j.hourlyRate.toPlainString()
                            }
                        )
                    }
                }

                // Fecha
                OutlinedButton(
                    onClick = {
                        DatePickerDialog(context, { _, y, m, d -> date = LocalDate.of(y, m + 1, d) }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Fecha de CLOCK IN: $date")
                }

                // Horas entrada / salida (con soporte automático para turno nocturno que cruza medianoche)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(context, { _, h, min -> startTime = LocalTime.of(h, min) }, startTime.hour, startTime.minute, true).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Entrada ${String.format("%02d:%02d", startTime.hour, startTime.minute)}") }

                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(context, { _, h, min -> endTime = LocalTime.of(h, min) }, endTime.hour, endTime.minute, true).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Salida ${String.format("%02d:%02d", endTime.hour, endTime.minute)}") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = breakText,
                        onValueChange = { breakText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Descanso (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Tarifa ($sym/h)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it.take(80) },
                    label = { Text("Etiquetas (separadas por coma)") },
                    placeholder = { Text("Ej. Extra, Fin de semana") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (allTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allTags.forEach { t ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val list = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
                                    if (t !in list) list.add(t)
                                    tagsText = list.joinToString(", ")
                                },
                                label = { Text(t, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(100) },
                    label = { Text("Nota (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (showOptionalDeduction) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = dedAmountText,
                            onValueChange = { dedAmountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Deducción ($sym)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dedDescText,
                            onValueChange = { dedDescText = it },
                            label = { Text("Detalle deducción") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (errMsg != null) {
                    Text(errMsg!!, color = HtmlErr, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val inMs = date.atTime(startTime).atZone(zone).toInstant().toEpochMilli()
                    val endDate = if (!endTime.isAfter(startTime)) date.plusDays(1) else date
                    val outMs = endDate.atTime(endTime).atZone(zone).toInstant().toEpochMilli()
                    val brk = breakText.toIntOrNull() ?: 0
                    val rate = rateText.toBigDecimalOrNull()
                    if (rate == null || rate < BigDecimal.ZERO) {
                        errMsg = "Revisa fecha, horas y tarifa."
                        return@Button
                    }
                    val totalMins = (outMs - inMs) / 60_000L
                    if (brk >= totalMins) {
                        errMsg = "El descanso no puede ser igual o mayor que la duración del turno."
                        return@Button
                    }
                    val parsedTags = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    val dedAmt = dedAmountText.toBigDecimalOrNull()
                    onSave(inMs, outMs, brk, rate, noteText, selectedJobId, parsedTags, dedAmt, dedCat, dedDescText)
                },
                colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue)
            ) {
                Text("Guardar turno")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
