package com.netspherebd.daybreak.data

import androidx.room.withTransaction
import com.netspherebd.daybreak.domain.*
import com.netspherebd.daybreak.alarm.Platform
import kotlinx.coroutines.sync.*
import java.time.*

const val RING_WINDOW=600000L
class Repository(private val db:AlarmDb,private val platform:Platform){
 private val dao=db.dao()
 private val lock=Mutex()
 val alarms=dao.alarms()
 val sessions=dao.sessions()
 val history=dao.history()
 suspend fun save(a:Alarm,trial:Boolean=false)=lock.withLock {
     val now=System.currentTimeMillis()
     val at=when{!a.enabled->0L;trial->now+20000;else->nextAt(a.hour,a.minute,a.days,now)}
     if(at>0){
         check(platform.notices()){"Enable alarm notifications first."}
         platform.schedule(a.id,false,at)
     }else platform.cancel(a.id,false)
     db.withTransaction{
         val t=Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
         dao.put(if(trial)a.copy(hour=t.hour,minute=t.minute,at=at) else a.copy(at=at))
         clearSessions(a.id)
     }
 }
 private suspend fun clearSessions(id:String){
     dao.allSessions().filter{it.alarmId==id}.forEach { if(it.waiting)platform.cancel(it.id,true);dao.drop(it.id) }
 }
 suspend fun delete(id:String)=lock.withLock {
     platform.cancel(id,false)
     db.withTransaction {clearSessions(id);dao.remove(id)}
 }
 private suspend fun record(s:Session,result:String,actual:Mission=s.mission){
     dao.add(Event(name=s.name,mission=actual,result=result,at=System.currentTimeMillis()))
     dao.trim();dao.drop(s.id)
 }
 suspend fun deliver(id:String,snoozed:Boolean,expected:Long):Boolean=lock.withLock {
     val now=System.currentTimeMillis()
     db.withTransaction {
         val s=if(snoozed){
             val old=dao.session(id)?:return@withTransaction false
             if(!old.waiting||old.at!=expected)return@withTransaction false
             old.copy(at=now,waiting=false)
         }else{
             val a=dao.alarm(id)?:return@withTransaction false
             if(!a.enabled||a.at!=expected)return@withTransaction false
             val next=if(a.days==0)0 else nextAt(a.hour,a.minute,a.days,maxOf(now,expected))
             if(next>0 && platform.exact())platform.schedule(a.id,false,next)
             dao.put(a.copy(enabled=next>0,at=next))
             Session(a.id+"@"+expected,a.id,a.name,a.mission,a.level,a.tone,a.vibrate,a.snoozes,at=now)
         }
         if(now-expected>=RING_WINDOW){record(s,"Missed");false}else{dao.put(s);true}
     }
 }
 suspend fun finish(id:String,outcome:String,actual:Mission?=null)=lock.withLock {
     db.withTransaction{dao.session(id)?.takeIf{!it.waiting}?.let{record(it,outcome,actual?:it.mission)}}
 }
 suspend fun snooze(id:String)=lock.withLock {
     db.withTransaction{
         val s=dao.session(id)?:return@withTransaction
         if(s.waiting||s.used>=s.limit)return@withTransaction
         val t=System.currentTimeMillis()+300000L
         platform.schedule(id,true,t);dao.put(s.copy(waiting=true,used=s.used+1,at=t))
     }
 }
 suspend fun cancelSnooze(id:String)=lock.withLock {
     db.withTransaction{dao.session(id)?.takeIf{it.waiting}?.let{platform.cancel(id,true);record(it,"Snooze cancelled")}}
 }
 suspend fun restore(clockChanged:Boolean=false,boot:Boolean=false)=lock.withLock {
     if(!platform.exact())return@withLock
     val now=System.currentTimeMillis()
     db.withTransaction {
         for(a in dao.all().filter{it.enabled}){
             val stale=a.at<now-RING_WINDOW
             if(stale && a.days==0 && !clockChanged){
                 dao.put(a.copy(enabled=false,at=0))
                 dao.add(Event(name=a.name,mission=a.mission,result="Missed",at=now));dao.trim()
             }else {
                 val t=if(stale||clockChanged)nextAt(a.hour,a.minute,a.days,now)else a.at
                 platform.schedule(a.id,false,t)
                 if(t!=a.at)dao.put(a.copy(at=t))
             }
         }
         for(s in dao.allSessions()){
             if(now-s.at>=RING_WINDOW || (boot&&!s.waiting))record(s,"Missed")
             else if(s.waiting)platform.schedule(s.id,true,s.at)
         }
     }
 }
 suspend fun clearHistory()=dao.clear()
}
