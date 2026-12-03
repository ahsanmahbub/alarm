package com.netspherebd.daybreak.ui

import android.app.TimePickerDialog
import android.text.format.DateFormat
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
import com.netspherebd.daybreak.data.Alarm
import com.netspherebd.daybreak.domain.*
import java.time.LocalTime
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable fun Choices(items:List<String>,value:Int,pick:(Int)->Unit){FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
 items.forEachIndexed{i,s->FilterChip(i==value,{pick(i)},{Text(s)})}
}}
@Composable fun Editor(old:Alarm?,notify:Boolean,exact:Boolean,fix:(String)->Unit,back:()->Unit,save:(Alarm)->Unit,delete:(String)->Unit){
 val ctx=LocalContext.current
 val id=rememberSaveable{old?.id?:UUID.randomUUID().toString()}
 var h by rememberSaveable{mutableIntStateOf(old?.hour?:LocalTime.now().plusHours(1).hour)}
 var m by rememberSaveable{mutableIntStateOf(old?.minute?:0)}
 var mask by rememberSaveable{mutableIntStateOf(old?.days?:0)}
 var name by rememberSaveable{mutableStateOf(old?.name?:"Morning alarm")}
 var mission by rememberSaveable{mutableStateOf(old?.mission?:Mission.MATH)}
 var level by rememberSaveable{mutableIntStateOf(old?.level?:0)}
 var tone by rememberSaveable{mutableStateOf(old?.tone?:Tone.DAWN)}
 var snoozes by rememberSaveable{mutableIntStateOf(old?.snoozes?:1)}
 var vibrate by rememberSaveable{mutableStateOf(old?.vibrate?:true)}
 var enabled by rememberSaveable{mutableStateOf(old?.enabled?:true)}
 var confirm by rememberSaveable{mutableStateOf(false)}
 Page(if(old==null)"New alarm" else "Edit alarm",back){
  Box(Modifier.fillMaxWidth().clickable(onClickLabel="Change alarm time"){
      TimePickerDialog(ctx,{_,hour,minute->h=hour;m=minute},h,m,DateFormat.is24HourFormat(ctx)).show()
  }){Hero("Alarm time",time(ctx,h,m),"Tap to change time")}
  OutlinedTextField(name,{name=it.take(45)},Modifier.fillMaxWidth(),label={Text("Alarm name")},singleLine=true)
  Small("Repeat · "+repeats(mask))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp)){
   days.forEachIndexed{i,d->val yes=mask and (1 shl i)!=0
    Surface(onClick={mask=mask xor (1 shl i)},modifier=Modifier.weight(1f).heightIn(min=48.dp).semantics{contentDescription=d;selected=yes},
     shape=RoundedCornerShape(11.dp),color=if(yes)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant){
     Box(contentAlignment=Alignment.Center){Text(d.first().toString(),fontWeight=FontWeight.Bold,color=if(yes)MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)}
    }
   }
  }
  Heading("Wake-up mission")
  Mission.entries.forEach{item->Panel({mission=item}){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Mark(item);Column(Modifier.weight(1f)){
    Text(item.title,fontWeight=FontWeight.Bold);Text(item.help,style=MaterialTheme.typography.bodyMedium)}
    RadioButton(item==mission,null)
   }
  }}
  Small("Challenge length");Choices(mission.counts.map{"$it "+mission.unit},level){level=it}
  Small("Alarm sound");Choices(Tone.entries.map{it.title},tone.ordinal){tone=Tone.entries[it]}
  Small("Five-minute snoozes");Choices(listOf("None","One","Two"),snoozes){snoozes=it}
  Row(verticalAlignment=Alignment.CenterVertically){Text("Vibrate",Modifier.weight(1f));Switch(vibrate,{vibrate=it},Modifier.semantics{contentDescription="Vibrate"})}
  if(old!=null)Row(verticalAlignment=Alignment.CenterVertically){Text("Alarm enabled",Modifier.weight(1f));Switch(enabled,{enabled=it},Modifier.semantics{contentDescription="Alarm enabled"})}
  if(enabled&&(!notify||!exact))AccessCard(notify,exact,fix)
  Action("Save alarm",!enabled||(notify&&exact)){save(Alarm(id,h,m,name.trim().ifEmpty{"Morning alarm"},mask,mission,level,tone,snoozes,vibrate,enabled))}
  if(old!=null)TextButton({confirm=true}){Text("Delete alarm",color=MaterialTheme.colorScheme.error)}
 }
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Delete this alarm?")},text={Text(name)},
  confirmButton={TextButton({confirm=false;delete(id)}){Text("Delete")}},dismissButton={TextButton({confirm=false}){Text("Keep")}})
}
