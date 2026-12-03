package com.netspherebd.daybreak.ui

import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.netspherebd.daybreak.DaybreakApp
import com.netspherebd.daybreak.alarm.*
import com.netspherebd.daybreak.data.Session
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
class RingActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  val bars=SystemBarStyle.dark(android.graphics.Color.TRANSPARENT);enableEdgeToEdge(bars,bars)
  setShowWhenLocked(true);setTurnScreenOn(true);window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);volumeControlStream=AudioManager.STREAM_ALARM
  val app=application as DaybreakApp
  setContent{Theme(true){
   val flow=remember{app.repo.sessions.map{list->list.filter{!it.waiting} as List<Session>?}}
   val sessions by flow.collectAsStateWithLifecycle(initialValue=null);val s=sessions?.firstOrNull()
   LaunchedEffect(sessions==null,s?.id){
    if(sessions!=null&&s==null){app.platform.notifications.cancel(Platform.ID);finishAndRemoveTask()}
    if(s!=null)runCatching{startForegroundService(Intent(this@RingActivity,RingingService::class.java))}
   }
   Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){Box(Modifier.safeDrawingPadding()){
    if(s!=null)key(s.id){Challenge(s.mission,s.level,s.name,false,s.limit-s.used,
     done={m->app.scope.launch{app.repo.finish(s.id,"Completed",m)}},exit={app.scope.launch{app.repo.finish(s.id,"Skipped")}},
     snooze={app.scope.launch{runCatching{app.repo.snooze(s.id)}.onFailure{runOnUiThread{Toast.makeText(this@RingActivity,"Snooze unavailable. Complete the mission or use emergency stop.",Toast.LENGTH_LONG).show()}}}})}
   }}
  }}
 }
}
