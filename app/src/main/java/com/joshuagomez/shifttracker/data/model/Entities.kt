package com.joshuagomez.shifttracker.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(
    tableName = "shifts",
    indices = [
        Index(value = ["clockInEpochMillis"]),
        Index(value = ["isActive"]),
        Index(value = ["jobId"])
    ]
)
data class ShiftEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val clockInEpochMillis: Long,
    val clockOutEpochMillis: Long? = null,
    val unpaidBreakMinutes: Int = 0,
    val hourlyRateCrc: BigDecimal,
    val isManual: Boolean = false,
    val isActive: Boolean = false,
    val notes: String = "",
    val createdAtEpochMillis: Long,
    @ColumnInfo(defaultValue = "'j0'")
    val jobId: String = "j0",
    @ColumnInfo(defaultValue = "'[]'")
    val tags: List<String> = emptyList()
)

@Entity(
    tableName = "deductions",
    indices = [
        Index(value = ["dateEpochMillis"]),
        Index(value = ["shiftId"])
    ]
)
data class DeductionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val shiftId: Long? = null,
    val category: DeductionCategory,
    val description: String,
    val amountCrc: BigDecimal,
    val dateEpochMillis: Long
)

enum class DeductionCategory(val labelEs: String) {
    ADELANTO("Adelanto"),
    REBAJA("Rebaja"),
    OTRO("Otro descuento")
}

@Entity(tableName = "jobs")
data class JobEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val hourlyRate: BigDecimal
)

@Entity(
    tableName = "payments",
    indices = [
        Index(value = ["dateIso"]),
        Index(value = ["jobId"])
    ]
)
data class PaymentEntity(
    @PrimaryKey
    val id: String,
    val dateIso: String,
    val jobId: String?,
    val amount: BigDecimal,
    val note: String,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "payment_allocations",
    primaryKeys = ["paymentId", "shiftId"],
    indices = [
        Index(value = ["paymentId"]),
        Index(value = ["shiftId"])
    ]
)
data class PaymentAllocationEntity(
    val paymentId: String,
    val shiftId: Long,
    val amount: BigDecimal
)

data class PaymentWithAllocations(
    val payment: PaymentEntity,
    val allocations: List<PaymentAllocationEntity>
)

enum class ShiftPaymentStatus(val labelEs: String) {
    PAID("Pagado"),
    PARTIAL("Parcial"),
    PENDING("Pendiente")
}

data class AppSettings(
    val hourlyRateCrc: BigDecimal = BigDecimal("1300"),
    val bakeryName: String = "Panadería",
    val employeeName: String = "Joshua Gómez",
    val logoUriString: String? = null,
    val darkThemeEnabled: Boolean = true,
    val overtimeEnabled: Boolean = false,
    val overtimeMultiplier: BigDecimal = BigDecimal("1.5"),
    val regularDailyHours: BigDecimal = BigDecimal("8"),
    val currencyCode: String = "CRC",
    val selectedJobId: String = "j0"
)

data class ShiftSummaryRow(
    val shift: ShiftEntity,
    val grossPayCrc: BigDecimal,
    val deductionsCrc: BigDecimal,
    val netPayCrc: BigDecimal,
    val paidMinutes: Long,
    val jobName: String = "General",
    val paidAmount: BigDecimal = BigDecimal.ZERO,
    val balanceDue: BigDecimal = BigDecimal.ZERO,
    val paymentStatus: ShiftPaymentStatus = ShiftPaymentStatus.PENDING
)

data class PeriodEarningsSummary(
    val todayGrossCrc: BigDecimal,
    val weekGrossCrc: BigDecimal,
    val monthGrossCrc: BigDecimal,
    val allTimeGrossCrc: BigDecimal,
    val totalDeductionsCrc: BigDecimal,
    val netTotalCrc: BigDecimal,
    val totalPaidHours: BigDecimal,
    val todayPaidMinutes: Long
)

data class AguinaldoPeriodSummary(
    val label: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val computableWagesCrc: BigDecimal,
    val estimatedAguinaldoCrc: BigDecimal,
    val shiftCount: Int
)
