package com.aikeychat.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.aikeychat.app.data.local.dao.ChatSessionDao
import com.aikeychat.app.data.local.dao.MessageDao
import com.aikeychat.app.data.local.dao.ModelDao
import com.aikeychat.app.data.local.dao.ProviderDao
import com.aikeychat.app.data.local.entity.ChatSessionEntity
import com.aikeychat.app.data.local.entity.MessageEntity
import com.aikeychat.app.data.local.entity.ModelEntity
import com.aikeychat.app.data.local.entity.ProviderEntity
import com.aikeychat.app.data.local.typeconverters.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ProviderEntity::class, ModelEntity::class, ChatSessionEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(TypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun providerDao(): ProviderDao
    abstract fun modelDao(): ModelDao
    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun messageDao(): MessageDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aikeychat_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
