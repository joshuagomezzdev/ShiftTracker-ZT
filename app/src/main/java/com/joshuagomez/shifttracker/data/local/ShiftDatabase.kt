package com.joshuagomez.shifttracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.joshuagomez.shifttracker.data.model.DeductionEntity
import com.joshuagomez.shifttracker.data.model.JobEntity
import com.joshuagomez.shifttracker.data.model.PaymentAllocationEntity
import com.joshuagomez.shifttracker.data.model.PaymentEntity
import com.joshuagomez.shifttracker.data.model.ShiftEntity

@Database(
    entities = [
        ShiftEntity::class,
        DeductionEntity::class,
        JobEntity::class,
        PaymentEntity::class,
        PaymentAllocationEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ShiftDatabase : RoomDatabase() {

    abstract fun shiftDao(): ShiftDao

    companion object {
        @Volatile
        private var INSTANCE: ShiftDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE shifts ADD COLUMN jobId TEXT NOT NULL DEFAULT 'j0'"
                )
                db.execSQL(
                    "ALTER TABLE shifts ADD COLUMN tags TEXT NOT NULL DEFAULT '[]'"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS jobs (
                        id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        hourlyRate TEXT NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS payments (
                        id TEXT NOT NULL,
                        dateIso TEXT NOT NULL,
                        jobId TEXT,
                        amount TEXT NOT NULL,
                        note TEXT NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS payment_allocations (
                        paymentId TEXT NOT NULL,
                        shiftId INTEGER NOT NULL,
                        amount TEXT NOT NULL,
                        PRIMARY KEY(paymentId, shiftId)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_shifts_jobId ON shifts(jobId)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_payments_dateIso ON payments(dateIso)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_payments_jobId ON payments(jobId)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_payment_allocations_paymentId ON payment_allocations(paymentId)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_payment_allocations_shiftId ON payment_allocations(shiftId)"
                )

                db.execSQL(
                    "INSERT OR IGNORE INTO jobs (id, name, hourlyRate) VALUES ('j0', 'General', '0')"
                )
            }
        }

        fun getInstance(context: Context): ShiftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShiftDatabase::class.java,
                    "shift_tracker.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
