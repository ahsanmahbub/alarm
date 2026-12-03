package com.netspherebd.daybreak
import android.app.Application
import androidx.room.Room
import com.netspherebd.daybreak.alarm.Platform
import com.netspherebd.daybreak.data.*
import kotlinx.coroutines.*
class DaybreakApp:Application(){
 val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
 val platform by lazy {Platform(this)}
 val repo by lazy {
     val protected=createDeviceProtectedStorageContext()
     val db=Room.databaseBuilder(protected,AlarmDb::class.java,protected.getDatabasePath("daybreak.db").absolutePath).build()
     Repository(db,platform)
 }
}
