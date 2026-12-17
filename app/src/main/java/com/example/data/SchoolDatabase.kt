package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities =
    [
      StudentEntity::class,
      MarkEntity::class,
      MarkHistoryEntity::class,
      NoticeEntity::class,
      SharedPhotoEntity::class,
      TeacherEntity::class,
      ParentAccountEntity::class,
    ],
  version = 5,
  exportSchema = false,
)
abstract class SchoolDatabase : RoomDatabase() {
  abstract fun schoolDao(): SchoolDao

  companion object {
    @Volatile private var INSTANCE: SchoolDatabase? = null

    fun getDatabase(context: Context): SchoolDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                SchoolDatabase::class.java,
                "baravala_school_db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
