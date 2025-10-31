package us.jojonosaur.cctracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room database for storing transaction data.
 * Singleton pattern ensures only one instance exists.
 */
@Database(
    entities = [
        Transaction::class,
        AppRegexPattern::class,
        Card::class
    ],
    version = 4,
    exportSchema = false
)
abstract class TransactionDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun appRegexPatternDao(): AppRegexPatternDao
    abstract fun cardDao(): CardDao

    companion object {
        @Volatile
        private var INSTANCE: TransactionDatabase? = null

        /**
         * Get the database instance. Creates it if it doesn't exist.
         */
        fun getDatabase(context: Context): TransactionDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TransactionDatabase::class.java,
                    "transaction_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

