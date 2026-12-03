package com.netspherebd.daybreak.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.netspherebd.daybreak.domain.Mission
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

val Pine = Color(0xFF172F30)
val Peach = Color(0xFFFFBC86)
val Cream = Color(0xFFF8F6EF)
val Round = RoundedCornerShape(23.dp)
@Composable fun Theme(dark:Boolean=isSystemInDarkTheme(),content:@Composable ()->Unit){
 val colors=if(dark)darkColorScheme(primary=Peach,onPrimary=Pine,surface=Color(0xFF1B2F30),background=Color(0xFF101E20),
     onBackground=Cream,onSurface=Cream,surfaceVariant=Color(0xFF2A3E3C),onSurfaceVariant=Color(0xFFD0DBD3),outlineVariant=Color(0xFF465B55))
 else lightColorScheme(primary=Color(0xFF30605A),onPrimary=Color.White,surface=Color(0xFFFFFDFA),background=Cream,
     onSurface=Pine,onBackground=Pine,surfaceVariant=Color(0xFFEBEFE6),onSurfaceVariant=Color(0xFF4C6059),outlineVariant=Color(0xFFD6DBD0))
 MaterialTheme(colorScheme=colors,content=content)
}
@Composable fun Small(text:String,color:Color=MaterialTheme.colorScheme.onSurfaceVariant){
 Text(text.uppercase(Locale.getDefault()),fontSize=11.sp,lineHeight=16.sp,letterSpacing=1.5.sp,fontWeight=FontWeight.Bold,color=color)
}
@Composable fun Heading(text:String){Text(text,fontSize=22.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.6).sp)}
@Composable fun Panel(click:(()->Unit)?=null,body:@Composable ColumnScope.()->Unit){
 val box=Modifier.fillMaxWidth().clip(Round).background(MaterialTheme.colorScheme.surface).border(1.dp,MaterialTheme.colorScheme.outlineVariant,Round)
 Column((if(click!=null)box.clickable(onClick=click) else box).padding(17.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=body)
}
@Composable fun Action(text:String,enabled:Boolean=true,click:()->Unit) {
 Button(click,Modifier.fillMaxWidth().heightIn(min=53.dp),enabled=enabled,shape=RoundedCornerShape(16.dp)){Text(text,fontSize=16.sp,fontWeight=FontWeight.SemiBold)}
}
@Composable fun Page(title:String,back:(()->Unit)?=null,trailing:@Composable (()->Unit)?=null,content:@Composable ColumnScope.()->Unit) {
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){if(back!=null)TextButton(back,contentPadding=PaddingValues(5.dp)){Text("‹ Back")}
   Text(title,Modifier.weight(1f),fontSize=30.sp,lineHeight=36.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-1.1).sp);trailing?.invoke()}
  content();Spacer(Modifier.height(6.dp))
 }
}
@Composable fun Hero(eyebrow:String,title:String,detail:String){
 Box(Modifier.fillMaxWidth().heightIn(min=160.dp).clip(Round).background(Pine)){
  Canvas(Modifier.matchParentSize()){
   val w=size.width;val h=size.height;val c=Offset(w*.78f,h*.73f);val r=minOf(w*.21f,h*.33f)
   for(k in listOf(1.32f,1.7f,2.15f))drawCircle(Peach.copy(alpha=.3f),r*k,c,style=Stroke(1.dp.toPx()))
   drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFDDAA),Color(0xFFED9665)),c.y-r,c.y+r),r,c)
   val back=Path().apply{moveTo(0f,h*.95f);cubicTo(w*.28f,h*.90f,w*.64f,h*.63f,w,h*.84f);lineTo(w,h);lineTo(0f,h);close()}
   drawPath(back,Color(0xFF58776D))
   val front=Path().apply{moveTo(0f,h*.95f);cubicTo(w*.35f,h*1.08f,w*.62f,h*.94f,w,h*.77f);lineTo(w,h);lineTo(0f,h);close()}
   drawPath(front,Color(0xFF30534F))
  }
  Column(Modifier.fillMaxWidth(.75f).padding(19.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Small(eyebrow,Peach);Text(title,color=Cream,fontWeight=FontWeight.Medium,fontSize=39.sp,lineHeight=42.sp,letterSpacing=(-1.5).sp)
   Text(detail,color=Color(0xFFE2EDE4),fontSize=14.sp,lineHeight=19.sp)
  }
 }
}
@Composable fun Mark(m:Mission){
 val tint=listOf(Color(0xFFF7DAB9),Color(0xFFD8E6D0),Color(0xFFD7E8EB),Color(0xFFE7DDF0))[m.ordinal]
 Box(Modifier.size(43.dp).clip(RoundedCornerShape(13.dp)).background(tint),contentAlignment=Alignment.Center){
  Canvas(Modifier.size(25.dp)){
   val u=size.width/24;val t=1.8f*u
   fun line(x:Int,y:Int,xx:Int,yy:Int)=drawLine(Pine,Offset(x*u,y*u),Offset(xx*u,yy*u),t,StrokeCap.Round)
   when(m){
    Mission.MATH->{line(3,8,13,8);line(8,3,8,13);line(13,15,21,15);line(13,19,21,19)}
    Mission.MEMORY->for(x in listOf(3,14))for(y in listOf(3,14))drawRect(Pine,Offset(x*u,y*u),Size(7*u,7*u),style=Stroke(t))
    Mission.PUSH->{drawCircle(Pine,2.5f*u,Offset(18*u,6*u));line(3,17,13,10);line(13,10,15,14);line(15,14,19,16);line(2,20,22,20)}
    Mission.SHAKE->{line(8,5,15,3);line(15,3,18,18);line(18,18,11,20);line(11,20,8,5);line(3,9,4,14);line(20,7,21,12)}
   }
  }
 }
}
fun time(ctx:Context,h:Int,m:Int):String=LocalTime.of(h,m).format(DateTimeFormatter.ofPattern(if(DateFormat.is24HourFormat(ctx))"HH:mm" else "h:mm a",Locale.getDefault()))
fun local(at:Long)=Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
fun whenDay(at:Long):String=when(val d=local(at).toLocalDate()){
 LocalDate.now()->"Today";LocalDate.now().plusDays(1)->"Tomorrow";else->d.format(DateTimeFormatter.ofPattern("EEE, MMM d",Locale.getDefault()))
}
