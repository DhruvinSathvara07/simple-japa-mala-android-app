package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [MantraEntity::class, ChantSessionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JapmalaDatabase : RoomDatabase() {
    abstract fun mantraDao(): MantraDao
    abstract fun chantSessionDao(): ChantSessionDao

    companion object {
        @Volatile
        private var INSTANCE: JapmalaDatabase? = null

        fun getInstance(context: Context): JapmalaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): JapmalaDatabase {
            lateinit var db: JapmalaDatabase
            db = Room.databaseBuilder(
                appContext,
                JapmalaDatabase::class.java,
                "japmala_local.db",
            )
                .addCallback(object : Callback() {
                    override fun onCreate(sqlDb: SupportSQLiteDatabase) {
                        super.onCreate(sqlDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            db.mantraDao().insertAll(SeedMantras.defaults())
                        }
                    }
                })
                .build()
            return db
        }
    }
}
