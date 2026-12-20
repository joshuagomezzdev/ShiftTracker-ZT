package com.joshuagomez.shifttracker.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.joshuagomez.shifttracker.data.model.AguinaldoPeriodSummary
import com.joshuagomez.shifttracker.data.model.AppSettings
import com.joshuagomez.shifttracker.data.model.DeductionCategory
import com.joshuagomez.shifttracker.data.model.DeductionEntity
import com.joshuagomez.shifttracker.data.model.JobEntity
import com.joshuagomez.shifttracker.data.model.PaymentAllocationEntity
import com.joshuagomez.shifttracker.data.model.PaymentEntity
import com.joshuagomez.shifttracker.data.model.PaymentWithAllocations
import com.joshuagomez.shifttracker.data.model.PeriodEarningsSummary
import com.joshuagomez.shifttracker.data.model.ShiftEntity
import com.joshuagomez.shifttracker.data.model.ShiftSummaryRow
import com.joshuagomez.shifttracker.data.repository.ShiftRepository
import com.joshuagomez.shifttracker.domain.PeriodMode
import com.joshuagomez.shifttracker.domain.ShiftCalculator
import com.joshuagomez.shifttracker.export.ExcelExporter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

enum class ShiftStatusFilter(val labelEs: String) {
    ALL("Todos"),
    PENDING("Pendientes"),
    PAID("Pagados")
}

data class ShiftUiState(
    val nowMillis: Long = System.currentTimeMillis(),
    val jobs: List<JobEntity> = listOf(JobEntity("j0", "General", BigDecimal.ZERO)),
    val activeShift: ShiftEntity? = null,
    val activeElapsedSeconds: Long = 0L,
    val completedShifts: List<ShiftEntity> = emptyList(),
    val deductions: List<DeductionEntity> = emptyList(),
    val payments: List<PaymentWithAllocations> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val periodSummary: PeriodEarningsSummary = PeriodEarningsSummary(
        todayGrossCrc = BigDecimal.ZERO,
        weekGrossCrc = BigDecimal.ZERO,
        monthGrossCrc = BigDecimal.ZERO,
        allTimeGrossCrc = BigDecimal.ZERO,
        totalDeductionsCrc = BigDecimal.ZERO,
        netTotalCrc = BigDecimal.ZERO,
        totalPaidHours = BigDecimal.ZERO,
        todayPaidMinutes = 0L
    ),
    val shiftRows: List<ShiftSummaryRow> = emptyList(),
    val allTags: List<String> = emptyList(),
    val pendingShiftCount: Int = 0,
    val totalPendingBalance: BigDecimal = BigDecimal.ZERO,
    val aguinaldoPeriods: List<AguinaldoPeriodSummary> = emptyList(),
    val backups: List<File> = emptyList(),
    // Estado de navegación y filtros igual que ST en la versión HTML
    val homePeriodMode: PeriodMode = PeriodMode.WEEK,
    val homePeriodOffset: Int = 0,
    val historyPeriodMode: PeriodMode = PeriodMode.WEEK,
    val historyPeriodOffset: Int = 0,
    val historyStatusFilter: ShiftStatusFilter = ShiftStatusFilter.ALL,
    val historyTagFilter: String = "",
    val historySearchQuery: String = "",
    val historyGroupByTag: Boolean = false,
    val historySelectionMode: Boolean = false,
    val selectedShiftIds: Set<Long> = emptySet()
)

sealed interface UiEvent {
    data class Message(val text: String, val isError: Boolean = false) : UiEvent
    data class ShareFile(val file: File, val mimeType: String, val title: String) : UiEvent
    data object Vibrate : UiEvent
}

private data class FilterNavState(
    val homeMode: PeriodMode = PeriodMode.WEEK,
    val homeOffset: Int = 0,
    val histMode: PeriodMode = PeriodMode.WEEK,
    val histOffset: Int = 0,
    val histStatus: ShiftStatusFilter = ShiftStatusFilter.ALL,
    val histTag: String = "",
    val histQuery: String = "",
    val histGroup: Boolean = false,
    val histSelMode: Boolean = false,
    val selectedIds: Set<Long> = emptySet()
)

class ShiftViewModel(
    private val repository: ShiftRepository,
    private val excelExporter: ExcelExporter
) : ViewModel() {

    private val tickerMillis = MutableStateFlow(System.currentTimeMillis())
    private val backupsFlow = MutableStateFlow(repository.listLocalBackups())
    private val filterNav = MutableStateFlow(FilterNavState())

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events

    init {
        viewModelScope.launch {
            repository.ensureDefaultJob()
        }
        viewModelScope.launch {
            while (true) {
                tickerMillis.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val uiState: StateFlow<ShiftUiState> = combine(
        repository.jobsFlow,
        repository.activeShiftFlow,
        repository.completedShiftsFlow,
        repository.deductionsFlow,
        repository.paymentsFlow,
        repository.allocationsFlow,
        repository.settingsFlow,
        tickerMillis,
        backupsFlow,
        filterNav
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val jobs = (args[0] as List<JobEntity>).ifEmpty { listOf(JobEntity("j0", "General", BigDecimal.ZERO)) }
        val active = args[1] as ShiftEntity?
        @Suppress("UNCHECKED_CAST")
        val completed = args[2] as List<ShiftEntity>
        @Suppress("UNCHECKED_CAST")
        val deds = args[3] as List<DeductionEntity>
        @Suppress("UNCHECKED_CAST")
        val pays = args[4] as List<PaymentEntity>
        @Suppress("UNCHECKED_CAST")
        val allocs = args[5] as List<PaymentAllocationEntity>
        val settings = args[6] as AppSettings
        val now = args[7] as Long
        @Suppress("UNCHECKED_CAST")
        val backups = args[8] as List<File>
        val nav = args[9] as FilterNavState

        val elapsed = if (active != null) ShiftCalculator.elapsedSecondsForActiveShift(active, now) else 0L
        val summary = ShiftCalculator.calculatePeriodSummary(completed, active, deds, settings, now)
        val rows = ShiftCalculator.buildShiftRows(completed, deds, allocs, jobs, settings, now)
        val aguinaldo = ShiftCalculator.calculateAguinaldoPeriods(completed, settings, now)
        val allocsByPay = allocs.groupBy { it.paymentId }
        val paymentsWithAllocs = pays.map { PaymentWithAllocations(it, allocsByPay[it.id].orEmpty()) }
        val allTags = completed.flatMap { it.tags }.distinct().sorted()
        val pendingRows = rows.filter { it.balanceDue >= BigDecimal("0.01") }
        val totalPending = pendingRows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.balanceDue) }

        ShiftUiState(
            nowMillis = now,
            jobs = jobs,
            activeShift = active,
            activeElapsedSeconds = elapsed,
            completedShifts = completed,
            deductions = deds,
            payments = paymentsWithAllocs,
            settings = settings,
            periodSummary = summary,
            shiftRows = rows,
            allTags = allTags,
            pendingShiftCount = pendingRows.size,
            totalPendingBalance = totalPending,
            aguinaldoPeriods = aguinaldo,
            backups = backups,
            homePeriodMode = nav.homeMode,
            homePeriodOffset = nav.homeOffset,
            historyPeriodMode = nav.histMode,
            historyPeriodOffset = nav.histOffset,
            historyStatusFilter = nav.histStatus,
            historyTagFilter = nav.histTag,
            historySearchQuery = nav.histQuery,
            historyGroupByTag = nav.histGroup,
            historySelectionMode = nav.histSelMode,
            selectedShiftIds = nav.selectedIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ShiftUiState()
    )

    // Navegación de periodos y filtros
    fun setHomePeriodMode(mode: PeriodMode) {
        filterNav.value = filterNav.value.copy(homeMode = mode, homeOffset = 0)
    }

    fun stepHomePeriod(delta: Int) {
        val next = (filterNav.value.homeOffset + delta).coerceAtMost(0)
        filterNav.value = filterNav.value.copy(homeOffset = next)
    }

    fun setHistoryPeriodMode(mode: PeriodMode) {
        filterNav.value = filterNav.value.copy(histMode = mode, histOffset = 0)
    }

    fun stepHistoryPeriod(delta: Int) {
        val next = (filterNav.value.histOffset + delta).coerceAtMost(0)
        filterNav.value = filterNav.value.copy(histOffset = next)
    }

    fun setHistoryStatusFilter(status: ShiftStatusFilter) {
        filterNav.value = filterNav.value.copy(histStatus = status)
    }

    fun setHistoryTagFilter(tag: String) {
        filterNav.value = filterNav.value.copy(histTag = tag)
    }

    fun setHistorySearchQuery(query: String) {
        filterNav.value = filterNav.value.copy(histQuery = query)
    }

    fun toggleHistoryGroupByTag() {
        filterNav.value = filterNav.value.copy(histGroup = !filterNav.value.histGroup)
    }

    fun toggleHistorySelectionMode() {
        val next = !filterNav.value.histSelMode
        filterNav.value = filterNav.value.copy(histSelMode = next, selectedIds = emptySet())
    }

    fun toggleShiftSelection(shiftId: Long) {
        val cur = filterNav.value.selectedIds
        val next = if (shiftId in cur) cur - shiftId else cur + shiftId
        filterNav.value = filterNav.value.copy(selectedIds = next)
    }

    fun selectAllVisibleShifts(visibleIds: List<Long>) {
        filterNav.value = filterNav.value.copy(selectedIds = visibleIds.toSet())
    }

    fun openPendingShiftsShortcut() {
        filterNav.value = filterNav.value.copy(
            histMode = PeriodMode.ALL,
            histOffset = 0,
            histStatus = ShiftStatusFilter.PENDING,
            histTag = "",
            histQuery = "",
            histSelMode = false,
            selectedIds = emptySet()
        )
    }

    // CLOCK IN / CLOCK OUT
    fun clockIn() {
        viewModelScope.launch {
            val state = uiState.value
            val jobId = state.settings.selectedJobId
            val rate = ShiftCalculator.effectiveHourlyRate(jobId, state.jobs, state.settings)
            val now = System.currentTimeMillis()
            repository.clockIn(rate, jobId, now)
                .onSuccess {
                    _events.tryEmit(UiEvent.Vibrate)
                    _events.tryEmit(UiEvent.Message("CLOCK IN registrado a las ${ShiftCalculator.formatTime(now)}"))
                }
                .onFailure { _events.tryEmit(UiEvent.Message(it.message ?: "No se pudo iniciar la jornada.", true)) }
        }
    }

    fun clockOut(unpaidBreakMinutes: Int, notes: String, fixedEndMillis: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            val settings = uiState.value.settings
            repository.clockOut(unpaidBreakMinutes, notes, fixedEndMillis)
                .onSuccess { finished ->
                    val mins = ShiftCalculator.paidMinutes(finished)
                    val gross = ShiftCalculator.calculateGrossPay(finished, settings)
                    _events.tryEmit(UiEvent.Vibrate)
                    _events.tryEmit(
                        UiEvent.Message(
                            "CLOCK OUT registrado a las ${ShiftCalculator.formatTime(fixedEndMillis)} · ${ShiftCalculator.formatDurationLong(mins)} · ${ShiftCalculator.formatMoney(gross, settings.currencyCode)}"
                        )
                    )
                }
                .onFailure { _events.tryEmit(UiEvent.Message(it.message ?: "No se pudo finalizar la jornada.", true)) }
        }
    }

    // Turnos manuales y edición
    fun addPreviousShift(
        clockInMillis: Long,
        clockOutMillis: Long,
        unpaidBreakMinutes: Int,
        hourlyRateCrc: BigDecimal,
        notes: String,
        jobId: String = "j0",
        tags: List<String> = emptyList(),
        deductionAmountCrc: BigDecimal? = null,
        deductionCategory: DeductionCategory = DeductionCategory.ADELANTO,
        deductionDescription: String = ""
    ) {
        viewModelScope.launch {
            repository.addPreviousShift(
                clockInMillis = clockInMillis,
                clockOutMillis = clockOutMillis,
                unpaidBreakMinutes = unpaidBreakMinutes,
                hourlyRateCrc = hourlyRateCrc,
                notes = notes,
                jobId = jobId,
                tags = tags,
                deductionAmountCrc = deductionAmountCrc,
                deductionCategory = deductionCategory,
                deductionDescription = deductionDescription
            ).onSuccess {
                _events.tryEmit(UiEvent.Message("Turno guardado"))
            }.onFailure {
                _events.tryEmit(UiEvent.Message(it.message ?: "Error al guardar turno.", true))
            }
        }
    }

    fun updateShift(
        shiftId: Long,
        clockInMillis: Long,
        clockOutMillis: Long,
        unpaidBreakMinutes: Int,
        hourlyRateCrc: BigDecimal,
        notes: String,
        jobId: String,
        tags: List<String>
    ) {
        viewModelScope.launch {
            repository.updateShift(
                shiftId = shiftId,
                clockInMillis = clockInMillis,
                clockOutMillis = clockOutMillis,
                unpaidBreakMinutes = unpaidBreakMinutes,
                hourlyRateCrc = hourlyRateCrc,
                notes = notes,
                jobId = jobId,
                tags = tags,
                settings = uiState.value.settings
            ).onSuccess {
                _events.tryEmit(UiEvent.Message("Turno guardado"))
            }.onFailure {
                _events.tryEmit(UiEvent.Message(it.message ?: "No se pudo actualizar el turno.", true))
            }
        }
    }

    fun deleteShifts(shifts: List<ShiftEntity>) {
        viewModelScope.launch {
            repository.deleteShifts(shifts)
                .onSuccess {
                    filterNav.value = filterNav.value.copy(selectedIds = emptySet())
                    val msg = if (shifts.size > 1) "${shifts.size} turnos eliminados" else "Turno eliminado"
                    _events.tryEmit(UiEvent.Message(msg))
                }
                .onFailure { _events.tryEmit(UiEvent.Message(it.message ?: "No se pudo eliminar.", true)) }
        }
    }

    // Pagos FIFO y Marcar Pagados
    fun recordFifoPayment(jobId: String, amount: BigDecimal, dateIso: String, note: String) {
        viewModelScope.launch {
            val state = uiState.value
            val cur = state.settings.currencyCode
            repository.recordFifoPayment(jobId, amount, dateIso, note, state.shiftRows, cur)
                .onSuccess { count ->
                    _events.tryEmit(
                        UiEvent.Message(
                            "Pago de ${ShiftCalculator.formatMoney(amount, cur)} aplicado a $count ${if (count == 1) "turno" else "turnos"}"
                        )
                    )
                }
                .onFailure { _events.tryEmit(UiEvent.Message(it.message ?: "Error al registrar pago.", true)) }
        }
    }

    fun markShiftsAsPaid(shiftIds: Set<Long>) {
        viewModelScope.launch {
            val rows = uiState.value.shiftRows.filter { it.shift.id in shiftIds }
            repository.markShiftsAsPaid(rows)
                .onSuccess { count ->
                    filterNav.value = filterNav.value.copy(selectedIds = emptySet())
                    val msg = if (count > 1) "$count turnos marcados como pagados" else "Turno marcado como pagado"
                    _events.tryEmit(UiEvent.Message(msg))
                }
                .onFailure { _events.tryEmit(UiEvent.Message(it.message ?: "No se pudo marcar como pagado.", true)) }
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repository.deletePayment(payment)
                .onSuccess { _events.tryEmit(UiEvent.Message("Pago eliminado")) }
        }
    }

    // Deducciones
    fun saveDeduction(
        id: Long?,
        category: DeductionCategory,
        description: String,
        amountCrc: BigDecimal,
        dateEpochMillis: Long
    ) {
        viewModelScope.launch {
            repository.saveDeduction(id, category, description, amountCrc, dateEpochMillis)
                .onSuccess { _events.tryEmit(UiEvent.Message("Deducción guardada")) }
                .onFailure { _events.tryEmit(UiEvent.Message(it.message ?: "Error al guardar deducción.", true)) }
        }
    }

    fun deleteDeduction(deduction: DeductionEntity) {
        viewModelScope.launch {
            repository.deleteDeduction(deduction)
                .onSuccess { _events.tryEmit(UiEvent.Message("Deducción eliminada")) }
        }
    }

    // Trabajos y Ajustes
    fun saveJob(id: String?, name: String, rateText: String) {
        val rate = rateText.trim().takeIf { it.isNotEmpty() }?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        viewModelScope.launch {
            repository.saveJob(id, name, rate)
                .onSuccess { _events.tryEmit(UiEvent.Message("Trabajo guardado")) }
                .onFailure { _events.tryEmit(UiEvent.Message(it.message ?: "Error al guardar trabajo.", true)) }
        }
    }

    fun deleteJob(jobId: String) {
        viewModelScope.launch {
            repository.deleteJob(jobId)
                .onSuccess { _events.tryEmit(UiEvent.Message("Trabajo eliminado")) }
                .onFailure { _events.tryEmit(UiEvent.Message(it.message ?: "No se puede eliminar.", true)) }
        }
    }

    fun selectJob(jobId: String) {
        viewModelScope.launch { repository.updateSelectedJobId(jobId) }
    }

    fun updateHourlyRate(rateText: String) {
        val parsed = rateText.replace(",", "").trim().toBigDecimalOrNull()
        if (parsed == null || parsed <= BigDecimal.ZERO) {
            _events.tryEmit(UiEvent.Message("La tarifa debe ser mayor que cero.", true))
            return
        }
        viewModelScope.launch {
            repository.updateHourlyRate(parsed)
            _events.tryEmit(UiEvent.Message("Tarifa actualizada"))
        }
    }

    fun updateCurrency(code: String) {
        viewModelScope.launch {
            repository.updateCurrency(code)
            _events.tryEmit(UiEvent.Message("Moneda actualizada"))
        }
    }

    fun updateBakeryName(name: String) {
        viewModelScope.launch {
            repository.updateBakeryName(name)
            _events.tryEmit(UiEvent.Message("Nombre de panadería guardado"))
        }
    }

    fun updateEmployeeName(name: String) {
        viewModelScope.launch {
            repository.updateEmployeeName(name)
            _events.tryEmit(UiEvent.Message("Nombre de empleado guardado"))
        }
    }

    fun setLogoFromUri(uri: Uri) {
        viewModelScope.launch {
            repository.saveLogoLocally(uri)
                .onSuccess { savedUri ->
                    repository.updateLogoUri(savedUri)
                    _events.tryEmit(UiEvent.Message("Logo guardado localmente"))
                }
                .onFailure { _events.tryEmit(UiEvent.Message(it.message ?: "No se pudo guardar el logo.", true)) }
        }
    }

    fun removeLogo() {
        viewModelScope.launch {
            repository.removeLocalLogo()
            repository.updateLogoUri(null)
            _events.tryEmit(UiEvent.Message("Logo eliminado"))
        }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repository.updateDarkTheme(enabled) }
    }

    fun updateOvertime(enabled: Boolean, multiplierText: String, regularHoursText: String) {
        val mult = multiplierText.replace(",", ".").trim().toBigDecimalOrNull() ?: BigDecimal("1.5")
        val regHours = regularHoursText.replace(",", ".").trim().toBigDecimalOrNull() ?: BigDecimal("8")
        if (mult < BigDecimal.ONE || regHours <= BigDecimal.ZERO) {
            _events.tryEmit(UiEvent.Message("Revisa el multiplicador (≥ 1.0) y las horas regulares (> 0).", true))
            return
        }
        viewModelScope.launch {
            repository.updateOvertimeConfig(enabled, mult, regHours)
            _events.tryEmit(UiEvent.Message("Configuración de horas extra guardada"))
        }
    }

    // Exportaciones (CSV + Excel .xlsx semanal y mensual)
    fun exportCsv() {
        viewModelScope.launch {
            val state = uiState.value
            repository.exportShiftsCsv(state.shiftRows, state.settings.currencyCode)
                .onSuccess { file ->
                    _events.tryEmit(UiEvent.Message("CSV exportado. Puedes abrirlo en Excel."))
                    _events.tryEmit(UiEvent.ShareFile(file, "text/csv", "Compartir CSV"))
                }
                .onFailure { _events.tryEmit(UiEvent.Message("Error al exportar CSV: ${it.message}", true)) }
        }
    }

    fun exportWeeklyXlsx(weekStart: LocalDate) {
        viewModelScope.launch {
            val state = uiState.value
            excelExporter.exportWeeklyReport(weekStart, state.completedShifts, state.deductions, state.settings)
                .onSuccess { file ->
                    _events.tryEmit(UiEvent.Message("Excel semanal generado: ${file.name}"))
                    _events.tryEmit(
                        UiEvent.ShareFile(
                            file,
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "Compartir reporte .xlsx"
                        )
                    )
                }
                .onFailure { _events.tryEmit(UiEvent.Message("Error al generar Excel: ${it.message}", true)) }
        }
    }

    fun exportMonthlyXlsx(yearMonthDate: LocalDate) {
        viewModelScope.launch {
            val state = uiState.value
            excelExporter.exportMonthlyReport(yearMonthDate, state.completedShifts, state.deductions, state.settings)
                .onSuccess { file ->
                    _events.tryEmit(UiEvent.Message("Excel mensual generado: ${file.name}"))
                    _events.tryEmit(
                        UiEvent.ShareFile(
                            file,
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "Compartir reporte .xlsx"
                        )
                    )
                }
                .onFailure { _events.tryEmit(UiEvent.Message("Error al generar Excel: ${it.message}", true)) }
        }
    }

    // Respaldos JSON
    fun createBackup(shareAfter: Boolean = false) {
        viewModelScope.launch {
            repository.createLocalBackupJson()
                .onSuccess { file ->
                    backupsFlow.value = repository.listLocalBackups()
                    _events.tryEmit(UiEvent.Message("Respaldo creado"))
                    if (shareAfter) {
                        _events.tryEmit(UiEvent.ShareFile(file, "application/json", "Guardar respaldo JSON"))
                    }
                }
                .onFailure { _events.tryEmit(UiEvent.Message("Error al crear respaldo: ${it.message}", true)) }
        }
    }

    fun restoreBackupFile(file: File) {
        viewModelScope.launch {
            repository.restoreFromBackupFile(file)
                .onSuccess {
                    backupsFlow.value = repository.listLocalBackups()
                    _events.tryEmit(UiEvent.Message("Respaldo restaurado"))
                }
                .onFailure { _events.tryEmit(UiEvent.Message("No se pudo restaurar: archivo inválido.", true)) }
        }
    }

    fun restoreBackupUri(uri: Uri) {
        viewModelScope.launch {
            repository.restoreFromUri(uri)
                .onSuccess {
                    backupsFlow.value = repository.listLocalBackups()
                    _events.tryEmit(UiEvent.Message("Respaldo restaurado"))
                }
                .onFailure { _events.tryEmit(UiEvent.Message("No se pudo restaurar: archivo inválido.", true)) }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
                .onSuccess {
                    filterNav.value = FilterNavState()
                    _events.tryEmit(UiEvent.Message("Datos eliminados"))
                }
                .onFailure { _events.tryEmit(UiEvent.Message("Error al borrar datos.", true)) }
        }
    }

    fun dateFromMillis(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ShiftCalculator.zoneId()).toLocalDate()

    class Factory(
        private val repository: ShiftRepository,
        private val excelExporter: ExcelExporter
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ShiftViewModel(repository, excelExporter) as T
    }
}
