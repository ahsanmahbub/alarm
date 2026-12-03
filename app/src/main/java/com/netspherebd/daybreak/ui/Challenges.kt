package com.netspherebd.daybreak.ui

import android.hardware.*
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.netspherebd.daybreak.camera.PushCamera
import com.netspherebd.daybreak.domain.*
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable fun Challenge(initial:Mission,level:Int,name:String,practice:Boolean,snoozes:Int,done:(Mission)->Unit,exit:()->Unit,snooze:()->Unit){
 var mission by rememberSaveable{mutableStateOf(initial)}
 var count by rememberSaveable(mission){mutableIntStateOf(0)}
 var completed by rememberSaveable(mission){mutableStateOf(false)}
 var confirming by rememberSaveable{mutableStateOf(false)}
 val target=mission.counts[if(initial==mission)level else 0]
 fun progress(n:Int){if(!completed){count=n.coerceIn(0,target);if(count==target){completed=true;done(mission)}}}
 BackHandler(!practice){confirming=true}
 Page(if(practice)mission.title else name,if(practice)exit else null){
  Small(if(practice)"Practice" else "Alarm ringing")
  Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Mark(mission);Text(mission.title+" · "+count+" / "+target+" "+mission.unit,fontWeight=FontWeight.Bold)}
  LinearProgressIndicator(progress={count.toFloat()/target},modifier=Modifier.fillMaxWidth().height(7.dp))
  when(mission){
   Mission.MATH->key(count){
    val a=rememberSaveable{Random.nextInt(3,13+level*4)};val b=rememberSaveable{Random.nextInt(2,9+level*2)}
    val options=rememberSaveable{intArrayOf(a+b,a+b-1,a+b+2,a+b+4).apply{shuffle()}}
    var wrong by rememberSaveable{mutableStateOf(false)}
    Panel{Text("Choose the correct answer");Text("$a + $b",fontSize=44.sp,fontWeight=FontWeight.Medium)
     if(wrong)Text("Try again.",color=MaterialTheme.colorScheme.error,modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite})
     options.toList().chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
      row.forEach{n->OutlinedButton({if(n==a+b)progress(count+1)else wrong=true},Modifier.weight(1f).heightIn(min=52.dp)){Text(n.toString(),fontSize=21.sp)}}}}
    }
   }
   Mission.MEMORY->Memory(target,count,::progress)
   Mission.PUSH->{var cue by remember{mutableStateOf("Start the camera when you’re ready.")}
    Panel{PushCamera(count){cue=it.cue;if(it.reps>count)progress(it.reps)};Text(cue,fontWeight=FontWeight.SemiBold)}}
   Mission.SHAKE->Motion{progress(count+1)}
  }
  if(mission!=Mission.MATH)OutlinedButton({mission=Mission.MATH},Modifier.fillMaxWidth()){Text("Use quick maths instead")}
  if(!practice && snoozes>0)OutlinedButton(snooze,Modifier.fillMaxWidth()){Text("Snooze 5 min · $snoozes left")}
  if(!practice)TextButton({confirming=true}){Text("Emergency stop")}
 }
 if(confirming)AlertDialog(onDismissRequest={confirming=false},title={Text("Stop this alarm?")},text={Text("History will show this wake-up as skipped.")},
  confirmButton={TextButton({confirming=false;exit()}){Text("Stop alarm")}},dismissButton={TextButton({confirming=false}){Text("Keep ringing")}})
}
@Composable private fun Memory(target:Int,count:Int,change:(Int)->Unit){
 val pattern=rememberSaveable{IntArray(target){Random.nextInt(4)}}
 var replay by rememberSaveable{mutableIntStateOf(0)};var lit by remember{mutableIntStateOf(-1)}
 var showing by remember{mutableStateOf(true)};var wrong by rememberSaveable{mutableStateOf(false)}
 val latest by rememberUpdatedState(change)
 LaunchedEffect(replay){showing=true;latest(0);lit=-1;delay(600)
  for(tile in pattern){lit=tile;delay(650);lit=-1;delay(230)};showing=false}
 Panel{
  Text(if(showing)"Watch the numbers in order." else "Tap the tiles in the same order.")
  Text(if(lit>=0)"Tile "+(lit+1) else if(showing)"Watch…" else "Your turn",Modifier.semantics{liveRegion=LiveRegionMode.Polite})
  if(wrong)Text("Different order. Watch again.",color=MaterialTheme.colorScheme.error)
  (0..3).chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
   row.forEach{i->Surface(onClick={if(!showing && count<target){if(i==pattern[count]){wrong=false;change(count+1)}else{wrong=true;showing=true;replay++}}},
    modifier=Modifier.weight(1f).height(56.dp),shape=RoundedCornerShape(14.dp),color=if(lit==i)Peach else MaterialTheme.colorScheme.surfaceVariant){
    Box(contentAlignment=Alignment.Center){Text((i+1).toString(),fontWeight=FontWeight.Bold,color=if(lit==i)Pine else MaterialTheme.colorScheme.onSurfaceVariant)}}}}}
  TextButton({showing=true;wrong=false;replay++},enabled=!showing){Text("Replay pattern")}
 }
}
@Composable private fun Motion(shake:()->Unit){
 val sensors=LocalContext.current.getSystemService(SensorManager::class.java);val acc=remember{sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)}
 val callback by rememberUpdatedState(shake);var available by remember{mutableStateOf(acc!=null)}
 LifecycleResumeEffect(acc){
  val listener=object:SensorEventListener{
   var ready=true;var last=0L
   override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
   override fun onSensorChanged(e:SensorEvent){val(x,y,z)=e.values;val g=sqrt(x*x+y*y+z*z)/SensorManager.GRAVITY_EARTH;val now=SystemClock.elapsedRealtime()
    if(g<1.18)ready=true
    if(ready&&g>1.7&&now-last>330){ready=false;last=now;callback()}}
  }
  available=acc!=null&&sensors.registerListener(listener,acc,SensorManager.SENSOR_DELAY_GAME)
  onPauseOrDispose{sensors.unregisterListener(listener)}
 }
 Panel{Text(if(available)"Hold the phone securely. Make a short shake, pause, then repeat." else "Motion sensing is unavailable. Choose quick maths below.")}
}
