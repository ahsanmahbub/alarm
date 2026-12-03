package com.netspherebd.daybreak.data

import androidx.room.*
import com.netspherebd.daybreak.domain.*
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Entity(tableName="alarms")
data class Alarm(@PrimaryKey val id:String=UUID.randomUUID().toString(),val hour:Int=7,val minute:Int=0,
 val name:String="Morning alarm",val days:Int=0,val mission:Mission=Mission.MATH,val level:Int=0,
 val tone:Tone=Tone.DAWN,val snoozes:Int=1,val vibrate:Boolean=true,val enabled:Boolean=true,val at:Long=0)

@Entity(tableName="sessions",indices=[Index("alarmId")])
data class Session(@PrimaryKey val id:String,val alarmId:String,val name:String,val mission:Mission,
 val level:Int,val tone:Tone,val vibrate:Boolean,val limit:Int,val used:Int=0,val at:Long,val waiting:Boolean=false)

@Entity(tableName="history")
data class Event(@PrimaryKey(autoGenerate=true) val id:Long=0,val name:String,val mission:Mission,val result:String,val at:Long)

@Dao interface AlarmDao {
 @Query("SELECT * FROM alarms ORDER BY hour,minute,name") fun alarms():Flow<List<Alarm>>
 @Query("SELECT * FROM alarms") suspend fun all():List<Alarm>
 @Query("SELECT * FROM alarms WHERE id=:id") suspend fun alarm(id:String):Alarm?
 @Upsert suspend fun put(a:Alarm)
 @Query("DELETE FROM alarms WHERE id=:id") suspend fun remove(id:String)
 @Query("SELECT * FROM sessions ORDER BY at,id") fun sessions():Flow<List<Session>>
 @Query("SELECT * FROM sessions") suspend fun allSessions():List<Session>
 @Query("SELECT * FROM sessions WHERE id=:id") suspend fun session(id:String):Session?
 @Upsert suspend fun put(s:Session)
 @Query("DELETE FROM sessions WHERE id=:id") suspend fun drop(id:String)
 @Query("SELECT * FROM history ORDER BY id DESC") fun history():Flow<List<Event>>
 @Insert suspend fun add(e:Event)
 @Query("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY id DESC LIMIT 30)") suspend fun trim()
 @Query("DELETE FROM history") suspend fun clear()
}
@Database(entities=[Alarm::class, Session::class, Event::class],version=1,exportSchema=true)
abstract class AlarmDb:RoomDatabase(){abstract fun dao():AlarmDao}
