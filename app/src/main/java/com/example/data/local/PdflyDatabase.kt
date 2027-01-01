package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DocumentEntity::class,
        AnnotationEntity::class,
        SignatureEntity::class,
        BookmarkEntity::class,
        FormValueEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class PdflyDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun annotationDao(): AnnotationDao
    abstract fun signatureDao(): SignatureDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun formValueDao(): FormValueDao

    companion object {
        @Volatile
        private var INSTANCE: PdflyDatabase? = null

        fun getInstance(context: Context): PdflyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PdflyDatabase::class.java,
                    "pdfly_database.db",
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
