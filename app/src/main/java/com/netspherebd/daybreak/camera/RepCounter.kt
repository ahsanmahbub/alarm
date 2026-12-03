package com.netspherebd.daybreak.camera

import kotlin.math.*

data class Point(val x:Float,val y:Float,val confidence:Float)
data class Side(val shoulder:Point,val elbow:Point,val wrist:Point,val hip:Point){
    val confidence get()=minOf(shoulder.confidence,elbow.confidence,wrist.confidence,hip.confidence)
}
data class Count(val reps:Int,val cue:String)
class RepCounter(initial:Int=0) {
    private enum class Phase{FIND_TOP,UP,DOWN}
    private var phase=Phase.FIND_TOP
    private var reps=initial
    private var preferLeft:Boolean?=null
    private var visibleAt=0L
    private var previousAngle=Double.NaN
    private var zone=""
    private var stable=0
    private var transition=0L
    private var lastRep=0L
    private fun reset(){phase=Phase.FIND_TOP;preferLeft=null;previousAngle=Double.NaN;zone="";stable=0}
    fun update(left:Side?,right:Side?,now:Long):Count{
        if(visibleAt!=0L && now-visibleAt>1000)reset()
        val choose=preferLeft?:((left?.confidence?:0f)>=(right?.confidence?:0f))
        val side=if(choose)left else right
        if(side==null||side.confidence<.7f)return Count(reps,"Bring your shoulder, elbow, wrist and hip into view.")
        val (s,e,w,h)=side
        if(abs(s.x-h.x)<24 || abs(s.y-h.y)>abs(s.x-h.x)*.85f){reset();return Count(reps,"Turn side-on and keep your body in view.")}
        preferLeft=choose;visibleAt=now
        val ax=(s.x-e.x).toDouble();val ay=(s.y-e.y).toDouble()
        val bx=(w.x-e.x).toDouble();val by=(w.y-e.y).toDouble()
        val length=hypot(ax,ay)*hypot(bx,by)
        if(length<100)return Count(reps,"Move a little closer.")
        val raw=Math.toDegrees(acos(((ax*bx+ay*by)/length).coerceIn(-1.0,1.0)))
        previousAngle=if(previousAngle.isNaN())raw else .62*raw+.38*previousAngle
        val current=when{previousAngle>=150->"up";previousAngle<=102->"down";else->"middle"}
        if(current==zone)stable++ else{zone=current;stable=1}
        if(stable>=2)when(phase){
            Phase.FIND_TOP->if(zone=="up"){phase=Phase.UP;transition=now}
            Phase.UP->if(zone=="down"&&now-transition>=160){phase=Phase.DOWN;transition=now}
            Phase.DOWN->if(zone=="up"&&now-transition>=160&&now-lastRep>=550){phase=Phase.UP;transition=now;lastRep=now;reps++}
        }
        return Count(reps,when(phase){Phase.FIND_TOP->"Start with arms extended.";Phase.UP->"Lower when ready.";Phase.DOWN->"Push back up to finish one rep."})
    }
}
