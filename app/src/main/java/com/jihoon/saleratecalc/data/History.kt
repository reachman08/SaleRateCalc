package com.jihoon.saleratecalc.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.jihoon.saleratecalc.core.CalcResult
import com.jihoon.saleratecalc.core.ConversionCodec
import kotlinx.coroutines.flow.Flow

/** 저장한 계산 한 건 (Room 테이블) */
@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val createdAt: Long,
    val currencyCode: String,
    val originalPrice: Double,
    val discountPercent: Double,
    val extraDiscountPercent: Double,
    val effectiveDiscountPercent: Double,
    val taxPercent: Double,
    val discountedAmount: Double,
    val savedAmount: Double,
    val taxAmount: Double,
    val finalAmount: Double,
    val conversionsJson: String
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Insert
    suspend fun insert(item: HistoryEntity): Long

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Database(entities = [HistoryEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "salerate_history.db"
                ).build().also { instance = it }
            }
    }
}

/** MVVM 의 Repository 계층: ViewModel 은 DAO 대신 이 클래스를 통한다. */
class HistoryRepository(private val dao: HistoryDao) {

    fun observeAll(): Flow<List<HistoryEntity>> = dao.observeAll()

    suspend fun save(
        label: String,
        createdAt: Long,
        currencyCode: String,
        result: CalcResult,
        conversions: Map<String, Double>
    ): Long = dao.insert(
        HistoryEntity(
            label = label,
            createdAt = createdAt,
            currencyCode = currencyCode,
            originalPrice = result.original,
            discountPercent = result.discountPercent,
            extraDiscountPercent = result.extraDiscountPercent,
            effectiveDiscountPercent = result.effectiveDiscountPercent,
            taxPercent = result.taxPercent,
            discountedAmount = result.discountedAmount,
            savedAmount = result.savedAmount,
            taxAmount = result.taxAmount,
            finalAmount = result.finalAmount,
            conversionsJson = ConversionCodec.encode(conversions)
        )
    )

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}
