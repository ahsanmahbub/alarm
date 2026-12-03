package com.netspherebd.daybreak.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netspherebd.daybreak.*
import com.netspherebd.daybreak.data.*
import com.netspherebd.daybreak.domain.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

class MainActivity:ComponentActivity(){
 private val app get()=application as DaybreakApp
 private var revision by mutableIntStateOf(0)
 override fun onCreate(state:Bundle?){
    super.onCreate(state);enableEdgeToEdge();volumeControlStream=AudioManager.STREAM_ALARM;app.platform.channel()
    setContent{Theme{val vm:WakeModel=viewModel{WakeModel(app.repo)};HomeScreen(this,app,vm,revision)}}
 }
 override fun onResume(){super.onResume();revision++;app.scope.launch{runCatching{app.repo.restore()}}}
}
@Composable fun AccessCard(n:Boolean,e:Boolean,fix:(String)->Unit){Panel{
 Text("Alarm setup",fontWeight=FontWeight.Bold)
 if(!n)TextButton({fix("notifications")}){Text("Enable alarm notifications")}
 if(!e)TextButton({fix("exact")}){Text("Allow exact alarms")}
}}
@Composable private fun Glyph(index:Int){
 val color=MaterialTheme.colorScheme.onSurface
 Canvas(Modifier.size(23.dp)){
   val u=size.width/24f
   fun line(x:Int,y:Int,xx:Int,yy:Int)=drawLine(color,Offset(x*u,y*u),Offset(xx*u,yy*u),1.8f*u)
   if(index==1){for(x in listOf(3,14))for(y in listOf(3,14))drawRect(color,Offset(x*u,y*u),Size(7*u,7*u),style=Stroke(1.8f*u))}
   else{drawCircle(color,8*u,Offset(12*u,13*u),style=Stroke(1.8f*u));line(12,8,12,13);line(12,13,16,15)
    if(index==0){line(2,6,6,3);line(18,3,22,6)}}
 }
}
@Composable private fun HomeScreen(ctx:MainActivity,app:DaybreakApp,vm:WakeModel,revision:Int){
 val data by vm.state.collectAsStateWithLifecycle()
 var page by rememberSaveable{mutableStateOf("Alarms")}
 var editing by rememberSaveable{mutableStateOf<String?>(null)}
 var practice by rememberSaveable{mutableStateOf<Mission?>(null)}
 var success by rememberSaveable{mutableStateOf(false)}
 var localRevision by remember{mutableIntStateOf(0)}
 var asked by rememberSaveable{mutableStateOf(false)}
 val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){localRevision++}
 val n=remember(revision,localRevision){app.platform.notices()};val e=remember(revision,localRevision){app.platform.exact()};val full=remember(revision){app.platform.full()}
 val notices=remember{SnackbarHostState()};val scope=rememberCoroutineScope()
 val err by vm.error.collectAsStateWithLifecycle()
 LaunchedEffect(err){err?.let{notices.showSnackbar(it);vm.error.value=null}}
 val fix:(String)->Unit={required->
  fun settings(i:Intent){runCatching{ctx.startActivity(i)}.onFailure{runCatching{ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+ctx.packageName)))}}}
  when(required){
   "notifications"->if(Build.VERSION.SDK_INT>=33&&!asked&&ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){asked=true;launcher.launch(Manifest.permission.POST_NOTIFICATIONS)}else settings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,ctx.packageName))
   "exact"->if(Build.VERSION.SDK_INT>=31)settings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+ctx.packageName)))
   "full"->if(Build.VERSION.SDK_INT>=34)settings(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+ctx.packageName)))
  }
 }
 fun back(){when{editing!=null->editing=null;practice!=null||success->{practice=null;success=false};else->page="Alarms"}}
 BackHandler(editing!=null||practice!=null||success||page!="Alarms",onBack=::back)
 Scaffold(containerColor=MaterialTheme.colorScheme.background,snackbarHost={SnackbarHost(notices)},bottomBar={
  if(editing==null&&practice==null&&!success&&page!="Settings")NavigationBar(containerColor=MaterialTheme.colorScheme.surface){
   listOf("Alarms","Missions","History").forEachIndexed{i,item->NavigationBarItem(page==item,{page=item},icon={Glyph(i)},label={Text(item)})}
  }
 }){insets->Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding()){
  val settings:@Composable ()->Unit={TextButton({page="Settings"}){Text("Settings")}}
  when{
   editing!=null->{val item=data.alarms.firstOrNull{it.id==editing};if(data.loaded&&(item!=null||editing=="new"))key(editing){
    Editor(item,n,e,fix,::back,{a->vm.save(a){editing=null;scope.launch{notices.showSnackbar(if(a.enabled)"Alarm set" else "Changes saved")}}},{id->vm.remove(id){editing=null}})}}
   practice!=null->key(practice){Challenge(practice!!,0,"Practice",true,0,{practice=null;success=true},::back,{})}
   success->Page("Mission complete",::back){Hero("Practice complete","Nicely done","Your scheduled alarms are unchanged.");Action("Back to missions"){success=false}}
   page=="Settings"->Page("Settings",::back){
    Small("Alarm access")
    listOf(Triple("Alarm notifications",n,"notifications"),Triple("Exact alarm timing",e,"exact"),Triple("Lock-screen display",full,"full")).forEach{(label,allowed,key)->Panel{
     Row(verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f),fontWeight=FontWeight.SemiBold);if(allowed)Text("Allowed",color=MaterialTheme.colorScheme.primary)else TextButton({fix(key)}){Text("Set up")}}
    }}
    Action("Try an alarm in 20 seconds",n&&e){vm.trial{page="Alarms";scope.launch{notices.showSnackbar("Alarm check in 20 seconds")}}}
    Text("Start the check, then lock your phone. A maths mission will ring once.",style=MaterialTheme.typography.bodyMedium)
    Heading("Privacy");Panel{Text("Everything stays on this phone",fontWeight=FontWeight.Bold)
     Text("Camera frames and motion readings are processed on your phone and discarded. Daybreak keeps your alarms and latest 30 results locally.")
     TextButton({runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/ahsanmahbub/alarm/blob/main/PRIVACY.md")))}}){Text("Read the privacy policy")}}
    Text("Daybreak "+BuildConfig.VERSION_NAME,style=MaterialTheme.typography.bodySmall)
   }
   page=="Missions"->Page("Missions",trailing=settings){
    Text("Try a challenge before setting an alarm.",color=MaterialTheme.colorScheme.onSurfaceVariant)
    Mission.entries.forEach{m->Panel({practice=m}){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)){
     Mark(m);Column(Modifier.weight(1f)){Text(m.title,fontWeight=FontWeight.Bold);Text(m.help,style=MaterialTheme.typography.bodyMedium)};Text("Try",color=MaterialTheme.colorScheme.primary)}}}
   }
   page=="History"->{
    var confirm by remember{mutableStateOf(false)}
    Page("History",trailing=settings){
     if(data.events.isEmpty())Panel{Text("No wake-ups yet",fontWeight=FontWeight.Bold);Text("Completed, skipped and missed alarms appear here.")}
     data.events.forEach{v->Panel{Text(v.name,fontWeight=FontWeight.Bold);Text(v.result+" · "+v.mission.title);Text(local(v.at).format(DateTimeFormatter.ofPattern("EEE, MMM d · HH:mm")),style=MaterialTheme.typography.bodySmall)}}
     if(data.events.isNotEmpty())TextButton({confirm=true}){Text("Clear history")}
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Clear wake-up history?")},text={Text("This removes your saved results from this phone.")},confirmButton={TextButton({vm.clear();confirm=false}){Text("Clear history")}},dismissButton={TextButton({confirm=false}){Text("Keep")}})
   }
   else->Page("Daybreak",trailing=settings){
    val snoozed=data.sessions.filter{it.waiting}
    val next=(data.alarms.filter{it.enabled}.map{it.at to it.name}+snoozed.map{it.at to it.name}).minByOrNull{it.first}
    val t=next?.let{local(it.first)}
    Hero("Next alarm",if(t!=null)time(ctx,t.hour,t.minute)else "Sleep in",if(next!=null)whenDay(next.first)+" · "+next.second else "No alarms scheduled")
    if(data.sessions.any{!it.waiting})Action("Open ringing alarm"){ctx.startActivity(Intent(ctx,RingActivity::class.java))}
    if(!n||!e)AccessCard(n,e,fix)
    Action("Add alarm"){editing="new"}
    snoozed.forEach{s->Panel{val now=local(s.at);Text("Snoozed until "+time(ctx,now.hour,now.minute),fontWeight=FontWeight.Bold);Text(s.name);TextButton({vm.cancel(s.id)}){Text("Cancel snooze")}}}
    Heading("Your alarms")
    if(data.loaded&&data.alarms.isEmpty())Panel{Text("Set your first alarm",fontWeight=FontWeight.Bold);Text("Choose a time and a mission to start your morning.")}
    data.alarms.forEach{a->Panel({editing=a.id}){
     Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(time(ctx,a.hour,a.minute),fontSize=31.sp,letterSpacing=(-1).sp);Text(a.name,fontWeight=FontWeight.SemiBold)}
      Switch(a.enabled,{on->if(on&&(!n||!e))fix(if(!n)"notifications" else "exact")else vm.save(a.copy(enabled=on))},Modifier.semantics{contentDescription="Enable "+a.name})}
     Text(repeats(a.days)+" · "+a.mission.title,color=MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.bodyMedium)
    }}
   }
  }
 }}
}
