package com.rakshak.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RakshakDao {
    @Query("SELECT * FROM emergency_contacts ORDER BY priority ASC") fun contacts(): Flow<List<EmergencyContact>>
    @Insert suspend fun addContact(contact: EmergencyContact): Long
    @Update suspend fun updateContact(contact: EmergencyContact)
    @Delete suspend fun deleteContact(contact: EmergencyContact)
    @Query("SELECT COUNT(*) FROM emergency_contacts") suspend fun contactCount(): Int
    @Query("SELECT * FROM emergency_contacts ORDER BY priority ASC") suspend fun getContacts(): List<EmergencyContact>

    @Query("SELECT * FROM medical_profile WHERE id = 1") fun medicalProfile(): Flow<MedicalProfile?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveMedicalProfile(profile: MedicalProfile)

    @Insert suspend fun log(event: AlertEvent)
    @Query("SELECT * FROM alert_events ORDER BY createdAt DESC LIMIT 50") fun events(): Flow<List<AlertEvent>>
    @Insert suspend fun addDelivery(record: DeliveryRecord): Long
    @Query("SELECT * FROM delivery_records ORDER BY sentAt DESC") fun deliveries(): Flow<List<DeliveryRecord>>
    @Query("UPDATE delivery_records SET status = :status WHERE id = :id") suspend fun updateDelivery(id: Long, status: String)
}

@Database(entities = [EmergencyContact::class, MedicalProfile::class, AlertEvent::class, DeliveryRecord::class], version = 2, exportSchema = false)
abstract class RakshakDatabase : RoomDatabase() {
    abstract fun dao(): RakshakDao

    companion object {
        @Volatile private var instance: RakshakDatabase? = null
        fun get(context: Context): RakshakDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, RakshakDatabase::class.java, "rakshak.db")
                .addMigrations(MIGRATION_1_2).build().also { instance = it }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS delivery_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, recipientName TEXT NOT NULL, recipientNumber TEXT NOT NULL, status TEXT NOT NULL, sentAt INTEGER NOT NULL, latitude REAL, longitude REAL, accuracyMeters REAL)")
            }
        }
    }
}
