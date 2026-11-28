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

@Database(entities = [UserProfileEntity::class, Purchase::class, PurchaseLine::class, Budget::class, Movement::class], autoMigrations = [androidx.room.AutoMigration(from = 1, to = 2), androidx.room.AutoMigration(from = 2, to = 3), androidx.room.AutoMigration(from = 3, to = 4)], version = 4, exportSchema = true)
abstract class ComprasDatabase : RoomDatabase() {
    abstract fun shoppingDao(): ShoppingDao
    abstract fun profileDao(): ProfileDao
}



