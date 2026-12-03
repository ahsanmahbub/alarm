package com.netspherebd.daybreak.alarm

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.*
import android.net.Uri
import android.os.*
import com.netspherebd.daybreak.*
import com.netspherebd.daybreak.data.*
import com.netspherebd.daybreak.domain.Tone
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class RingingService:Service(){
 private val app get()=application as DaybreakApp
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
 private var active:Job?=null
 private var player:MediaPlayer?=null
 private var lock:PowerManager.WakeLock?=null
 private var focus:AudioFocusRequest?=null
 private val audio by lazy{getSystemService(AudioManager::class.java)}
 private val vibrator by lazy{getSystemService(Vibrator::class.java)}
 private val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
 override fun onBind(intent:Intent?)=null
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
    if(active?.isActive==true)return START_STICKY
    val n=app.platform.notice()
    if(Build.VERSION.SDK_INT>=29)startForeground(Platform.ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
    else startForeground(Platform.ID,n)
    active=scope.launch{
        app.repo.sessions.map{all->all.firstOrNull{!it.waiting}}.distinctUntilChanged().collectLatest{s->
            stopSound()
            if(s==null){stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return@collectLatest}
            val remaining=s.at+RING_WINDOW-System.currentTimeMillis()
            if(remaining>0){
                app.platform.notifications.notify(Platform.ID,app.platform.notice(s.name))
                play(s,remaining);delay(remaining)
            }
            app.repo.finish(s.id,"Missed")
        }
    }
    return START_STICKY
 }
 private fun play(s:Session,remaining:Long){
    lock=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Daybreak:alarm").apply{acquire(minOf(remaining,RING_WINDOW)+2000)}
    focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attrs)
        .setOnAudioFocusChangeListener{change->
            runCatching{ if(change==AudioManager.AUDIOFOCUS_GAIN)player?.start() else if(change<0)player?.pause() }
        }.build()
    val fallback=Uri.parse("android.resource://$packageName/"+if(s.tone==Tone.BELL)R.raw.softbell else R.raw.daylight)
    val chosen=if(s.tone==Tone.SYSTEM)RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) else fallback
    fun start(uri:Uri):MediaPlayer?{
        val p=MediaPlayer()
        return try{p.setAudioAttributes(attrs);p.setDataSource(this,uri);p.isLooping=true;p.prepare();p.start();p}catch(e:Exception){p.release();null}
    }
    if(audio.requestAudioFocus(focus!!)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED)player=start(chosen)?:start(fallback)
    if(s.vibrate&&vibrator.hasVibrator()) {
        val effect=VibrationEffect.createWaveform(longArrayOf(0,220,160,220,1700),0)
        if(Build.VERSION.SDK_INT>=33)vibrator.vibrate(effect,VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        else @Suppress("DEPRECATION") vibrator.vibrate(effect,attrs)
    }
 }
 private fun stopSound(){
    player?.release();player=null;vibrator.cancel()
    focus?.let{audio.abandonAudioFocusRequest(it)};focus=null
    lock?.let{if(it.isHeld)it.release()};lock=null
 }
 override fun onDestroy(){scope.cancel();stopSound();super.onDestroy()}
}
