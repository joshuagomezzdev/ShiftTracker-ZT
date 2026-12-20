package com.joshuagomez.shifttracker.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.joshuagomez.shifttracker.data.model.DeductionEntity
import com.joshuagomez.shifttracker.data.model.PaymentEntity
import com.joshuagomez.shifttracker.data.model.PaymentWithAllocations
import com.joshuagomez.shifttracker.domain.ShiftCalculator
import com.joshuagomez.shifttracker.ui.components.CreditFooter
import com.joshuagomez.shifttracker.ui.components.EmptyDashedBox
import com.joshuagomez.shifttracker.ui.components.HtmlCard
import com.joshuagomez.shifttracker.ui.theme.HtmlBlue
import com.joshuagomez.shifttracker.ui.theme.HtmlErr
import com.joshuagomez.shifttracker.ui.theme.HtmlMute
import com.joshuagomez.shifttracker.ui.theme.HtmlNavy
import com.joshuagomez.shifttracker.ui.theme.HtmlSoft
import com.joshuagomez.shifttracker.ui.viewmodel.ShiftUiState
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@Composable
fun PayScreen(
    state: ShiftUiState,
    onRecordPayment: (jobId: String, amount: BigDecimal, dateIso: String, note: String) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    onSaveDeduction: (id: Long?, category: DeductionCategory, description: String, amountCrc: BigDecimal, dateEpochMillis: Long) -> Unit,
    onDeleteDeduction: (DeductionEntity) -> Unit
) {
    val cur = state.settings.currencyCode
    val sym = ShiftCalculator.currencySymbol(cur)
    val zone = ShiftCalculator.zoneId()

    var subTab by remember { mutableIntStateOf(0) } // 0 = Pagos, 1 = Deducciones
    var showNewPayDialog by remember { mutableStateOf(false) }
    var detailPayment by remember { mutableStateOf<PaymentWithAllocations?>(null) }
    var editingDeduction by remember { mutableStateOf<DeductionEntity?>(null) }
    var showNewDedDialog by remember { mutableStateOf(false) }

    // Modal Registrar Pago FIFO
    if (showNewPayDialog) {
        val pendingByJob = state.jobs.map { j ->
            val pend = state.shiftRows.filter { it.shift.jobId == j.id }
                .fold(BigDecimal.ZERO) { acc, r -> acc.add(r.balanceDue) }
            j to pend
        }
        val defaultJob = pendingByJob.firstOrNull { it.second > BigDecimal.ZERO }?.first ?: state.jobs.first()
        var selectedJobId by remember { mutableStateOf(defaultJob.id) }
        var amountText by remember { mutableStateOf("") }
        var dateIso by remember { mutableStateOf(LocalDate.now().toString()) }
        var noteText by remember { mutableStateOf("") }
        var errMsg by remember { mutableStateOf<String?>(null) }
        val context = LocalContext.current

        val jobPending = pendingByJob.find { it.first.id == selectedJobId }?.second ?: BigDecimal.ZERO
        val parsedAmt = amountText.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val fifoPreview = ShiftCalculator.calculateFifo(selectedJobId, parsedAmt, state.shiftRows)

        AlertDialog(
            onDismissRequest = { showNewPayDialog = false },
            title = { Text("Registrar pago", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    var jobMenu by remember { mutableStateOf(false) }
                    val curJob = state.jobs.find { it.id == selectedJobId } ?: state.jobs.first()
                    OutlinedButton(onClick = { jobMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${curJob.name} · pendiente ${ShiftCalculator.formatMoney(jobPending, cur)}")
                    }
                    DropdownMenu(expanded = jobMenu, onDismissRequest = { jobMenu = false }) {
                        pendingByJob.forEach { (j, p) ->
                            DropdownMenuItem(
                                text = { Text("${j.name} · pendiente ${ShiftCalculator.formatMoney(p, cur)}") },
                                onClick = {
                                    jobMenu = false
                                    selectedJobId = j.id
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Monto ($sym)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = { if (jobPending > BigDecimal.ZERO) amountText = jobPending.toPlainString() },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Text("Pagar todo el saldo", color = HtmlBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val d = LocalDate.parse(dateIso)
                            DatePickerDialog(context, { _, y, m, day -> dateIso = LocalDate.of(y, m + 1, day).toString() }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Fecha del pago: $dateIso")
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(100) },
                        label = { Text("Nota (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val previewInfo = when {
                        jobPending <= BigDecimal.ZERO -> "Este trabajo no tiene turnos pendientes."
                        parsedAmt > jobPending.add(BigDecimal("0.005")) -> "El monto supera el saldo pendiente (${ShiftCalculator.formatMoney(jobPending, cur)})."
                        parsedAmt > BigDecimal.ZERO -> "Se aplicará a ${fifoPreview.distributions.size} ${if (fifoPreview.distributions.size == 1) "turno" else "turnos"}, del más antiguo al más reciente. Quedará pendiente ${ShiftCalculator.formatMoney(jobPending.subtract(parsedAmt), cur)}."
                        else -> "Saldo pendiente: ${ShiftCalculator.formatMoney(jobPending, cur)}. Se paga primero el turno más antiguo."
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(HtmlSoft)
                            .padding(11.dp)
                    ) {
                        Text(previewInfo, fontSize = 12.sp, color = HtmlNavy, fontWeight = FontWeight.Medium)
                    }

                    if (errMsg != null) {
                        Text(errMsg!!, color = HtmlErr, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (parsedAmt <= BigDecimal.ZERO) {
                            errMsg = "Ingresa un monto mayor que cero."
                            return@Button
                        }
                        if (parsedAmt > jobPending.add(BigDecimal("0.005"))) {
                            errMsg = "El pago supera el saldo pendiente."
                            return@Button
                        }
                        showNewPayDialog = false
                        onRecordPayment(selectedJobId, parsedAmt, dateIso, noteText)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue)
                ) {
                    Text("Registrar pago")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewPayDialog = false }) { Text("Cancelar") }
            }
        )
    }

    // Modal Detalle de Pago FIFO
    detailPayment?.let { pwa ->
        val p = pwa.payment
        val jobName = p.jobId?.let { id -> state.jobs.find { it.id == id }?.name } ?: "Varios trabajos"
        AlertDialog(
            onDismissRequest = { detailPayment = null },
            title = { Text("Pago de ${ShiftCalculator.formatMoney(p.amount, cur)}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${p.dateIso} · $jobName${if (p.note.isNotBlank()) " · ${p.note}" else ""}", fontSize = 12.sp, color = HtmlMute)
                    Text("Distribución (más antiguos primero)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    pwa.allocations.forEach { alloc ->
                        val row = state.shiftRows.find { it.shift.id == alloc.shiftId }
                        if (row != null) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${ShiftCalculator.formatDayHeader(row.shift.clockInEpochMillis)} · ${ShiftCalculator.formatDurationLong(row.paidMinutes)}",
                                    fontSize = 13.sp,
                                    color = HtmlMute
                                )
                                Text(ShiftCalculator.formatMoney(alloc.amount, cur), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        detailPayment = null
                        onDeletePayment(p)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlErr)
                ) { Text("Eliminar pago") }
            },
            dismissButton = {
                TextButton(onClick = { detailPayment = null }) { Text("Cerrar") }
            }
        )
    }

    // Modal Nueva / Editar Deducción
    if (showNewDedDialog || editingDeduction != null) {
        val target = editingDeduction
        val context = LocalContext.current
        var category by remember { mutableStateOf(target?.category ?: DeductionCategory.ADELANTO) }
        var descText by remember { mutableStateOf(target?.description ?: "") }
        var amtText by remember { mutableStateOf(target?.amountCrc?.toPlainString() ?: "") }
        var dedDate by remember {
            mutableStateOf(
                target?.let { Instant.ofEpochMilli(it.dateEpochMillis).atZone(zone).toLocalDate() } ?: LocalDate.now()
            )
        }
        var errMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = {
                showNewDedDialog = false
                editingDeduction = null
            },
            title = { Text(if (target != null) "Editar deducción" else "Añadir deducción", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    var catMenu by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { catMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Categoría: ${category.labelEs}")
                    }
                    DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                        DeductionCategory.entries.forEach { c ->
                            DropdownMenuItem(text = { Text(c.labelEs) }, onClick = { catMenu = false; category = c })
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(context, { _, y, m, d -> dedDate = LocalDate.of(y, m + 1, d) }, dedDate.year, dedDate.monthValue - 1, dedDate.dayOfMonth).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Fecha: $dedDate")
                    }
                    OutlinedTextField(
                        value = descText,
                        onValueChange = { descText = it.take(80) },
                        label = { Text("Descripción") },
                        placeholder = { Text("Ej. Adelanto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Monto ($sym)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errMsg != null) {
                        Text(errMsg!!, color = HtmlErr, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amtText.toBigDecimalOrNull() ?: BigDecimal.ZERO
                        if (amt <= BigDecimal.ZERO) {
                            errMsg = "Ingresa un monto mayor que cero."
                            return@Button
                        }
                        val millis = dedDate.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
                        showNewDedDialog = false
                        editingDeduction = null
                        onSaveDeduction(target?.id, category, descText, amt, millis)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue)
                ) { Text("Guardar") }
            },
            dismissButton = {
                Row {
                    if (target != null) {
                        TextButton(onClick = {
                            editingDeduction = null
                            onDeleteDeduction(target)
                        }) { Text("Eliminar", color = HtmlErr) }
                    }
                    TextButton(onClick = {
                        showNewDedDialog = false
                        editingDeduction = null
                    }) { Text("Cancelar") }
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Pagos",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp)
            )
        }

        // Control segmentado Pagos / Deducciones (idéntico al HTML .seg.l)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFE1E6F1))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf("Pagos", "Deducciones").forEachIndexed { idx, label ->
                    val on = subTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (on) Color.White else Color.Transparent)
                            .clickable { subTab = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = if (on) HtmlNavy else HtmlMute
                        )
                    }
                }
            }
        }

        if (subTab == 0) {
            // SUBPESTAÑA PAGOS (FIFO)
            item {
                HtmlCard {
                    Text("Saldo pendiente de cobro", fontSize = 12.sp, color = HtmlMute)
                    Text(
                        text = ShiftCalculator.formatMoney(state.totalPendingBalance, cur),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    state.jobs.forEach { j ->
                        val jobRows = state.shiftRows.filter { it.shift.jobId == j.id && it.balanceDue >= BigDecimal("0.01") }
                        if (jobRows.isNotEmpty()) {
                            val sum = jobRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.balanceDue) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${j.name} · ${jobRows.size} ${if (jobRows.size == 1) "turno" else "turnos"}",
                                    fontSize = 14.sp,
                                    color = HtmlMute
                                )
                                Text(ShiftCalculator.formatMoney(sum, cur), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showNewPayDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue)
                    ) {
                        Text("Registrar pago", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }

            item {
                Text(
                    text = "Historial de pagos",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (state.payments.isEmpty()) {
                item {
                    EmptyDashedBox("Aún no registraste pagos. El dinero se aplica primero a los turnos más antiguos.")
                }
            } else {
                items(state.payments, key = { it.payment.id }) { pwa ->
                    val p = pwa.payment
                    val jobLabel = p.jobId?.let { id -> state.jobs.find { it.id == id }?.name } ?: "Varios trabajos"
                    HtmlCard(
                        modifier = Modifier.clickable { detailPayment = pwa },
                        padding = 14.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(HtmlSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = HtmlBlue)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ShiftCalculator.formatMoney(p.amount, cur), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("${p.dateIso} · $jobLabel", fontSize = 12.sp, color = HtmlMute)
                                if (p.note.isNotBlank()) {
                                    Text(p.note, fontSize = 12.sp, color = HtmlMute)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(HtmlSoft)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    "${pwa.allocations.size} ${if (pwa.allocations.size == 1) "turno" else "turnos"}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HtmlBlue
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // SUBPESTAÑA DEDUCCIONES
            val now = LocalDate.now()
            val monthDeductions = state.deductions.filter {
                val d = Instant.ofEpochMilli(it.dateEpochMillis).atZone(zone).toLocalDate()
                d.year == now.year && d.month == now.month
            }.fold(BigDecimal.ZERO) { acc, d -> acc.add(d.amountCrc) }

            item {
                HtmlCard(padding = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total", fontSize = 12.sp, color = HtmlMute)
                            Text(ShiftCalculator.formatMoney(state.periodSummary.totalDeductionsCrc, cur), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Este mes", fontSize = 12.sp, color = HtmlMute)
                            Text(ShiftCalculator.formatMoney(monthDeductions, cur), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cantidad", fontSize = 12.sp, color = HtmlMute)
                            Text(state.deductions.size.toString(), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { showNewDedDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue)
                ) {
                    Text("Añadir deducción", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            if (state.deductions.isEmpty()) {
                item {
                    EmptyDashedBox("No has registrado deducciones. Se restan del neto en Inicio.")
                }
            } else {
                items(state.deductions, key = { it.id }) { ded ->
                    HtmlCard(
                        modifier = Modifier.clickable { editingDeduction = ded },
                        padding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ded.category.labelEs} · ${ded.description}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(ShiftCalculator.formatShortDate(ded.dateEpochMillis), fontSize = 12.sp, color = HtmlMute)
                            }
                            Text(ShiftCalculator.formatMoney(ded.amountCrc, cur), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }

        item { CreditFooter() }
    }
}
