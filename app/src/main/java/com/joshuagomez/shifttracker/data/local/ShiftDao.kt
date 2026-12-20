package com.joshuagomez.shifttracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.joshuagomez.shifttracker.data.model.DeductionEntity
import com.joshuagomez.shifttracker.data.model.JobEntity
import com.joshuagomez.shifttracker.data.model.PaymentAllocationEntity
import com.joshuagomez.shifttracker.data.model.PaymentEntity
import com.joshuagomez.shifttracker.data.model.ShiftEntity
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

@Dao
abstract class ShiftDao {

    // TURNOS

    @Query("SELECT * FROM shifts WHERE isActive = 1 LIMIT 1")
    abstract fun observeActiveShift(): Flow<ShiftEntity?>

    @Query("SELECT * FROM shifts WHERE isActive = 1 LIMIT 1")
    abstract suspend fun getActiveShiftOnce(): ShiftEntity?

    @Query("SELECT * FROM shifts WHERE id = :id LIMIT 1")
    abstract suspend fun getShiftById(id: Long): ShiftEntity?

    @Query("SELECT * FROM shifts WHERE isActive = 0 ORDER BY clockInEpochMillis DESC")
    abstract fun observeCompletedShifts(): Flow<List<ShiftEntity>>

    @Query("SELECT * FROM shifts WHERE isActive = 0 ORDER BY clockInEpochMillis DESC")
    abstract suspend fun getCompletedShiftsOnce(): List<ShiftEntity>

    @Query("""
        SELECT * FROM shifts
        WHERE isActive = 0
        AND clockInEpochMillis >= :startMillis
        AND clockInEpochMillis < :endMillis
        ORDER BY clockInEpochMillis DESC
    """)
    abstract suspend fun getCompletedShiftsInRange(
        startMillis: Long,
        endMillis: Long
    ): List<ShiftEntity>

    @Query("SELECT COUNT(*) FROM shifts WHERE isActive = 1")
    abstract suspend fun countActiveShifts(): Int

    @Query("""
        SELECT COUNT(*) FROM shifts
        WHERE clockInEpochMillis = :clockInMillis
        AND isManual = :isManual
    """)
    abstract suspend fun countDuplicateShift(
        clockInMillis: Long,
        isManual: Boolean
    ): Int

    @Query("""
        SELECT COUNT(*) FROM shifts
        WHERE clockInEpochMillis = :clockInMillis
        AND clockOutEpochMillis = :clockOutMillis
        AND jobId = :jobId
    """)
    abstract suspend fun countExactDuplicateShift(
        clockInMillis: Long,
        clockOutMillis: Long,
        jobId: String
    ): Int

    @Query("SELECT COUNT(*) FROM shifts WHERE jobId = :jobId")
    abstract suspend fun countShiftsForJob(jobId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertShift(shift: ShiftEntity): Long

    @Update
    abstract suspend fun updateShift(shift: ShiftEntity)

    @Delete
    abstract suspend fun deleteShift(shift: ShiftEntity)

    @Query("DELETE FROM shifts WHERE id = :shiftId")
    abstract suspend fun deleteShiftById(shiftId: Long)

    @Transaction
    open suspend fun deleteShiftAndDeductions(shift: ShiftEntity) {
        deleteDeductionsByShiftId(shift.id)
        deleteShift(shift)
    }

    // DESCUENTOS

    @Query("SELECT * FROM deductions ORDER BY dateEpochMillis DESC")
    abstract fun observeAllDeductions(): Flow<List<DeductionEntity>>

    @Query("SELECT * FROM deductions ORDER BY dateEpochMillis DESC")
    abstract suspend fun getAllDeductionsOnce(): List<DeductionEntity>

    @Query("""
        SELECT * FROM deductions
        WHERE dateEpochMillis >= :startMillis
        AND dateEpochMillis < :endMillis
        ORDER BY dateEpochMillis DESC
    """)
    abstract suspend fun getDeductionsInRange(
        startMillis: Long,
        endMillis: Long
    ): List<DeductionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertDeduction(deduction: DeductionEntity): Long

    @Update
    abstract suspend fun updateDeduction(deduction: DeductionEntity)

    @Delete
    abstract suspend fun deleteDeduction(deduction: DeductionEntity)

    @Query("DELETE FROM deductions WHERE shiftId = :shiftId")
    abstract suspend fun deleteDeductionsByShiftId(shiftId: Long)

    // TRABAJOS

    @Query("SELECT * FROM jobs ORDER BY name COLLATE NOCASE ASC")
    abstract fun observeAllJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs ORDER BY name COLLATE NOCASE ASC")
    abstract suspend fun getAllJobsOnce(): List<JobEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertJob(job: JobEntity)

    @Delete
    abstract suspend fun deleteJob(job: JobEntity)

    // PAGOS

    @Query("""
        SELECT * FROM payments
        ORDER BY dateIso DESC, createdAtEpochMillis DESC
    """)
    abstract fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("""
        SELECT * FROM payments
        ORDER BY dateIso DESC, createdAtEpochMillis DESC
    """)
    abstract suspend fun getAllPaymentsOnce(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPayment(payment: PaymentEntity)

    @Update
    abstract suspend fun updatePayment(payment: PaymentEntity)

    @Delete
    abstract suspend fun deletePayment(payment: PaymentEntity)

    @Query("""
        SELECT * FROM payment_allocations
        ORDER BY paymentId ASC
    """)
    abstract fun observeAllAllocations(): Flow<List<PaymentAllocationEntity>>

    @Query("SELECT * FROM payment_allocations")
    abstract suspend fun getAllAllocationsOnce(): List<PaymentAllocationEntity>

    @Query("""
        SELECT * FROM payment_allocations
        WHERE shiftId = :shiftId
    """)
    abstract suspend fun getAllocationsForShift(
        shiftId: Long
    ): List<PaymentAllocationEntity>

    @Query("""
        SELECT * FROM payment_allocations
        WHERE paymentId = :paymentId
    """)
    abstract suspend fun getAllocationsForPayment(
        paymentId: String
    ): List<PaymentAllocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAllocations(
        allocations: List<PaymentAllocationEntity>
    )

    @Delete
    abstract suspend fun deleteAllocation(
        allocation: PaymentAllocationEntity
    )

    @Query("DELETE FROM payment_allocations WHERE paymentId = :paymentId")
    abstract suspend fun deleteAllocationsForPayment(paymentId: String)

    @Transaction
    open suspend fun recordPaymentWithAllocations(
        payment: PaymentEntity,
        allocations: List<PaymentAllocationEntity>
    ) {
        insertPayment(payment)
        if (allocations.isNotEmpty()) {
            insertAllocations(allocations)
        }
    }

    @Transaction
    open suspend fun deletePaymentAndAllocations(payment: PaymentEntity) {
        deleteAllocationsForPayment(payment.id)
        deletePayment(payment)
    }

    @Transaction
    open suspend fun deleteShiftsAndReconcile(shifts: List<ShiftEntity>) {
        for (shift in shifts) {
            val allocations = getAllocationsForShift(shift.id)

            for (allocation in allocations) {
                deleteAllocation(allocation)
            }

            deleteDeductionsByShiftId(shift.id)
            deleteShift(shift)
        }

        val payments = getAllPaymentsOnce()

        for (payment in payments) {
            val remaining = getAllocationsForPayment(payment.id)

            if (remaining.isEmpty()) {
                deletePaymentAndAllocations(payment)
            } else {
                val newAmount = remaining.fold(BigDecimal.ZERO) { total, allocation ->
                    total.add(allocation.amount)
                }
                updatePayment(payment.copy(amount = newAmount))
            }
        }
    }

    // COPIAS DE SEGURIDAD

    @Transaction
    open suspend fun restoreAllData(
        jobs: List<JobEntity>,
        shifts: List<ShiftEntity>,
        deductions: List<DeductionEntity>,
        payments: List<PaymentEntity>,
        allocations: List<PaymentAllocationEntity>
    ) {
        clearAllTables()

        if (jobs.isNotEmpty()) insertJobs(jobs)
        if (shifts.isNotEmpty()) insertShifts(shifts)
        if (deductions.isNotEmpty()) insertDeductions(deductions)
        if (payments.isNotEmpty()) insertPayments(payments)
        if (allocations.isNotEmpty()) insertAllocations(allocations)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertJobs(jobs: List<JobEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertShifts(shifts: List<ShiftEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertDeductions(deductions: List<DeductionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPayments(payments: List<PaymentEntity>)

    @Transaction
    open suspend fun clearAllUserData(defaultJob: JobEntity) {
        clearAllTables()
        insertJob(defaultJob)
    }

    @Query("DELETE FROM shifts")
    abstract suspend fun clearAllShifts()

    @Query("DELETE FROM deductions")
    abstract suspend fun clearAllDeductions()

    @Query("DELETE FROM payment_allocations")
    abstract suspend fun clearAllAllocations()

    @Query("DELETE FROM payments")
    abstract suspend fun clearAllPayments()

    @Query("DELETE FROM jobs")
    abstract suspend fun clearAllJobs()

    @Transaction
    open suspend fun clearAllTables() {
        clearAllAllocations()
        clearAllPayments()
        clearAllDeductions()
        clearAllShifts()
        clearAllJobs()
    }
}
