package com.app.compras.data.local

import androidx.room.Database
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "",
)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profiles WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Upsert
    suspend fun upsert(profile: UserProfileEntity)
}

@Database(entities = [UserProfileEntity::class], version = 1, exportSchema = true)
abstract class ComprasDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
}
