package us.jojonosaur.cctracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * DAO for custom regex patterns per app.
 */
@Dao
interface AppRegexPatternDao {

    @Query("SELECT * FROM app_regex_patterns")
    fun getAllPatterns(): Flow<List<AppRegexPattern>>

    @Query("SELECT * FROM app_regex_patterns WHERE packageName = :packageName")
    suspend fun getPatternByPackage(packageName: String): AppRegexPattern?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPattern(pattern: AppRegexPattern)

    @Update
    suspend fun updatePattern(pattern: AppRegexPattern)

    @Delete
    suspend fun deletePattern(pattern: AppRegexPattern)

    @Query("DELETE FROM app_regex_patterns WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

