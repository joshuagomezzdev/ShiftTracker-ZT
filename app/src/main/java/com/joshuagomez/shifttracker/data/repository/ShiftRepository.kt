package com.joshuagomez.shifttracker.data.repository

import android.content.Context
import android.net.Uri
import com.joshuagomez.shifttracker.data.local.SettingsDataStore
import com.joshuagomez.shifttracker.data.local.ShiftDao
import com.joshuagomez.shifttracker.data.model.AppSettings
import com.joshuagomez.shifttracker.data.model.DeductionCategory
import com.joshuagomez.shifttracker.data.model.DeductionEntity
import com.joshuagomez.shifttracker.data.model.JobEntity
import com.joshuagomez.shifttracker.data.model.PaymentAllocationEntity
import com.joshuagomez.shifttracker.data.model.PaymentEntity
import com.joshuagomez.shifttracker.data.model.ShiftEntity
import com.joshuagomez.shifttracker.data.model.ShiftSummaryRow
import com.joshuagomez.shifttracker.domain.ShiftCalculator
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.util.UUID

class ShiftRepository(
    private val context: Context,
    private val shiftDao: ShiftDao,
    private val settingsDataStore: SettingsDataStore
) {
    val jobsFlow: Flow<List<JobEntity>> = shiftDao.observeAllJobs()
    val activeShiftFlow: Flow<ShiftEntity?> = shiftDao.observeActiveShift()
    val completedShiftsFlow: Flow<List<ShiftEntity>> = shiftDao.observeCompletedShifts()
    val deductionsFlow: Flow<List<DeductionEntity>> = shiftDao.observeAllDeductions()
    val paymentsFlow: Flow<List<PaymentEntity>> = shiftDao.observeAllPayments()
    val allocationsFlow: Flow<List<PaymentAllocationEntity>> = shiftDao.observeAllAllocations()
    val settingsFlow: Flow<AppSettings> = settingsDataStore.settingsFlow

    suspend fun ensureDefaultJob() {
        if (shiftDao.getAllJobsOnce().isEmpty()) {
            shiftDao.insertJob(JobEntity(id = "j0", name = "General", hourlyRate = BigDecimal.ZERO))
        }
    }

    // Jobs CRUD
    suspend fun saveJob(id: String?, name: String, hourlyRate: BigDecimal): Result<Unit> {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || hourlyRate < BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("Escribe un nombre y una tarifa válida."))
        }
        val allJobs = shiftDao.getAllJobsOnce()
        if (allJobs.any { it.id != id && it.name.equals(cleanName, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Ya existe un trabajo con ese nombre."))
        }
        val targetId = id ?: ("j_" + UUID.randomUUID().toString().take(8))
        return runCatching {
            shiftDao.insertJob(JobEntity(id = targetId, name = cleanName, hourlyRate = hourlyRate))
        }
    }

    suspend fun deleteJob(jobId: String): Result<Unit> {
        val allJobs = shiftDao.getAllJobsOnce()
        if (allJobs.size <= 1) {
            return Result.failure(IllegalStateException("Debe existir al menos un trabajo."))
        }
        val active = shiftDao.getActiveShiftOnce()
        if (shiftDao.countShiftsForJob(jobId) > 0 || active?.jobId == jobId) {
            return Result.failure(IllegalStateException("Este trabajo tiene turnos registrados y no se puede eliminar."))
        }
        val target = allJobs.find { it.id == jobId }
            ?: return Result.failure(IllegalArgumentException("Trabajo no encontrado."))
        return runCatching {
            shiftDao.deleteJob(target)
            val fallback = allJobs.first { it.id != jobId }.id
            settingsDataStore.updateSelectedJobId(fallback)
        }
    }

    // Clock In / Clock Out
    suspend fun clockIn(
        hourlyRateCrc: BigDecimal,
        jobId: String = "j0",
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Long> {
        val existingActive = shiftDao.getActiveShiftOnce()
        if (existingActive != null || shiftDao.countActiveShifts() > 0) {
            return Result.failure(IllegalStateException("Ya existe una jornada activa. Realiza CLOCK OUT primero."))
        }
        val shift = ShiftEntity(
            clockInEpochMillis = nowMillis,
            clockOutEpochMillis = null,
            unpaidBreakMinutes = 0,
            hourlyRateCrc = hourlyRateCrc,
            isManual = false,
            isActive = true,
            notes = "",
            jobId = jobId,
            tags = emptyList(),
            createdAtEpochMillis = nowMillis
        )
        return runCatching { shiftDao.insertShift(shift) }
    }

    suspend fun clockOut(
        unpaidBreakMinutes: Int = 0,
        notes: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Result<ShiftEntity> {
        val active = shiftDao.getActiveShiftOnce()
            ?: return Result.failure(IllegalStateException("No hay ninguna jornada activa."))

        if (nowMillis < active.clockInEpochMillis) {
            return Result.failure(IllegalArgumentException("La hora de salida no puede ser anterior a la entrada."))
        }
        val totalMinutes = (nowMillis - active.clockInEpochMillis) / 60_000L
        if (totalMinutes < 1L) {
            shiftDao.deleteShift(active)
            return Result.failure(IllegalArgumentException("El turno duró menos de un minuto y no se guardó."))
        }
        if (unpaidBreakMinutes < 0 || unpaidBreakMinutes.toLong() >= totalMinutes) {
            return Result.failure(IllegalArgumentException("El descanso debe ser menor que la duración del turno."))
        }

        val updated = active.copy(
            clockOutEpochMillis = nowMillis,
            unpaidBreakMinutes = unpaidBreakMinutes,
            notes = notes.trim(),
            isActive = false
        )
        return runCatching {
            shiftDao.updateShift(updated)
            updated
        }
    }

    // Turnos manuales (crear y editar cualquier turno completado con validaciones HTML + Kotlin)
    suspend fun addPreviousShift(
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
    ): Result<Long> {
        if (clockOutMillis <= clockInMillis) {
            return Result.failure(IllegalArgumentException("La hora de salida debe ser posterior a la hora de entrada."))
        }
        val durationMins = (clockOutMillis - clockInMillis) / 60_000L
        if (unpaidBreakMinutes < 0 || unpaidBreakMinutes.toLong() >= durationMins) {
            return Result.failure(IllegalArgumentException("El descanso no puede ser igual o mayor que la duración del turno."))
        }
        if (hourlyRateCrc < BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("No se permiten montos negativos."))
        }
        if (shiftDao.countExactDuplicateShift(clockInMillis, clockOutMillis, jobId) > 0) {
            return Result.failure(IllegalArgumentException("Ya existe un turno con el mismo horario y trabajo."))
        }

        val shift = ShiftEntity(
            clockInEpochMillis = clockInMillis,
            clockOutEpochMillis = clockOutMillis,
            unpaidBreakMinutes = unpaidBreakMinutes,
            hourlyRateCrc = hourlyRateCrc,
            isManual = true,
            isActive = false,
            notes = notes.trim(),
            jobId = jobId,
            tags = tags.distinct(),
            createdAtEpochMillis = System.currentTimeMillis()
        )

        return runCatching {
            val shiftId = shiftDao.insertShift(shift)
            if (deductionAmountCrc != null && deductionAmountCrc > BigDecimal.ZERO) {
                val desc = deductionDescription.trim().ifEmpty { "Deducción de turno" }
                shiftDao.insertDeduction(
                    DeductionEntity(
                        shiftId = shiftId,
                        category = deductionCategory,
                        description = desc,
                        amountCrc = deductionAmountCrc,
                        dateEpochMillis = clockInMillis
                    )
                )
            }
            shiftId
        }
    }

    suspend fun updateShift(
        shiftId: Long,
        clockInMillis: Long,
        clockOutMillis: Long,
        unpaidBreakMinutes: Int,
        hourlyRateCrc: BigDecimal,
        notes: String,
        jobId: String,
        tags: List<String>,
        settings: AppSettings
    ): Result<Unit> {
        val current = shiftDao.getShiftById(shiftId)
            ?: return Result.failure(IllegalArgumentException("No se encontró el turno."))
        if (current.isActive) {
            return Result.failure(IllegalStateException("No se puede editar una jornada activa."))
        }
        if (clockOutMillis <= clockInMillis) {
            return Result.failure(IllegalArgumentException("La salida debe ser posterior a la entrada."))
        }
        val durationMins = (clockOutMillis - clockInMillis) / 60_000L
        if (unpaidBreakMinutes < 0 || unpaidBreakMinutes.toLong() >= durationMins) {
            return Result.failure(IllegalArgumentException("El descanso no puede ser igual o mayor que la duración del turno."))
        }
        if (hourlyRateCrc < BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("La tarifa no puede ser negativa."))
        }

        val candidate = current.copy(
            clockInEpochMillis = clockInMillis,
            clockOutEpochMillis = clockOutMillis,
            unpaidBreakMinutes = unpaidBreakMinutes,
            hourlyRateCrc = hourlyRateCrc,
            notes = notes.trim(),
            jobId = jobId,
            tags = tags.distinct()
        )
        val newGross = ShiftCalculator.calculateGrossPay(candidate, settings)
        val existingAllocs = shiftDao.getAllocationsForShift(shiftId)
        val paidSoFar = existingAllocs.fold(BigDecimal.ZERO) { acc, a -> acc.add(a.amount) }

        if (paidSoFar > newGross.add(BigDecimal("0.005"))) {
            return Result.failure(
                IllegalArgumentException("Este turno ya tiene ${ShiftCalculator.formatMoney(paidSoFar, settings.currencyCode)} pagados; el monto no puede ser menor.")
            )
        }
        if (current.jobId != jobId && paidSoFar > BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("No puedes cambiar el trabajo de un turno con pagos aplicados."))
        }

        return runCatching { shiftDao.updateShift(candidate) }
    }

    suspend fun deleteShifts(shifts: List<ShiftEntity>): Result<Unit> {
        if (shifts.any { it.isActive }) {
            return Result.failure(IllegalStateException("No se puede eliminar una jornada activa."))
        }
        return runCatching { shiftDao.deleteShiftsAndReconcile(shifts) }
    }

    // Pagos FIFO (igual que HTML payForm + markPaid)
    suspend fun recordFifoPayment(
        jobId: String,
        amount: BigDecimal,
        dateIso: String,
        note: String,
        shiftRows: List<ShiftSummaryRow>,
        currencyCode: String
    ): Result<Int> {
        if (amount <= BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("Ingresa un monto mayor que cero."))
        }
        val pendingTotal = shiftRows
            .filter { it.shift.jobId == jobId }
            .fold(BigDecimal.ZERO) { acc, r -> acc.add(r.balanceDue) }
            .setScale(2, RoundingMode.HALF_UP)

        if (pendingTotal <= BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("Este trabajo no tiene turnos pendientes."))
        }
        if (amount > pendingTotal.add(BigDecimal("0.005"))) {
            return Result.failure(
                IllegalArgumentException("El pago supera el saldo pendiente (${ShiftCalculator.formatMoney(pendingTotal, currencyCode)}).")
            )
        }
        if (dateIso.isBlank() || dateIso > LocalDate.now().toString()) {
            return Result.failure(IllegalArgumentException("La fecha del pago no es válida."))
        }

        val fifo = ShiftCalculator.calculateFifo(jobId, amount.min(pendingTotal), shiftRows)
        if (fifo.distributions.isEmpty()) {
            return Result.failure(IllegalStateException("No se encontraron turnos aplicables."))
        }

        val paymentId = "pay_" + UUID.randomUUID().toString().take(10)
        val totalApplied = fifo.distributions.fold(BigDecimal.ZERO) { acc, d -> acc.add(d.amount) }
            .setScale(2, RoundingMode.HALF_UP)

        val payment = PaymentEntity(
            id = paymentId,
            dateIso = dateIso,
            jobId = jobId,
            amount = totalApplied,
            note = note.trim(),
            createdAtEpochMillis = System.currentTimeMillis()
        )
        val allocations = fifo.distributions.map {
            PaymentAllocationEntity(paymentId = paymentId, shiftId = it.shiftId, amount = it.amount)
        }
        return runCatching {
            shiftDao.recordPaymentWithAllocations(payment, allocations)
            allocations.size
        }
    }

    suspend fun markShiftsAsPaid(targetRows: List<ShiftSummaryRow>): Result<Int> {
        val unpaid = targetRows.filter { it.balanceDue >= BigDecimal("0.01") }
        if (unpaid.isEmpty()) {
            return Result.failure(IllegalArgumentException("La selección no tiene saldo pendiente."))
        }
        val paymentId = "pay_" + UUID.randomUUID().toString().take(10)
        val distinctJobs = unpaid.map { it.shift.jobId }.distinct()
        val total = unpaid.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.balanceDue) }.setScale(2, RoundingMode.HALF_UP)

        val payment = PaymentEntity(
            id = paymentId,
            dateIso = LocalDate.now().toString(),
            jobId = if (distinctJobs.size == 1) distinctJobs.first() else null,
            amount = total,
            note = "Marcado como pagado",
            createdAtEpochMillis = System.currentTimeMillis()
        )
        val allocations = unpaid.map {
            PaymentAllocationEntity(paymentId = paymentId, shiftId = it.shift.id, amount = it.balanceDue)
        }
        return runCatching {
            shiftDao.recordPaymentWithAllocations(payment, allocations)
            unpaid.size
        }
    }

    suspend fun deletePayment(payment: PaymentEntity): Result<Unit> =
        runCatching { shiftDao.deletePaymentAndAllocations(payment) }

    // Deducciones (crear, editar y eliminar)
    suspend fun saveDeduction(
        id: Long?,
        category: DeductionCategory,
        description: String,
        amountCrc: BigDecimal,
        dateEpochMillis: Long,
        shiftId: Long? = null
    ): Result<Unit> {
        if (amountCrc <= BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("Revisa fecha, descripción y un monto mayor que cero."))
        }
        val cleanDesc = description.trim().ifEmpty { category.labelEs }
        return runCatching {
            if (id != null && id > 0L) {
                shiftDao.updateDeduction(
                    DeductionEntity(
                        id = id,
                        shiftId = shiftId,
                        category = category,
                        description = cleanDesc,
                        amountCrc = amountCrc,
                        dateEpochMillis = dateEpochMillis
                    )
                )
            } else {
                shiftDao.insertDeduction(
                    DeductionEntity(
                        shiftId = shiftId,
                        category = category,
                        description = cleanDesc,
                        amountCrc = amountCrc,
                        dateEpochMillis = dateEpochMillis
                    )
                )
            }
        }
    }

    suspend fun deleteDeduction(deduction: DeductionEntity): Result<Unit> =
        runCatching { shiftDao.deleteDeduction(deduction) }

    // Settings
    suspend fun updateHourlyRate(rate: BigDecimal) = settingsDataStore.updateHourlyRate(rate)
    suspend fun updateCurrency(code: String) = settingsDataStore.updateCurrency(code)
    suspend fun updateSelectedJobId(jobId: String) = settingsDataStore.updateSelectedJobId(jobId)
    suspend fun updateBakeryName(name: String) = settingsDataStore.updateBakeryName(name)
    suspend fun updateEmployeeName(name: String) = settingsDataStore.updateEmployeeName(name)
    suspend fun updateLogoUri(uriString: String?) = settingsDataStore.updateLogoUri(uriString)
    suspend fun updateDarkTheme(enabled: Boolean) = settingsDataStore.updateDarkTheme(enabled)
    suspend fun updateOvertimeConfig(enabled: Boolean, multiplier: BigDecimal, regularDailyHours: BigDecimal) =
        settingsDataStore.updateOvertimeConfig(enabled, multiplier, regularDailyHours)

    fun saveLogoLocally(pickedUri: Uri): Result<String> = runCatching {
        val logoDir = File(context.filesDir, "branding").apply { mkdirs() }
        val destFile = File(logoDir, "bakery_logo.png")
        context.contentResolver.openInputStream(pickedUri)?.use { input ->
            FileOutputStream(destFile).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("No se pudo leer la imagen seleccionada.")
        Uri.fromFile(destFile).toString()
    }

    fun removeLocalLogo() {
        File(File(context.filesDir, "branding"), "bakery_logo.png").delete()
    }

    // Exportar CSV (de la versión HTML)
    suspend fun exportShiftsCsv(
        shifts: List<ShiftSummaryRow>,
        currencyCode: String
    ): Result<File> = runCatching {
        val outDir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val file = File(outDir, "ShiftTracker-turnos-${LocalDate.now()}.csv")
        val zone = ShiftCalculator.zoneId()
        val sb = StringBuilder("﻿")
        sb.appendLine("\"Fecha\";\"Trabajo\";\"CLOCK IN\";\"CLOCK OUT\";\"Minutos pagados\";\"Descanso (min)\";\"Horas\";\"Tarifa por hora\";\"Monto\";\"Pagado\";\"Pendiente\";\"Estado\";\"Etiquetas\";\"Nota\"")

        for (r in shifts.sortedBy { it.shift.clockInEpochMillis }) {
            val s = r.shift
            val dateStr = Instant.ofEpochMilli(s.clockInEpochMillis).atZone(zone).toLocalDate().toString()
            val outStr = s.clockOutEpochMillis?.let { ShiftCalculator.formatTime(it) } ?: "--:--"
            val hoursStr = String.format(Locale.US, "%.2f", r.paidMinutes / 60.0)
            val cols = listOf(
                dateStr,
                r.jobName,
                ShiftCalculator.formatTime(s.clockInEpochMillis),
                outStr,
                r.paidMinutes.toString(),
                s.unpaidBreakMinutes.toString(),
                hoursStr,
                s.hourlyRateCrc.toPlainString(),
                r.grossPayCrc.toPlainString(),
                r.paidAmount.toPlainString(),
                r.balanceDue.toPlainString(),
                r.paymentStatus.labelEs,
                s.tags.joinToString(", "),
                s.notes
            )
            sb.appendLine(cols.joinToString(";") { "\"${it.replace("\"", "\"\"")}\"" })
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        file
    }

    // Respaldos JSON unificados (compatible con HTML v2 y Kotlin v1)
    suspend fun createLocalBackupJson(): Result<File> = runCatching {
        val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(backupDir, "ShiftTracker_Backup_$stamp.json")

        val jobs = shiftDao.getAllJobsOnce()
        val completed = shiftDao.getCompletedShiftsOnce()
        val active = shiftDao.getActiveShiftOnce()
        val allShifts = if (active != null) listOf(active) + completed else completed
        val deductions = shiftDao.getAllDeductionsOnce()
        val payments = shiftDao.getAllPaymentsOnce()
        val allocations = shiftDao.getAllAllocationsOnce().groupBy { it.paymentId }

        val root = JSONObject().apply {
            put("app", "ShiftTracker")
            put("version", 2)
            put("credit", "Made by Joshua Gómez")
            put("exportedAtEpochMillis", System.currentTimeMillis())

            put("jobs", JSONArray().apply {
                for (j in jobs) {
                    put(JSONObject().apply {
                        put("id", j.id)
                        put("name", j.name)
                        put("hourlyRate", j.hourlyRate.toPlainString())
                    })
                }
            })

            put("shifts", JSONArray().apply {
                for (s in allShifts) {
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("clockInEpochMillis", s.clockInEpochMillis)
                        put("clockOutEpochMillis", s.clockOutEpochMillis ?: JSONObject.NULL)
                        put("unpaidBreakMinutes", s.unpaidBreakMinutes)
                        put("hourlyRateCrc", s.hourlyRateCrc.toPlainString())
                        put("isManual", s.isManual)
                        put("isActive", s.isActive)
                        put("notes", s.notes)
                        put("jobId", s.jobId)
                        put("tags", JSONArray(s.tags))
                        put("createdAtEpochMillis", s.createdAtEpochMillis)
                    })
                }
            })

            put("deductions", JSONArray().apply {
                for (d in deductions) {
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("shiftId", d.shiftId ?: JSONObject.NULL)
                        put("category", d.category.name)
                        put("description", d.description)
                        put("amountCrc", d.amountCrc.toPlainString())
                        put("dateEpochMillis", d.dateEpochMillis)
                    })
                }
            })

            put("payments", JSONArray().apply {
                for (p in payments) {
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("dateIso", p.dateIso)
                        put("jobId", p.jobId ?: JSONObject.NULL)
                        put("amount", p.amount.toPlainString())
                        put("note", p.note)
                        put("createdAtEpochMillis", p.createdAtEpochMillis)
                        put("dist", JSONArray().apply {
                            for (a in allocations[p.id].orEmpty()) {
                                put(JSONObject().apply {
                                    put("shiftId", a.shiftId)
                                    put("amount", a.amount.toPlainString())
                                })
                            }
                        })
                    })
                }
            })
        }

        file.writeText(root.toString(2), Charsets.UTF_8)
        file
    }

    fun listLocalBackups(): List<File> {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) return emptyList()
        return dir.listFiles()?.filter { it.isFile && it.extension == "json" }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    suspend fun restoreFromJsonString(content: String): Result<Unit> = runCatching {
        val rawRoot = JSONObject(content)
        val root = rawRoot.optJSONObject("data") ?: rawRoot

        val jobs = mutableListOf<JobEntity>()
        val jobsArr = root.optJSONArray("jobs")
        if (jobsArr != null && jobsArr.length() > 0) {
            for (i in 0 until jobsArr.length()) {
                val o = jobsArr.getJSONObject(i)
                val rateStr = o.optString("hourlyRate", o.optString("rate", "0"))
                jobs.add(
                    JobEntity(
                        id = o.optString("id", "j$i"),
                        name = o.optString("name", "General"),
                        hourlyRate = rateStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
                    )
                )
            }
        }
        if (jobs.isEmpty()) {
            jobs.add(JobEntity(id = "j0", name = "General", hourlyRate = BigDecimal.ZERO))
        }
        val validJobIds = jobs.map { it.id }.toSet()
        val defaultJobId = jobs.first().id

        val shiftsArr = root.optJSONArray("shifts") ?: JSONArray()
        val shifts = mutableListOf<ShiftEntity>()
        for (i in 0 until shiftsArr.length()) {
            val o = shiftsArr.getJSONObject(i)
            val rawJobId = o.optString("jobId", defaultJobId)
            val tagsArr = o.optJSONArray("tags")
            val tags = if (tagsArr != null) List(tagsArr.length()) { idx -> tagsArr.optString(idx) }.filter { it.isNotBlank() } else emptyList()

            val clockInMillis = if (o.has("clockInEpochMillis")) {
                o.getLong("clockInEpochMillis")
            } else {
                Instant.parse(o.getString("start")).toEpochMilli()
            }
            val clockOutMillis = when {
                o.has("clockOutEpochMillis") && !o.isNull("clockOutEpochMillis") -> o.getLong("clockOutEpochMillis")
                o.has("end") && !o.isNull("end") -> Instant.parse(o.getString("end")).toEpochMilli()
                else -> null
            }
            val rateStr = when {
                o.has("hourlyRateCrc") -> o.getString("hourlyRateCrc")
                o.has("rateAtTime") -> o.optString("rateAtTime", "1300")
                else -> "1300"
            }

            shifts.add(
                ShiftEntity(
                    id = o.optLong("id", (i + 1).toLong()),
                    clockInEpochMillis = clockInMillis,
                    clockOutEpochMillis = clockOutMillis,
                    unpaidBreakMinutes = o.optInt("unpaidBreakMinutes", o.optInt("breakMinutes", 0)),
                    hourlyRateCrc = BigDecimal(rateStr),
                    isManual = o.optBoolean("isManual", false),
                    isActive = o.optBoolean("isActive", false),
                    notes = o.optString("notes", o.optString("note", "")),
                    jobId = if (rawJobId in validJobIds) rawJobId else defaultJobId,
                    tags = tags,
                    createdAtEpochMillis = o.optLong("createdAtEpochMillis", clockInMillis)
                )
            )
        }
        val validShiftIds = shifts.map { it.id }.toSet()

        val deductionsArr = root.optJSONArray("deductions") ?: JSONArray()
        val deductions = mutableListOf<DeductionEntity>()
        val zone = ShiftCalculator.zoneId()
        for (i in 0 until deductionsArr.length()) {
            val o = deductionsArr.getJSONObject(i)
            val catName = o.optString("category", DeductionCategory.ADELANTO.name)
            val dateMillis = if (o.has("dateEpochMillis")) {
                o.getLong("dateEpochMillis")
            } else {
                LocalDate.parse(o.getString("date")).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            }
            val amtStr = if (o.has("amountCrc")) o.getString("amountCrc") else o.optString("amount", "0")
            deductions.add(
                DeductionEntity(
                    id = o.optLong("id", 0L),
                    shiftId = if (o.isNull("shiftId")) null else o.optLong("shiftId"),
                    category = runCatching { DeductionCategory.valueOf(catName) }.getOrDefault(DeductionCategory.ADELANTO),
                    description = o.optString("description", ""),
                    amountCrc = BigDecimal(amtStr),
                    dateEpochMillis = dateMillis
                )
            )
        }

        val paymentsArr = root.optJSONArray("payments") ?: JSONArray()
        val payments = mutableListOf<PaymentEntity>()
        val allocations = mutableListOf<PaymentAllocationEntity>()
        for (i in 0 until paymentsArr.length()) {
            val o = paymentsArr.getJSONObject(i)
            val pid = o.optString("id", "pay_$i")
            val distArr = o.optJSONArray("dist") ?: JSONArray()
            val validAllocs = mutableListOf<PaymentAllocationEntity>()
            for (k in 0 until distArr.length()) {
                val a = distArr.getJSONObject(k)
                val sid = a.optLong("shiftId", -1L)
                if (sid in validShiftIds) {
                    validAllocs.add(
                        PaymentAllocationEntity(
                            paymentId = pid,
                            shiftId = sid,
                            amount = BigDecimal(a.optString("amount", "0"))
                        )
                    )
                }
            }
            if (validAllocs.isNotEmpty()) {
                val rawJ = if (o.isNull("jobId")) null else o.optString("jobId", null)
                payments.add(
                    PaymentEntity(
                        id = pid,
                        dateIso = o.optString("dateIso", o.optString("date", LocalDate.now().toString())),
                        jobId = if (rawJ != null && rawJ in validJobIds) rawJ else null,
                        amount = validAllocs.fold(BigDecimal.ZERO) { acc, x -> acc.add(x.amount) }
                            .setScale(2, RoundingMode.HALF_UP),
                        note = o.optString("note", ""),
                        createdAtEpochMillis = o.optLong("createdAtEpochMillis", System.currentTimeMillis())
                    )
                )
                allocations.addAll(validAllocs)
            }
        }

        shiftDao.restoreAllData(jobs, shifts, deductions, payments, allocations)
    }

    suspend fun restoreFromBackupFile(file: File): Result<Unit> =
        restoreFromJsonString(file.readText(Charsets.UTF_8))

    suspend fun restoreFromUri(uri: Uri): Result<Unit> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
        restoreFromJsonString(text).getOrThrow()
    }

    suspend fun clearAllData(): Result<Unit> = runCatching {
        shiftDao.clearAllUserData(JobEntity(id = "j0", name = "General", hourlyRate = BigDecimal.ZERO))
        settingsDataStore.resetToDefaults()
    }
}
