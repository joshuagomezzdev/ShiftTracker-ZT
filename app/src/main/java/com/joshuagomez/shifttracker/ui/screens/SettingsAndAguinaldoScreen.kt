package com.joshuagomez.shifttracker.ui.screens

import androidx.compose.material3.IconButton
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joshuagomez.shifttracker.data.model.JobEntity
import com.joshuagomez.shifttracker.domain.ShiftCalculator
import com.joshuagomez.shifttracker.ui.components.BakeryLogoAvatar
import com.joshuagomez.shifttracker.ui.components.HtmlCard
import com.joshuagomez.shifttracker.ui.theme.HtmlBlue
import com.joshuagomez.shifttracker.ui.theme.HtmlErr
import com.joshuagomez.shifttracker.ui.theme.HtmlErrBg
import com.joshuagomez.shifttracker.ui.theme.HtmlMute
import com.joshuagomez.shifttracker.ui.theme.HtmlNavy
import com.joshuagomez.shifttracker.ui.theme.HtmlSoft
import com.joshuagomez.shifttracker.ui.viewmodel.ShiftUiState
import java.io.File
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Composable
fun SettingsScreen(
    state: ShiftUiState,
    onUpdateRate: (String) -> Unit,
    onUpdateCurrency: (String) -> Unit,
    onUpdateBakeryName: (String) -> Unit,
    onUpdateEmployeeName: (String) -> Unit,
    onPickLogo: (Uri) -> Unit,
    onRemoveLogo: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onUpdateOvertime: (Boolean, String, String) -> Unit,
    onSaveJob: (String?, String, String) -> Unit,
    onDeleteJob: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportWeeklyXlsx: (LocalDate) -> Unit,
    onExportMonthlyXlsx: (LocalDate) -> Unit,
    onCreateBackup: (Boolean) -> Unit,
    onRestoreBackupFile: (File) -> Unit,
    onRestoreBackupUri: (Uri) -> Unit,
    onClearAllData: () -> Unit,
    onOpenAguinaldo: () -> Unit
) {
    val cur = state.settings.currencyCode
    val sym = ShiftCalculator.currencySymbol(cur)

    var rateText by remember(state.settings.hourlyRateCrc) { mutableStateOf(state.settings.hourlyRateCrc.toPlainString()) }
    var bakeryText by remember(state.settings.bakeryName) { mutableStateOf(state.settings.bakeryName) }
    var employeeText by remember(state.settings.employeeName) { mutableStateOf(state.settings.employeeName) }

    var overtimeEnabled by remember(state.settings.overtimeEnabled) { mutableStateOf(state.settings.overtimeEnabled) }
    var overtimeMultText by remember(state.settings.overtimeMultiplier) { mutableStateOf(state.settings.overtimeMultiplier.toPlainString()) }
    var regularHoursText by remember(state.settings.regularDailyHours) { mutableStateOf(state.settings.regularDailyHours.toPlainString()) }

    var editingJob by remember { mutableStateOf<JobEntity?>(null) }
    var showNewJobDialog by remember { mutableStateOf(false) }
    var clearConfirmStep by remember { mutableIntStateOf(0) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickLogo(uri)
    }
    val jsonRestorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onRestoreBackupUri(uri)
    }

    // Modal Crear / Editar Trabajo
    if (showNewJobDialog || editingJob != null) {
        val target = editingJob
        var jName by remember { mutableStateOf(target?.name ?: "") }
        var jRate by remember {
            mutableStateOf(if (target != null && target.hourlyRate > BigDecimal.ZERO) target.hourlyRate.toPlainString() else "")
        }
        AlertDialog(
            onDismissRequest = { showNewJobDialog = false; editingJob = null },
            title = { Text(if (target != null) "Editar trabajo" else "Añadir trabajo", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = jName,
                        onValueChange = { jName = it.take(40) },
                        label = { Text("Nombre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = jRate,
                        onValueChange = { jRate = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Tarifa por hora ($sym) — vacío usa tarifa general") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNewJobDialog = false
                        editingJob = null
                        onSaveJob(target?.id, jName, jRate)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue)
                ) { Text("Guardar") }
            },
            dismissButton = {
                Row {
                    if (target != null && state.jobs.size > 1) {
                        TextButton(onClick = {
                            editingJob = null
                            onDeleteJob(target.id)
                        }) { Text("Eliminar", color = HtmlErr) }
                    }
                    TextButton(onClick = { showNewJobDialog = false; editingJob = null }) { Text("Cancelar") }
                }
            }
        )
    }

    // Doble confirmación para Borrar Todo (idéntico al HTML)
    if (clearConfirmStep == 1) {
        AlertDialog(
            onDismissRequest = { clearConfirmStep = 0 },
            title = { Text("Borrar todos los datos", fontWeight = FontWeight.Bold) },
            text = { Text("Se eliminarán turnos, pagos, deducciones y el turno activo. ¿Creaste un respaldo?") },
            confirmButton = {
                Button(onClick = { clearConfirmStep = 2 }, colors = ButtonDefaults.buttonColors(containerColor = HtmlErr)) {
                    Text("Continuar")
                }
            },
            dismissButton = { TextButton(onClick = { clearConfirmStep = 0 }) { Text("Cancelar") } }
        )
    } else if (clearConfirmStep == 2) {
        AlertDialog(
            onDismissRequest = { clearConfirmStep = 0 },
            title = { Text("Confirmación final", fontWeight = FontWeight.Bold) },
            text = { Text("¿Borrar todos los datos de ShiftTracker? No se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = { clearConfirmStep = 0; onClearAllData() },
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlErr)
                ) { Text("Borrar todo") }
            },
            dismissButton = { TextButton(onClick = { clearConfirmStep = 0 }) { Text("Cancelar") } }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Ajustes",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp)
            )
        }

        // 1. Tarifa y moneda
        item {
            HtmlCard {
                Text("Tarifa y moneda", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Tarifa por hora general ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onUpdateRate(rateText) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HtmlBlue)
                ) { Text("Guardar tarifa", fontWeight = FontWeight.Bold) }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Moneda", fontSize = 12.sp, color = HtmlMute, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onUpdateCurrency("CRC") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (cur != "USD") HtmlSoft else Color.Transparent
                        )
                    ) { Text("Colón (₡)") }
                    OutlinedButton(
                        onClick = { onUpdateCurrency("USD") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (cur == "USD") HtmlSoft else Color.Transparent
                        )
                    ) { Text("Dólar ($)") }
                }
            }
        }

        // 2. Trabajos múltiples
        item {
            HtmlCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Trabajos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    TextButton(onClick = { showNewJobDialog = true }) {
                        Text("+ Añadir", color = HtmlBlue, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.jobs.forEach { job ->
                        val effRate = ShiftCalculator.effectiveHourlyRate(job.id, state.jobs, state.settings)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF7F9FC))
                                .clickable { editingJob = job }
                                .padding(13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(job.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = HtmlNavy)
                                Text(
                                    "${ShiftCalculator.formatMoney(effRate, cur)} por hora${if (job.hourlyRate > BigDecimal.ZERO) "" else " (tarifa general)"}",
                                    fontSize = 12.sp,
                                    color = HtmlMute
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = HtmlMute)
                        }
                    }
                }
            }
        }

        // 3. Panadería, Empleado, Logo y Horas Extra
        item {
            HtmlCard {
                Text("Panadería y empleado", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BakeryLogoAvatar(
                        logoUriString = state.settings.logoUriString,
                        bakeryName = state.settings.bakeryName,
                        size = 56.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Button(
                            onClick = { logoPicker.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = HtmlSoft, contentColor = HtmlBlue)
                        ) { Text(if (state.settings.logoUriString != null) "Cambiar logo" else "Importar logo") }
                        if (state.settings.logoUriString != null) {
                            TextButton(onClick = onRemoveLogo) { Text("Eliminar logo", color = HtmlErr) }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = bakeryText,
                    onValueChange = { bakeryText = it },
                    label = { Text("Nombre de la panadería") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onUpdateBakeryName(bakeryText) },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) { Text("Guardar panadería") }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = employeeText,
                    onValueChange = { employeeText = it },
                    label = { Text("Nombre del empleado") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onUpdateEmployeeName(employeeText) },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) { Text("Guardar empleado") }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tema oscuro", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Switch(checked = state.settings.darkThemeEnabled, onCheckedChange = onToggleDarkTheme)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Horas extraordinarias", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Switch(checked = overtimeEnabled, onCheckedChange = { overtimeEnabled = it })
                }

                if (overtimeEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = regularHoursText,
                            onValueChange = { regularHoursText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Horas base/día") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = overtimeMultText,
                            onValueChange = { overtimeMultText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Multiplicador") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedButton(
                    onClick = { onUpdateOvertime(overtimeEnabled, overtimeMultText, regularHoursText) },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) { Text("Guardar horas extra") }
            }
        }

        // 4. Datos, Excel, CSV y Respaldos
        item {
            HtmlCard {
                Text("Datos y reportes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    val today = LocalDate.now()
                    Button(
                        onClick = { onExportWeeklyXlsx(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = HtmlSoft, contentColor = HtmlBlue)
                    ) { Text("Excel Semanal", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { onExportMonthlyXlsx(today.withDayOfMonth(1)) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = HtmlSoft, contentColor = HtmlBlue)
                    ) { Text("Excel Mensual", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onExportCsv,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = HtmlSoft, contentColor = HtmlBlue)
                    ) { Text("Exportar CSV", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { onCreateBackup(true) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = HtmlSoft, contentColor = HtmlBlue)
                    ) { Text("Crear respaldo", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { jsonRestorePicker.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = HtmlSoft, contentColor = HtmlBlue)
                    ) { Text("Restaurar JSON", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { clearConfirmStep = 1 },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = HtmlErrBg, contentColor = HtmlErr)
                    ) { Text("Borrar todo", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }

                if (state.backups.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Respaldos locales guardados:", fontSize = 12.sp, color = HtmlMute, fontWeight = FontWeight.SemiBold)
                    state.backups.take(3).forEach { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(file.name, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onRestoreBackupFile(file) }) {
                                Text("Restaurar", color = HtmlBlue, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 5. Tarjeta de Créditos + Acceso a Aguinaldo
        item {
            HtmlCard(modifier = Modifier.clickable(onClick = onOpenAguinaldo)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BakeryLogoAvatar(
                        logoUriString = state.settings.logoUriString,
                        bakeryName = state.settings.bakeryName,
                        size = 42.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("ShiftTracker", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Versión 2 · Made by Joshua Gómez", fontSize = 12.sp, color = HtmlMute)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Toca aquí para ver cálculo de Aguinaldo", fontSize = 12.sp, color = HtmlBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// AguinaldoScreen.kt (diseño HTML vAgui + periodos históricos de Kotlin)
@Composable
fun AguinaldoScreen(
    state: ShiftUiState,
    onBack: () -> Unit
) {
    val cur = state.settings.currencyCode
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    Text("‹", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = HtmlNavy)
                }
                Text("Aguinaldo", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.size(40.dp))
            }
        }

        state.aguinaldoPeriods.forEach { period ->
            item {
                HtmlCard {
                    Text("Período: ${period.label}", fontSize = 12.sp, color = HtmlMute)
                    Text(
                        text = ShiftCalculator.formatMoney(period.estimatedAguinaldoCrc, cur),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Text(
                        text = "Base registrada: ${ShiftCalculator.formatMoney(period.computableWagesCrc, cur)} · ${period.shiftCount} turnos incluidos.",
                        fontSize = 12.sp,
                        color = HtmlMute
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(HtmlSoft)
                    .padding(13.dp)
            ) {
                Text(
                    text = "Es una estimación orientativa, no un cálculo oficial. Puede no incluir pagos, extras o componentes salariales que no estén registrados aquí.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HtmlNavy
                )
            }
        }
    }
}
