package com.netspherebd.daybreak.alarm

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.netspherebd.daybreak.R
import com.netspherebd.daybreak.ui.*

class Platform(private val ctx:Context){
 private val manager = ctx.getSystemService(AlarmManager::class.java)
 val notifications = ctx.getSystemService(NotificationManager::class.java)
 fun exact()=Build.VERSION.SDK_INT<31 || manager.canScheduleExactAlarms()
 fun full()=Build.VERSION.SDK_INT<34 || notifications.canUseFullScreenIntent()
 fun notices()=notifications.areNotificationsEnabled() &&
     (Build.VERSION.SDK_INT<33||ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED) &&
     notifications.getNotificationChannel(CHANNEL)?.importance!=NotificationManager.IMPORTANCE_NONE
 private fun tick(id:String,snoozed:Boolean,at:Long):PendingIntent{
     val uri=Uri.Builder().scheme("daybreak").authority(if(snoozed)"snooze" else "alarm").appendPath(id).build()
     val intent=Intent(ctx,AlarmReceiver::class.java).setData(uri).putExtra("at",at)
     return PendingIntent.getBroadcast(ctx,0,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
 }
 fun schedule(id:String,s:Boolean,at:Long){
     check(exact()){"Allow alarms and reminders in Android Settings."}
     val home=PendingIntent.getActivity(ctx,0,Intent(ctx,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
     manager.setAlarmClock(AlarmManager.AlarmClockInfo(at,home),tick(id,s,at))
 }
 fun cancel(id:String,s:Boolean){manager.cancel(tick(id,s,0))}
 fun channel(){
     val c=NotificationChannel(CHANNEL,"Ringing alarms",NotificationManager.IMPORTANCE_HIGH)
     c.description="Opens the mission when a scheduled alarm rings."
     c.setSound(null,null);c.enableVibration(false);c.lockscreenVisibility=Notification.VISIBILITY_PUBLIC
     notifications.createNotificationChannel(c)
 }
 fun notice(name:String="Alarm ringing"):Notification{
     channel()
     val i=Intent(ctx,RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
     val open=PendingIntent.getActivity(ctx,2,i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
     return Notification.Builder(ctx,CHANNEL).setSmallIcon(R.drawable.status).setContentTitle(name)
         .setContentText("Open your wake-up mission").setCategory(Notification.CATEGORY_ALARM)
         .setOngoing(true).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PUBLIC).setContentIntent(open)
         .apply {
            if(full())setFullScreenIntent(open,true)
            if(Build.VERSION.SDK_INT>=31)setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
         }.build()
 }
 companion object {const val CHANNEL="wake_alarms";const val ID=73}
}
