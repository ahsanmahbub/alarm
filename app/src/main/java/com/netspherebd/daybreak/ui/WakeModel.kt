package com.netspherebd.daybreak.ui

import androidx.lifecycle.*
import com.netspherebd.daybreak.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class Home(val alarms:List<Alarm> = emptyList(),val sessions:List<Session> = emptyList(),val events:List<Event> = emptyList(),val loaded:Boolean=false)
class WakeModel(private val repo:Repository):ViewModel(){
 val state=combine(repo.alarms,repo.sessions,repo.history){a,s,e->Home(a,s,e,true)}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),Home())
 val error=MutableStateFlow<String?>(null)
 private fun action(done:()->Unit={},operation:suspend()->Unit){viewModelScope.launch{
     try{operation();done()}catch(e:Exception){error.value=when(e){
       is IllegalStateException->e.message?:"Could not save that change."
       is SecurityException->"Check alarm access in Settings."
       else->"Could not save that change. Try again."
     }}
 }}
 fun save(a:Alarm,done:()->Unit={})=action(done){repo.save(a)}
 fun remove(id:String,done:()->Unit)=action(done){repo.delete(id)}
 fun trial(done:()->Unit)=action(done){repo.save(Alarm(name="Alarm check"),trial=true)}
 fun cancel(id:String)=action{repo.cancelSnooze(id)}
 fun clear()=action{repo.clearHistory()}
}
