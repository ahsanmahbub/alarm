package com.netspherebd.daybreak.alarm

import android.content.*
import android.util.Log
import com.netspherebd.daybreak.DaybreakApp
import kotlinx.coroutines.launch

class AlarmReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
    val uri=intent.data?:return
    val id=uri.lastPathSegment?:return
    val app=context.applicationContext as DaybreakApp
    val result=goAsync()
    app.scope.launch{
        try{
            if(app.repo.deliver(id,uri.authority=="snooze",intent.getLongExtra("at",0))){
                try{app.startForegroundService(Intent(app,RingingService::class.java))}
                catch(e:IllegalStateException){app.platform.notifications.notify(Platform.ID,app.platform.notice())}
            }
        }catch(e:Exception){Log.e("Daybreak","Alarm delivery failed",e)}
        finally{result.finish()}
    }
 }
}
class RestoreReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
    val app=context.applicationContext as DaybreakApp
    val result=goAsync()
    app.scope.launch{
        try{app.repo.restore(intent.action in setOf(Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED),intent.action==Intent.ACTION_LOCKED_BOOT_COMPLETED)}
        catch(e:Exception){Log.e("Daybreak","Restoring alarm times failed",e)}
        finally{result.finish()}
    }
 }
}
