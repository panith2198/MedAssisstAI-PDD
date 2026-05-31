package com.medassist.ai.di

import android.content.Context
import androidx.room.Room
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.medassist.ai.BuildConfig
import com.medassist.ai.data.local.db.MedAssistDatabase
import com.medassist.ai.data.local.db.dao.ConversationDao
import com.medassist.ai.data.local.db.dao.LabReportDao
import com.medassist.ai.data.local.db.dao.SymptomCheckDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.security.SecureRandom
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private fun getOrCreatePassphrase(context: Context): ByteArray {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        val prefs = EncryptedSharedPreferences.create(
            "medassist_secure_prefs",
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        val key = "db_passphrase"
        val savedPassphraseHex = prefs.getString(key, null)
        return if (savedPassphraseHex != null) {
            savedPassphraseHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        } else {
            val randomBytes = ByteArray(32)
            SecureRandom().nextBytes(randomBytes)
            val hexString = randomBytes.joinToString("") { "%02x".format(it) }
            prefs.edit().putString(key, hexString).apply()
            randomBytes
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): MedAssistDatabase {
        val dbBuilder = Room.databaseBuilder(
            context,
            MedAssistDatabase::class.java,
            "medassist.db"
        )

        if (BuildConfig.DEBUG) {
            dbBuilder.fallbackToDestructiveMigration()
        } else {
            System.loadLibrary("sqlcipher")
            val passphrase = getOrCreatePassphrase(context)
            val factory = SupportOpenHelperFactory(passphrase)
            dbBuilder.openHelperFactory(factory)
        }

        return dbBuilder.build()
    }

    @Provides
    @Singleton
    fun provideSymptomCheckDao(db: MedAssistDatabase): SymptomCheckDao {
        return db.symptomCheckDao()
    }

    @Provides
    @Singleton
    fun provideLabReportDao(db: MedAssistDatabase): LabReportDao {
        return db.labReportDao()
    }

    @Provides
    @Singleton
    fun provideConversationDao(db: MedAssistDatabase): ConversationDao {
        return db.conversationDao()
    }
}
