package com.joshuagomez.shifttracker.domain

import com.joshuagomez.shifttracker.data.model.AguinaldoPeriodSummary
import com.joshuagomez.shifttracker.data.model.AppSettings
import com.joshuagomez.shifttracker.data.model.DeductionEntity
import com.joshuagomez.shifttracker.data.model.JobEntity
import com.joshuagomez.shifttracker.data.model.PaymentAllocationEntity
import com.joshuagomez.shifttracker.data.model.PeriodEarningsSummary
import com.joshuagomez.shifttracker.data.model.ShiftEntity
import com.joshuagomez.shifttracker.data.model.ShiftPaymentStatus
import com.joshuagomez.shifttracker.data.model.ShiftSummaryRow
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.max

data class FifoAllocationItem(
    val shiftId: Long,
    val amount: BigDecimal
)

data class FifoResult(
    val distributions: List<FifoAllocationItem>,
    val remainingUnallocated: BigDecimal
)

data class ChartBucket(
    val shortLabel: String,
    val fullLabel: String,
    val amount: BigDecimal
)

enum class PeriodMode(val labelEs: String) {
    DAY("Hoy"),
    WEEK("Semana"),
    MONTH("Mes"),
    YEAR("Año"),
    ALL("Todo")
}

object ShiftCalculator {

    private val crcLocale = Locale("es", "CR")
    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", crcLocale)
    private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", crcLocale)
    private val dayHeaderFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", crcLocale)
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", crcLocale)
    private val time24Formatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", crcLocale)
    private val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", crcLocale)
    private val dayNameFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", crcLocale)

    fun zoneId(): ZoneId = ZoneId.systemDefault()

    fun paidMinutes(shift: ShiftEntity, nowMillis: Long = System.currentTimeMillis()): Long {
        val endMillis = if (shift.isActive) nowMillis else (shift.clockOutEpochMillis ?: shift.clockInEpochMillis)
        val totalMillis = max(0L, endMillis - shift.clockInEpochMillis)
        val totalMinutes = totalMillis / 60_000L
        val breakMinutes = max(0, shift.unpaidBreakMinutes).toLong()
        return max(0L, totalMinutes - breakMinutes)
    }

    fun elapsedSecondsForActiveShift(shift: ShiftEntity, nowMillis: Long = System.currentTimeMillis()): Long {
        val totalMillis = max(0L, nowMillis - shift.clockInEpochMillis)
        val breakMillis = max(0, shift.unpaidBreakMinutes).toLong() * 60_000L
        return max(0L, (totalMillis - breakMillis) / 1000L)
    }

    fun formatHms(totalSeconds: Long): String {
        val safe = max(0L, totalSeconds)
        val hrs = safe / 3600L
        val mins = (safe % 3600L) / 60L
        val secs = safe % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }

    fun formatHoursDecimal(minutes: Long): BigDecimal =
        BigDecimal(minutes).divide(BigDecimal("60"), 2, RoundingMode.HALF_UP)

    fun formatHoursShort(minutes: Long): String =
        String.format(Locale.US, "%.1f h", minutes / 60.0)

    fun formatDurationLong(minutes: Long): String {
        val safe = max(0L, minutes)
        return "${safe / 60L} h ${safe % 60L} min"
    }

    fun effectiveHourlyRate(jobId: String, jobs: List<JobEntity>, settings: AppSettings): BigDecimal {
        val job = jobs.find { it.id == jobId }
        return if (job != null && job.hourlyRate > BigDecimal.ZERO) job.hourlyRate else settings.hourlyRateCrc
    }

    fun calculateGrossPay(
        shift: ShiftEntity,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): BigDecimal {
        val minutes = paidMinutes(shift, nowMillis)
        if (minutes <= 0L) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

        val hours = BigDecimal(minutes).divide(BigDecimal("60"), 6, RoundingMode.HALF_UP)
        val baseRate = shift.hourlyRateCrc

        if (!settings.overtimeEnabled) {
            return hours.multiply(baseRate).setScale(2, RoundingMode.HALF_UP)
        }

        val regularCap = settings.regularDailyHours.max(BigDecimal.ZERO)
        return if (hours <= regularCap) {
            hours.multiply(baseRate).setScale(2, RoundingMode.HALF_UP)
        } else {
            val regularPay = regularCap.multiply(baseRate)
            val extraHours = hours.subtract(regularCap)
            val extraPay = extraHours.multiply(baseRate).multiply(settings.overtimeMultiplier)
            regularPay.add(extraPay).setScale(2, RoundingMode.HALF_UP)
        }
    }

    fun buildShiftRows(
        shifts: List<ShiftEntity>,
        deductions: List<DeductionEntity>,
        allocations: List<PaymentAllocationEntity>,
        jobs: List<JobEntity>,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ShiftSummaryRow> {
        val deductionsByShift = deductions.filter { it.shiftId != null }.groupBy { it.shiftId }
        val paidByShift = allocations.groupBy { it.shiftId }.mapValues { (_, list) ->
            list.fold(BigDecimal.ZERO) { acc, a -> acc.add(a.amount) }.setScale(2, RoundingMode.HALF_UP)
        }
        val jobMap = jobs.associateBy { it.id }

        return shifts.map { shift ->
            val gross = calculateGrossPay(shift, settings, nowMillis)
            val rawPaid = paidByShift[shift.id] ?: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            val paid = rawPaid.min(gross).setScale(2, RoundingMode.HALF_UP)
            val balance = gross.subtract(paid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

            val payStatus = when {
                balance < BigDecimal("0.01") -> ShiftPaymentStatus.PAID
                paid > BigDecimal.ZERO -> ShiftPaymentStatus.PARTIAL
                else -> ShiftPaymentStatus.PENDING
            }

            val shiftDeductions = deductionsByShift[shift.id].orEmpty()
                .fold(BigDecimal.ZERO) { acc, d -> acc.add(d.amountCrc) }
                .setScale(2, RoundingMode.HALF_UP)
            val net = gross.subtract(shiftDeductions).setScale(2, RoundingMode.HALF_UP)

            ShiftSummaryRow(
                shift = shift,
                jobName = jobMap[shift.jobId]?.name ?: "General",
                grossPayCrc = gross,
                paidAmount = paid,
                balanceDue = balance,
                paymentStatus = payStatus,
                deductionsCrc = shiftDeductions,
                netPayCrc = net,
                paidMinutes = paidMinutes(shift, nowMillis)
            )
        }
    }

    // Reparto FIFO exacto de la versión HTML: primero los turnos impagos más antiguos del trabajo
    fun calculateFifo(
        jobId: String,
        amountToApply: BigDecimal,
        shiftRows: List<ShiftSummaryRow>
    ): FifoResult {
        var left = amountToApply.setScale(2, RoundingMode.HALF_UP)
        val dist = mutableListOf<FifoAllocationItem>()
        val unpaidOldestFirst = shiftRows
            .filter { it.shift.jobId == jobId && it.balanceDue >= BigDecimal("0.01") }
            .sortedBy { it.shift.clockInEpochMillis }

        for (row in unpaidOldestFirst) {
            if (left <= BigDecimal.ZERO) break
            val take = left.min(row.balanceDue).setScale(2, RoundingMode.HALF_UP)
            if (take > BigDecimal.ZERO) {
                dist.add(FifoAllocationItem(shiftId = row.shift.id, amount = take))
                left = left.subtract(take).setScale(2, RoundingMode.HALF_UP)
            }
        }
        return FifoResult(distributions = dist, remainingUnallocated = left)
    }

    fun periodBoundsMillis(mode: PeriodMode, offset: Int, nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val zone = zoneId()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return when (mode) {
            PeriodMode.ALL -> {
                val s = LocalDate.of(2000, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
                val e = LocalDate.of(2100, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
                s to e
            }
            PeriodMode.DAY -> {
                val d = today.plusDays(offset.toLong())
                d.atStartOfDay(zone).toInstant().toEpochMilli() to d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            }
            PeriodMode.WEEK -> {
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(offset.toLong())
                monday.atStartOfDay(zone).toInstant().toEpochMilli() to monday.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli()
            }
            PeriodMode.MONTH -> {
                val first = today.withDayOfMonth(1).plusMonths(offset.toLong())
                first.atStartOfDay(zone).toInstant().toEpochMilli() to first.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()
            }
            PeriodMode.YEAR -> {
                val first = LocalDate.of(today.year + offset, 1, 1)
                first.atStartOfDay(zone).toInstant().toEpochMilli() to first.plusYears(1).atStartOfDay(zone).toInstant().toEpochMilli()
            }
        }
    }

    fun periodLabel(mode: PeriodMode, offset: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val zone = zoneId()
        val (sMillis, eMillis) = periodBoundsMillis(mode, offset, nowMillis)
        val sDate = Instant.ofEpochMilli(sMillis).atZone(zone).toLocalDate()
        val eInclusive = Instant.ofEpochMilli(eMillis - 1).atZone(zone).toLocalDate()
        return when (mode) {
            PeriodMode.ALL -> "Todos los turnos"
            PeriodMode.DAY -> if (offset == 0) "Hoy" else sDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM", crcLocale))
            PeriodMode.WEEK -> {
                val f = DateTimeFormatter.ofPattern("d MMM", crcLocale)
                "${sDate.format(f)} – ${eInclusive.format(f)}"
            }
            PeriodMode.MONTH -> sDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", crcLocale))
                .replaceFirstChar { it.titlecase(crcLocale) }
            PeriodMode.YEAR -> sDate.year.toString()
        }
    }

    fun buildChartBuckets(
        mode: PeriodMode,
        offset: Int,
        shifts: List<ShiftEntity>,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ChartBucket> {
        val zone = zoneId()
        val (sMillis, eMillis) = periodBoundsMillis(mode, offset, nowMillis)
        val sDate = Instant.ofEpochMilli(sMillis).atZone(zone).toLocalDate()
        val eDate = Instant.ofEpochMilli(eMillis).atZone(zone).toLocalDate()

        if (mode == PeriodMode.YEAR) {
            val amounts = Array(12) { BigDecimal.ZERO }
            shifts.filter { it.clockInEpochMillis in sMillis until eMillis }.forEach { s ->
                val m = Instant.ofEpochMilli(s.clockInEpochMillis).atZone(zone).monthValue - 1
                amounts[m] = amounts[m].add(calculateGrossPay(s, settings, nowMillis))
            }
            return (0 until 12).map { i ->
                val d = LocalDate.of(sDate.year, i + 1, 1)
                ChartBucket(
                    shortLabel = d.format(DateTimeFormatter.ofPattern("MMM", crcLocale)).take(3),
                    fullLabel = d.format(DateTimeFormatter.ofPattern("MMMM", crcLocale))
                        .replaceFirstChar { it.titlecase(crcLocale) },
                    amount = amounts[i].setScale(2, RoundingMode.HALF_UP)
                )
            }
        }

        val startChartDate = if (mode == PeriodMode.DAY) sDate.minusDays(6) else sDate
        val chartStartMillis = startChartDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val totalDays = java.time.temporal.ChronoUnit.DAYS.between(startChartDate, eDate).toInt().coerceAtLeast(1)
        val amounts = Array(totalDays) { BigDecimal.ZERO }

        shifts.filter { it.clockInEpochMillis in chartStartMillis until eMillis }.forEach { s ->
            val d = Instant.ofEpochMilli(s.clockInEpochMillis).atZone(zone).toLocalDate()
            val idx = java.time.temporal.ChronoUnit.DAYS.between(startChartDate, d).toInt()
            if (idx in 0 until totalDays) {
                amounts[idx] = amounts[idx].add(calculateGrossPay(s, settings, nowMillis))
            }
        }

        val wdFmt = DateTimeFormatter.ofPattern("EEE", crcLocale)
        val fullFmt = DateTimeFormatter.ofPattern("EEEE, d MMM", crcLocale)
        return (0 until totalDays).map { i ->
            val d = startChartDate.plusDays(i.toLong())
            ChartBucket(
                shortLabel = if (totalDays <= 7) d.format(wdFmt).replace(".", "") else d.dayOfMonth.toString(),
                fullLabel = d.format(fullFmt).replaceFirstChar { it.titlecase(crcLocale) },
                amount = amounts[i].setScale(2, RoundingMode.HALF_UP)
            )
        }
    }

    fun calculatePeriodSummary(
        completedShifts: List<ShiftEntity>,
        activeShift: ShiftEntity?,
        deductions: List<DeductionEntity>,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): PeriodEarningsSummary {
        val (sDay, eDay) = periodBoundsMillis(PeriodMode.DAY, 0, nowMillis)
        val (sWeek, eWeek) = periodBoundsMillis(PeriodMode.WEEK, 0, nowMillis)
        val (sMonth, eMonth) = periodBoundsMillis(PeriodMode.MONTH, 0, nowMillis)

        var todayGross = BigDecimal.ZERO
        var weekGross = BigDecimal.ZERO
        var monthGross = BigDecimal.ZERO
        var allTimeGross = BigDecimal.ZERO
        var totalPaidMinutes = 0L
        var todayPaidMins = 0L

        val allShifts = if (activeShift != null) completedShifts + activeShift else completedShifts
        for (shift in allShifts) {
            val gross = calculateGrossPay(shift, settings, nowMillis)
            val mins = paidMinutes(shift, nowMillis)
            allTimeGross = allTimeGross.add(gross)
            totalPaidMinutes += mins

            val t = shift.clockInEpochMillis
            if (t in sDay until eDay) {
                todayGross = todayGross.add(gross)
                todayPaidMins += mins
            }
            if (t in sWeek until eWeek) weekGross = weekGross.add(gross)
            if (t in sMonth until eMonth) monthGross = monthGross.add(gross)
        }

        val totalDeductions = deductions.fold(BigDecimal.ZERO) { acc, d -> acc.add(d.amountCrc) }
            .setScale(2, RoundingMode.HALF_UP)
        val netTotal = allTimeGross.subtract(totalDeductions).setScale(2, RoundingMode.HALF_UP)

        return PeriodEarningsSummary(
            todayGrossCrc = todayGross.setScale(2, RoundingMode.HALF_UP),
            weekGrossCrc = weekGross.setScale(2, RoundingMode.HALF_UP),
            monthGrossCrc = monthGross.setScale(2, RoundingMode.HALF_UP),
            allTimeGrossCrc = allTimeGross.setScale(2, RoundingMode.HALF_UP),
            totalDeductionsCrc = totalDeductions,
            netTotalCrc = netTotal,
            totalPaidHours = formatHoursDecimal(totalPaidMinutes),
            todayPaidMinutes = todayPaidMins
        )
    }

    fun aguinaldoPeriodBounds(referenceDate: LocalDate): Pair<LocalDate, LocalDate> {
        return if (referenceDate.monthValue == 12) {
            LocalDate.of(referenceDate.year, 12, 1) to LocalDate.of(referenceDate.year + 1, 11, 30)
        } else {
            LocalDate.of(referenceDate.year - 1, 12, 1) to LocalDate.of(referenceDate.year, 11, 30)
        }
    }

    fun calculateAguinaldoPeriods(
        completedShifts: List<ShiftEntity>,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AguinaldoPeriodSummary> {
        val zone = zoneId()
        val currentDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val (curStart, _) = aguinaldoPeriodBounds(currentDate)

        val periodStarts = linkedSetOf<LocalDate>()
        periodStarts.add(curStart)
        for (s in completedShifts) {
            val d = Instant.ofEpochMilli(s.clockInEpochMillis).atZone(zone).toLocalDate()
            periodStarts.add(aguinaldoPeriodBounds(d).first)
        }

        return periodStarts.sortedDescending().map { startDate ->
            val endDate = LocalDate.of(startDate.year + 1, 11, 30)
            val startMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
            val endExclusiveMillis = endDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

            val matching = completedShifts.filter {
                it.clockInEpochMillis >= startMillis && it.clockInEpochMillis < endExclusiveMillis
            }
            val wages = matching.fold(BigDecimal.ZERO) { acc, shift ->
                acc.add(calculateGrossPay(shift, settings, nowMillis))
            }.setScale(2, RoundingMode.HALF_UP)

            AguinaldoPeriodSummary(
                label = "01/12/${startDate.year} al 30/11/${endDate.year}",
                startEpochMillis = startMillis,
                endEpochMillis = endExclusiveMillis - 1,
                computableWagesCrc = wages,
                estimatedAguinaldoCrc = wages.divide(BigDecimal("12"), 2, RoundingMode.HALF_UP),
                shiftCount = matching.size
            )
        }
    }

    fun currencySymbol(currencyCode: String = "CRC"): String = if (currencyCode == "USD") "$" else "₡"

    fun formatMoney(amount: BigDecimal, currencyCode: String = "CRC"): String {
        val locale = if (currencyCode == "USD") Locale.US else crcLocale
        val formatter = NumberFormat.getCurrencyInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
        return formatter.format(amount)
    }

    fun formatCrc(amount: BigDecimal): String = formatMoney(amount, "CRC")

    fun formatDate(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId()).toLocalDate().format(dateFormatter)

    fun formatShortDate(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId()).toLocalDate().format(shortDateFormatter)

    fun formatDayHeader(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId()).toLocalDate().format(dayHeaderFormatter)

    fun formatTime(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId()).toLocalTime().format(timeFormatter)

    fun formatTime24(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId()).toLocalTime().format(time24Formatter)

    fun formatDateTime(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId()).toLocalDateTime().format(dateTimeFormatter)

    fun formatDayName(epochMillis: Long): String {
        val raw = Instant.ofEpochMilli(epochMillis).atZone(zoneId()).toLocalDate().format(dayNameFormatter)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(crcLocale) else it.toString() }
    }
}
