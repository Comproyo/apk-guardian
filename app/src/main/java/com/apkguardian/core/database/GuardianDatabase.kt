package com.apkguardian.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import kotlinx.coroutines.flow.Flow

/** Un evento del historial de seguridad. */
@Entity(tableName = "security_events", indices = [Index("timeMillis")])
data class SecurityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timeMillis: Long,
    val type: String,
    val packageName: String,
    val appLabel: String,
    val detail: String,
    val importance: String,
    val realtime: Boolean,
)

@Dao
interface SecurityEventDao {
    @Query("SELECT * FROM security_events ORDER BY timeMillis DESC, id DESC LIMIT :limit")
    fun observe(limit: Int): Flow<List<SecurityEventEntity>>

    @Insert
    suspend fun insertAll(items: List<SecurityEventEntity>)

    @Query("DELETE FROM security_events")
    suspend fun clear()

    /** Conserva solo los [keep] eventos más recientes. */
    @Query(
        "DELETE FROM security_events WHERE id NOT IN " +
            "(SELECT id FROM security_events ORDER BY timeMillis DESC, id DESC LIMIT :keep)"
    )
    suspend fun trim(keep: Int)
}

/**
 * Base de datos local. Regla del proyecto: cada cambio de esquema sube [version] y añade una
 * migración a [GuardianMigrations.ALL]. No se usa borrado destructivo: el historial no se pierde al actualizar.
 */
@Database(entities = [SecurityEventEntity::class], version = 1, exportSchema = false)
abstract class GuardianDatabase : RoomDatabase() {
    abstract fun events(): SecurityEventDao

    companion object {
        @Volatile private var instance: GuardianDatabase? = null

        fun get(context: Context): GuardianDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, GuardianDatabase::class.java, "guardian.db",
                )
                    .addMigrations(*GuardianMigrations.ALL)
                    .build()
                    .also { instance = it }
            }
    }
}

object GuardianMigrations {
    /** Aún no hay migraciones: la versión 1 es la primera. Ejemplo para el futuro: MIGRATION_1_2. */
    val ALL: Array<Migration> = emptyArray()
}
