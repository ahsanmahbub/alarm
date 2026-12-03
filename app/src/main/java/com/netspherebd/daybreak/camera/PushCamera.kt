package com.netspherebd.daybreak.camera

import android.Manifest
import android.content.pm.PackageManager
import android.os.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.*
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.util.concurrent.atomic.AtomicBoolean

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable fun PushCamera(reps:Int, onCount:(Count)->Unit) {
 val ctx=LocalContext.current
 val owner=LocalLifecycleOwner.current
 var started by rememberSaveable{mutableStateOf(false)}
 var denied by rememberSaveable{mutableStateOf(false)}
 var rear by rememberSaveable{mutableStateOf(false)}
 var error by remember{mutableStateOf<String?>(null)}
 val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ok->started=ok;denied=!ok}
 Text("Prop your phone to one side, facing you. Keep one shoulder, elbow, wrist and hip in the camera view.")
 if(!ctx.getSystemService(UserManager::class.java).isUserUnlocked){Text("Unlock once after restarting to use the camera. Quick maths is available below.");return}
 if(!started||ctx.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
    if(denied)Text("Camera access is off. Choose quick maths or allow the camera in Android Settings.")
    Button({if(ctx.checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)started=true else ask.launch(Manifest.permission.CAMERA)}){Text("Start camera")}
    return
 }
 val view=remember(ctx){PreviewView(ctx).apply{implementationMode=PreviewView.ImplementationMode.COMPATIBLE;scaleType=PreviewView.ScaleType.FIT_CENTER}}
 AndroidView({view},Modifier.fillMaxWidth().height(182.dp))
 error?.let{Text(it)}
 TextButton({rear=!rear;error=null}){Text("Switch camera")}
 val callback by rememberUpdatedState(onCount)
 DisposableEffect(owner,view,rear){
    val done=AtomicBoolean(false)
    val counter=RepCounter(reps)
    val detector=runCatching{PoseDetection.getClient(PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())}.getOrNull()
    if(detector==null){error="Tracking could not start. Try quick maths.";return@DisposableEffect onDispose{}}
    val preview=Preview.Builder().build()
    val frames=ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
    var camera:ProcessCameraProvider?=null
    frames.setAnalyzer(ctx.mainExecutor){frame->
       val image=frame.image
       if(image==null||done.get())frame.close() else try {
         detector.process(InputImage.fromMediaImage(image,frame.imageInfo.rotationDegrees)).addOnSuccessListener{pose->
            if(!done.get()){
               fun side(vararg keys:Int):Side?{
                  val ps=keys.map{k->val m=pose.getPoseLandmark(k)?:return null;Point(m.position.x,m.position.y,m.inFrameLikelihood)}
                  return Side(ps[0],ps[1],ps[2],ps[3])
               }
               val l=side(PoseLandmark.LEFT_SHOULDER,PoseLandmark.LEFT_ELBOW,PoseLandmark.LEFT_WRIST,PoseLandmark.LEFT_HIP)
               val r=side(PoseLandmark.RIGHT_SHOULDER,PoseLandmark.RIGHT_ELBOW,PoseLandmark.RIGHT_WRIST,PoseLandmark.RIGHT_HIP)
               error=null;callback(counter.update(l,r,SystemClock.elapsedRealtime()))
            }
         }.addOnFailureListener{if(!done.get())error="Tracking is unavailable. Try quick maths."}.addOnCompleteListener{frame.close()}
       }catch(e:RuntimeException){frame.close();if(!done.get())error="Camera paused. Try quick maths."}
    }
    val future=ProcessCameraProvider.getInstance(ctx)
    future.addListener({if(!done.get())runCatching{
       val p=future.get();camera=p
       val selected=if(rear)CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
       val alt=if(rear)CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
       preview.setSurfaceProvider(view.surfaceProvider);p.bindToLifecycle(owner,if(p.hasCamera(selected))selected else alt,preview,frames)
    }.onFailure{error="Camera unavailable. Switch cameras or use quick maths."}},ctx.mainExecutor)
    onDispose{done.set(true);frames.clearAnalyzer();camera?.unbind(preview,frames);detector.close()}
 }
}
