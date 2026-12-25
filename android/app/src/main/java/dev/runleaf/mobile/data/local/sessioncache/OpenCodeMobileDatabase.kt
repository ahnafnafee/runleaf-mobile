package dev.runleaf.mobile.data.local.sessioncache

import androidx.room.Database
import androidx.room.RoomDatabase
import dev.runleaf.mobile.data.local.serverhealth.ServerHealthDao
import dev.runleaf.mobile.data.local.serverhealth.ServerHealthEventEntity
import dev.runleaf.mobile.data.local.serverhealth.ServerHealthPingEntity

@Database(
    entities = [
        SessionCacheSnapshotEntity::class,
        ServerHealthPingEntity::class,
        ServerHealthEventEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class RunleafMobileDatabase : RoomDatabase() {
    abstract fun sessionCacheDao(): SessionCacheDao

    abstract fun serverHealthDao(): ServerHealthDao
}
