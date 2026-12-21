package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [ActivityEntity::class, ActivityLogEntity::class, DailyNoteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MyDayDatabase : RoomDatabase() {
    abstract fun dao(): MyDayDao

    companion object {
        @Volatile
        private var INSTANCE: MyDayDatabase? = null

        private val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun getInstance(context: Context): MyDayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): MyDayDatabase {
            lateinit var db: MyDayDatabase
            db = Room.databaseBuilder(context, MyDayDatabase::class.java, "myday_timetable.db")
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        seedScope.launch {
                            if (db.dao().getActivityCount() == 0) {
                                db.dao().insertActivities(SeedData.defaultActivities())
                            }
                        }
                    }
                })
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
            return db
        }
    }
}
