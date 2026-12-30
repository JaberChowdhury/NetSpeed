package com.jaber.netspeed
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// In-app updates, MindVault style: a compact pill appears when a newer GitHub
// release exists (available -> download progress -> Install), never auto-installs.
// Plus a manual "Check for updates" card. No extra dependencies: HttpURLConnection
data class Release(val tag:String,val version:String,val apkUrl:String,
 val apkName:String,val size:Long,val notes:String)

enum class UpdateStatus{IDLE,CHECKING,UPTODATE,AVAILABLE,DOWNLOADING,READY,ERROR}

class Updater(private val ctx:Context,private val scope:CoroutineScope){
 var status by mutableStateOf(UpdateStatus.IDLE)
 var release by mutableStateOf<Release?>(null)
 var progress by mutableFloatStateOf(-1f) // 0..1, -1 = unknown
 var message by mutableStateOf("")
 var dismissed by mutableStateOf(false)
 val currentVersion:String get()=runCatching{
  ctx.packageManager.getPackageInfo(ctx.packageName,0).versionName}.getOrNull()?:"0.0.0"
 private val apkFile get()=File(File(ctx.cacheDir,"updates"),
  release?.apkName?:"update.apk")

 fun check(manual:Boolean){
  if(status==UpdateStatus.CHECKING||status==UpdateStatus.DOWNLOADING)return
  if(!manual&&System.currentTimeMillis()-lastAutoCheck<6*3600_000L)return
  if(!manual)lastAutoCheck=System.currentTimeMillis()
  status=UpdateStatus.CHECKING;if(manual)message=""
  scope.launch(Dispatchers.IO){
   val r=runCatching{fetchLatest()}
   withContext(Dispatchers.Main){
    r.onSuccess{rel->
     if(compareVersions(rel.version,currentVersion)>0){
      release=rel;dismissed=false
      status=if(apkFile.exists()&&apkFile.length()>0&&(rel.size<=0||apkFile.length()==rel.size))
       UpdateStatus.READY else UpdateStatus.AVAILABLE
      message="Version ${rel.version} is available"
     }else{status=UpdateStatus.UPTODATE
      message="You're on the latest version ($currentVersion)"}}
     .onFailure{status=UpdateStatus.ERROR
      message=if(manual)"Couldn't check for updates. Check your connection."
       else ""}}}}
 fun download(){
  val rel=release?:return
  if(apkFile.exists()&&apkFile.length()>0&&(rel.size<=0||apkFile.length()==rel.size)){
   status=UpdateStatus.READY;return}
  status=UpdateStatus.DOWNLOADING;progress=-1f
  scope.launch(Dispatchers.IO){
   val r=runCatching{downloadApk(rel){p->
     scope.launch(Dispatchers.Main){progress=p}}}
   withContext(Dispatchers.Main){
    r.onSuccess{status=UpdateStatus.READY;progress=1f
     message="Version ${rel.version} downloaded"}
     .onFailure{status=UpdateStatus.ERROR
      message="Download failed. Tap Download to try again."}}}}
 fun install(){
  val f=apkFile;if(!f.exists()){download();return}
  // Android 8+: user must allow installs from this app once.
  if(Build.VERSION.SDK_INT>=26&&!ctx.packageManager.canRequestPackageInstalls()){
   message="Allow NetPulse to install updates, then tap Install again."
   runCatching{ctx.startActivity(Intent(
    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
    Uri.parse("package:${ctx.packageName}"))
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
   return}
  val uri=FileProvider.getUriForFile(ctx,"com.jaber.netspeed.files",f)
  ctx.startActivity(Intent(Intent.ACTION_VIEW).apply{
   setDataAndType(uri,"application/vnd.android.package-archive")
   addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or
    Intent.FLAG_ACTIVITY_NEW_TASK)})}
 private fun fetchLatest():Release{
  // No GitHub API: unauthenticated API is 60 req/hr per IP and carrier NAT
  // shares one IP across many users -> 403 rate-limit looked like a network
  // error. github.com/releases/latest 302-redirects to the latest tag.
  var last:Exception?=null
  repeat(2){attempt->
   try{
    val c=URL("https://github.com/JaberChowdhury/NetSpeed/releases/latest")
     .openConnection() as HttpURLConnection
    c.connectTimeout=10_000;c.readTimeout=15_000
    c.instanceFollowRedirects=false
    c.setRequestProperty("User-Agent","NetPulse-Android")
    val loc=c.getHeaderField("Location");val code=c.responseCode
    c.disconnect()
    val tag=loc?.substringAfterLast("/tag/")?.takeIf{it.startsWith("v")}
     ?:error("Unexpected response ($code)")
    val name="NetSpeed-$tag.apk"
    return Release(tag,tag.removePrefix("v"),
     "https://github.com/JaberChowdhury/NetSpeed/releases/download/$tag/$name",
     name,0,"")
   }catch(e:Exception){last=e;if(attempt==0)Thread.sleep(800)}}
  throw last?:error("Update check failed")}
 private fun downloadApk(rel:Release,onProgress:(Float)->Unit){
  val dir=File(ctx.cacheDir,"updates").apply{mkdirs()}
  val tmp=File(dir,rel.apkName+".part")
  val c=URL(rel.apkUrl).openConnection() as HttpURLConnection
  c.connectTimeout=15_000;c.readTimeout=60_000
  c.setRequestProperty("User-Agent","NetPulse-Android")
  val total=if(c.contentLengthLong>0)c.contentLengthLong else rel.size
  c.inputStream.use{input->tmp.outputStream().use{out->
   val buf=ByteArray(64*1024);var done=0L
   while(true){val n=input.read(buf);if(n<0)break
    out.write(buf,0,n);done+=n
    if(total>0)onProgress(done.toFloat()/total)}}}
  check(rel.size<=0||tmp.length()==rel.size){"Incomplete download"}
  val dest=File(dir,rel.apkName);dest.delete()
  check(tmp.renameTo(dest)){"Couldn't save update"}}
 companion object{private var lastAutoCheck=0L}
}
fun compareVersions(a:String,b:String):Int{
 fun parts(s:String)=s.removePrefix("v").split('.')
  .map{it.takeWhile{c->c.isDigit()}.toIntOrNull()?:0}
 val pa=parts(a);val pb=parts(b)
 for(i in 0 until maxOf(pa.size,pb.size)){
  val d=(pa.getOrElse(i){0})-(pb.getOrElse(i){0});if(d!=0)return d}
 return 0}

@Composable fun rememberUpdater():Updater{
 val ctx=LocalContext.current;val scope=rememberCoroutineScope()
 val updater=remember{Updater(ctx.applicationContext,scope)}
 LaunchedEffect(Unit){updater.check(manual=false)}
 return updater}

// Compact pill, like MindVault's update pill: only when an update exists.
@Composable fun UpdatePill(u:Updater){
 val show=!u.dismissed&&u.release!=null&&u.status in listOf(
  UpdateStatus.AVAILABLE,UpdateStatus.DOWNLOADING,UpdateStatus.READY)
 AnimatedVisibility(show,
  enter=slideInVertically(spring()){it}+fadeIn(),
  exit=slideOutVertically{it}+fadeOut()){
  Surface(shape=CircleShape,tonalElevation=6.dp,shadowElevation=6.dp,
   color=MaterialTheme.colorScheme.primaryContainer){
   Row(Modifier.padding(start=16.dp,end=6.dp,top=6.dp,bottom=6.dp),
    verticalAlignment=Alignment.CenterVertically,
    horizontalArrangement=Arrangement.spacedBy(10.dp)){
    Text(when(u.status){
      UpdateStatus.DOWNLOADING->"Downloading v${u.release?.version}" +
       if(u.progress>=0)" ${(u.progress*100).toInt()}%" else "…"
      UpdateStatus.READY->"v${u.release?.version} ready"
      else->"Update v${u.release?.version} available"},
     style=MaterialTheme.typography.labelLarge,
     color=MaterialTheme.colorScheme.onPrimaryContainer)
    when(u.status){
     UpdateStatus.AVAILABLE->Button(onClick={u.download()},
      contentPadding=PaddingValues(horizontal=14.dp,vertical=6.dp)){
      Text("Download")}
     UpdateStatus.DOWNLOADING->if(u.progress>=0)
      CircularProgressIndicator(progress={u.progress},
       Modifier.size(22.dp),strokeWidth=3.dp)
      else CircularProgressIndicator(Modifier.size(22.dp),strokeWidth=3.dp)
     UpdateStatus.READY->Button(onClick={u.install()},
      contentPadding=PaddingValues(horizontal=14.dp,vertical=6.dp)){
      Text("Install")}
     else->{}}
    if(u.status!=UpdateStatus.DOWNLOADING)
     IconButton(onClick={u.dismissed=true},Modifier.size(32.dp)){
      Text("✕",style=MaterialTheme.typography.labelLarge,
       color=MaterialTheme.colorScheme.onPrimaryContainer)}}}}}

// Manual option in settings: current version + check / download / install.
@Composable fun UpdateCard(u:Updater){
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
    verticalAlignment=Alignment.CenterVertically){
    Column{
     Text("App updates",style=MaterialTheme.typography.titleMedium)
     Text("Current version ${u.currentVersion}",
      style=MaterialTheme.typography.bodySmall,
      color=MaterialTheme.colorScheme.onSurfaceVariant)}
    when(u.status){
     UpdateStatus.CHECKING->CircularProgressIndicator(Modifier.size(24.dp))
     UpdateStatus.AVAILABLE->Button(onClick={u.download()}){
      Text("Download v${u.release?.version}")}
     UpdateStatus.DOWNLOADING->Text(
      if(u.progress>=0)"${(u.progress*100).toInt()}%" else "Downloading…",
      style=MaterialTheme.typography.labelLarge,
      color=MaterialTheme.colorScheme.primary)
     UpdateStatus.READY->Button(onClick={u.install()}){
      Text("Install v${u.release?.version}")}
     else->FilledTonalButton(onClick={u.check(manual=true)}){
      Text("Check for updates")}}}
   if(u.status==UpdateStatus.DOWNLOADING&&u.progress>=0)
    LinearProgressIndicator(progress={u.progress},Modifier.fillMaxWidth())
   AnimatedVisibility(u.message.isNotEmpty()){
    Text(u.message,style=MaterialTheme.typography.bodySmall,
     color=if(u.status==UpdateStatus.ERROR)MaterialTheme.colorScheme.error
      else MaterialTheme.colorScheme.onSurfaceVariant)}}}}
