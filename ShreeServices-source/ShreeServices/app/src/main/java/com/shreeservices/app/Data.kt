package com.shreeservices.app

import android.content.Context
import androidx.room.*
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.*
import javax.inject.Singleton

@Entity(tableName = "replies", indices = [Index(value = ["channel", "number", "sentAt"])])
data class ReplyRecord(@PrimaryKey(autoGenerate = true) val id: Long = 0, val channel: String, val number: String, val sentAt: Long)
@Entity(tableName = "numbers", primaryKeys = ["kind", "number"])
data class NumberRecord(val kind: String, val number: String)
@Dao interface ShreeDao {
    @Insert suspend fun record(reply: ReplyRecord)
    @Query("SELECT sentAt FROM replies WHERE channel=:channel AND number=:number ORDER BY sentAt DESC") suspend fun sentTimes(channel: String, number: String): List<Long>
    @Query("SELECT COUNT(*) FROM replies WHERE channel=:channel AND sentAt>=:start") suspend fun countSince(channel: String, start: Long): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun add(number: NumberRecord)
    @Query("DELETE FROM numbers WHERE kind=:kind AND number=:number") suspend fun remove(kind: String, number: String)
    @Query("SELECT * FROM numbers WHERE kind=:kind ORDER BY number") fun numbers(kind: String): Flow<List<NumberRecord>>
    @Query("SELECT COUNT(*) FROM numbers WHERE kind=:kind AND number=:number") suspend fun contains(kind: String, number: String): Int
}
@Database(entities = [ReplyRecord::class, NumberRecord::class], version = 1, exportSchema = false)
abstract class ShreeDatabase: RoomDatabase() { abstract fun dao(): ShreeDao }
val Context.store by preferencesDataStore("shree_settings")
object Keys {
    val accepted = booleanPreferencesKey("accepted")
    val name = stringPreferencesKey("name")
    val mobile = stringPreferencesKey("mobile")
    val city = stringPreferencesKey("city")
    val state = stringPreferencesKey("state")
    val dob = stringPreferencesKey("dob")
    val smsOn = booleanPreferencesKey("sms_on")
    val waOn = booleanPreferencesKey("wa_on")
    val dndOn = booleanPreferencesKey("dnd_on")
    val smsText = stringPreferencesKey("sms_text")
    val waText = stringPreferencesKey("wa_text")
    val sosText = stringPreferencesKey("sos_text")
    val waBusiness = booleanPreferencesKey("wa_business")
    val premium = booleanPreferencesKey("premium")
    val smsFrequency = stringPreferencesKey("sms_frequency")
    val waFrequency = stringPreferencesKey("wa_frequency")
    val smsUnknown = booleanPreferencesKey("sms_unknown")
    val waUnknown = booleanPreferencesKey("wa_unknown")
    val smsAsk = booleanPreferencesKey("sms_ask")
    val waAsk = booleanPreferencesKey("wa_ask")
    val smsIncoming = booleanPreferencesKey("sms_incoming")
    val smsOutgoing = booleanPreferencesKey("sms_outgoing")
    val smsMissed = booleanPreferencesKey("sms_missed")
    val waIncoming = booleanPreferencesKey("wa_incoming")
    val waOutgoing = booleanPreferencesKey("wa_outgoing")
    val waMissed = booleanPreferencesKey("wa_missed")
}
@Module @InstallIn(SingletonComponent::class) object DatabaseModule {
    @Provides @Singleton fun db(@ApplicationContext context: Context): ShreeDatabase = Room.databaseBuilder(context, ShreeDatabase::class.java, "shree.db").build()
    @Provides fun dao(db: ShreeDatabase): ShreeDao = db.dao()
}
