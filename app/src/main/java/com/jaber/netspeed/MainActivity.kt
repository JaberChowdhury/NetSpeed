package com.jaber.netspeed
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.runtime.saveable.rememberSaveable
import android.net.TrafficStats
import android.os.SystemClock
import kotlinx.coroutines.delay

class MainActivity:ComponentActivity(){
 override fun onCreate(b:Bundle?){super.onCreate(b)
  if(Build.VERSION.SDK_INT>=33)registerForActivityResult(
   ActivityResultContracts.RequestPermission()){}.launch(Manifest.permission.POST_NOTIFICATIONS)
  SpeedService.sync(this)
  setContent{App()}}
}
@Composable fun App(){
 val ctx=LocalContext.current;val systemDark=isSystemInDarkTheme()
 var mode by remember{mutableStateOf(Prefs(ctx).themeMode)}
 val dark=when(mode){"LIGHT"->false;"DARK"->true;else->systemDark}
 var seed by remember{mutableLongStateOf(Prefs(ctx).seed)}
 val scheme=if(seed!=0L)SeedColor.scheme(Color(seed),dark)
  else if(Build.VERSION.SDK_INT>=31){
   if(dark)dynamicDarkColorScheme(ctx)else dynamicLightColorScheme(ctx)}
  else if(dark)darkColorScheme()else lightColorScheme()
 MaterialTheme(colorScheme=scheme){MainScreen({seed=it},mode){mode=it}}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun MainScreen(onSeed:(Long)->Unit,mode:String,onMode:(String)->Unit){
 val ctx=LocalContext.current;val prefs=remember{Prefs(ctx)}
 var enabled by remember{mutableStateOf(prefs.enabled)}
 var icon by remember{mutableStateOf(prefs.iconSpeed)}
 var bits by remember{mutableStateOf(prefs.bits)}
 var format by remember{mutableStateOf(prefs.format)}
 var position by remember{mutableStateOf(prefs.position)}
 var compact by remember{mutableStateOf(prefs.compact)}
 var dailyData by remember{mutableStateOf(prefs.dailyData)}
 var dailyWifi by remember{mutableStateOf(prefs.dailyWifi)}
 var downUp by remember{mutableStateOf(prefs.downUp)}
 var boot by remember{mutableStateOf(prefs.startBoot)}
 var showGrid by remember{mutableStateOf(false)}
 val updater=rememberUpdater()
 if(showGrid){UsageGridScreen(bits){showGrid=false};return}
 fun sync(){SpeedService.sync(ctx)}
 var tab by rememberSaveable{mutableIntStateOf(0)}
 Scaffold(floatingActionButton={UpdatePill(updater)},
  topBar={TopAppBar(title={Text(listOf("NetPulse","Usage","Settings")[tab])},
   colors=TopAppBarDefaults.topAppBarColors(
    containerColor=MaterialTheme.colorScheme.surfaceContainer))},
  bottomBar={NavigationBar{
   listOf(Triple("Home",NavIcons.Home,0),Triple("Usage",NavIcons.Chart,1),
    Triple("Settings",NavIcons.Sliders,2)).forEach{(label,icon,i)->
    NavigationBarItem(selected=tab==i,onClick={tab=i},
     icon={Icon(icon,label)},label={Text(label)})}}}){pad->
  AnimatedContent(tab,transitionSpec={
    (fadeIn(spring(stiffness=Spring.StiffnessMedium))+
     slideInHorizontally{it/6}) togetherWith fadeOut()},
   label="tab"){t->
  LazyColumn(Modifier.padding(pad).fillMaxSize(),
   contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   when(t){
   0->{
   item{LiveSpeedCard(bits)}
   item{Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){
     SwitchRow("Enable indicator","Show NetSpeed indicator in the status bar",enabled){
      enabled=it;prefs.enabled=it;sync()}}}
   item{HistoryCard(bits)}
   }
   1->{
   item{Section("Usage History")}
   item{HistoryCard(bits)}
   item{Section("Daily Usage")}
   item{UsageTableCard(bits)}
   item{Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){
     ListItem(headlineContent={Text("Usage grid")},
      supportingContent={Text("Big day-by-day grid — last 30 days and more")},
      trailingContent={Text("›",style=MaterialTheme.typography.headlineMedium)},
      modifier=Modifier.fillMaxWidth().selectable(false){showGrid=true})}}
   item{Section("Tools")}
   item{ToolsCard(prefs,bits)}
   }
   else->{
   item{Section("Notification Settings")}
   item{ChoiceCard("Speed to show in indicator icon",icon,
     listOf(IconSpeed.TOTAL to "Total speed",IconSpeed.DOWN to "Download speed",
      IconSpeed.UP to "Upload speed")){icon=it;prefs.iconSpeed=it;sync()}}
   item{ChoiceCard("Notification format",format,
     listOf(NotifFormat.STACKED to "Stacked\n3.20\nkB/s",
      NotifFormat.INLINE to "Inline\n3.20 kB/s")){format=it;prefs.format=it;sync()}}
   item{ChoiceCard("Notification position",position,
     listOf(NotifPosition.TOP to "Top — highest in the shade (may peek once)",
      NotifPosition.NORMAL to "Normal",
      NotifPosition.LOW to "Low — quiet, below normal notifications",
      NotifPosition.BOTTOM to "Bottom — minimised, collapsed at the end")){
      position=it;prefs.position=it;sync()}}
   item{FontCard(prefs){sync()}}
   item{ChoiceCard("Speed units",bits,
     listOf(false to "Bytes per second",true to "Bits per second")){
      bits=it;prefs.bits=it;sync()}}
   item{Section("Notification Layout")}
   item{Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column{
     SwitchRow("Compact notification","Single line layout",compact){
      compact=it;prefs.compact=it;sync()}
     SwitchRow("Download/Upload speed","Show down/up speeds in notification",downUp){
      downUp=it;prefs.downUp=it;sync()}
     SwitchRow("Daily data usage","Show daily mobile data usage in notification",dailyData){
      dailyData=it;prefs.dailyData=it;sync()}
     SwitchRow("Daily Wi-Fi usage","Show daily Wi-Fi usage in notification",dailyWifi){
      dailyWifi=it;prefs.dailyWifi=it;sync()}}}}
   item{Section("Theme Color")}
   item{SeedCard(prefs,mode,onMode){onSeed(it)}}
   item{Section("Updates")}
   item{UpdateCard(updater)}
   item{Section("General Options")}
   item{Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column{
     SwitchRow("Start on boot",
      if(boot)"The indicator will be started on boot" else "The indicator will not be started on boot",boot){
      boot=it;prefs.startBoot=it}
     ListItem(headlineContent={Text("Disable battery optimisations")},
      supportingContent={Text("If the notification keeps disappearing, allow NetSpeed to run unrestricted")},
      modifier=Modifier.fillMaxWidth().selectable(false){ctx.startActivity(Intent(
       Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
       Uri.parse("package:${ctx.packageName}")))} )}}}
   }
   }
  }}}}
object NavIcons{
 private fun icon(block:ImageVector.Builder.()->Unit)=
  ImageVector.Builder("i",24.dp,24.dp,24f,24f).apply(block).build()
 val Home=icon{path(fill=androidx.compose.ui.graphics.SolidColor(Color.Black)){
  moveTo(12f,3f);lineTo(21f,11f);lineTo(19f,11f);lineTo(19f,21f);lineTo(14f,21f)
  lineTo(14f,15f);lineTo(10f,15f);lineTo(10f,21f);lineTo(5f,21f);lineTo(5f,11f)
  lineTo(3f,11f);close()}}
 val Chart=icon{path(fill=androidx.compose.ui.graphics.SolidColor(Color.Black)){
  moveTo(4f,20f);lineTo(4f,12f);lineTo(8f,12f);lineTo(8f,20f);close()
  moveTo(10f,20f);lineTo(10f,5f);lineTo(14f,5f);lineTo(14f,20f);close()
  moveTo(16f,20f);lineTo(16f,9f);lineTo(20f,9f);lineTo(20f,20f);close()}}
 val Sliders=icon{path(fill=androidx.compose.ui.graphics.SolidColor(Color.Black)){
  moveTo(3f,6f);lineTo(14f,6f);lineTo(14f,8f);lineTo(3f,8f);close()
  moveTo(18f,6f);lineTo(21f,6f);lineTo(21f,8f);lineTo(18f,8f);close()
  moveTo(3f,11f);lineTo(7f,11f);lineTo(7f,13f);lineTo(3f,13f);close()
  moveTo(11f,11f);lineTo(21f,11f);lineTo(21f,13f);lineTo(11f,13f);close()
  moveTo(3f,16f);lineTo(15f,16f);lineTo(15f,18f);lineTo(3f,18f);close()
  moveTo(19f,16f);lineTo(21f,16f);lineTo(21f,18f);lineTo(19f,18f);close()}}}
@Composable fun LiveSpeedCard(bits:Boolean){
 var down by remember{mutableLongStateOf(0L)}
 var up by remember{mutableLongStateOf(0L)}
 LaunchedEffect(Unit){
  var pRx=TrafficStats.getTotalRxBytes();var pTx=TrafficStats.getTotalTxBytes()
  var pT=SystemClock.elapsedRealtime()
  while(true){delay(1000)
   val rx=TrafficStats.getTotalRxBytes();val tx=TrafficStats.getTotalTxBytes()
   val now=SystemClock.elapsedRealtime();val ms=maxOf(now-pT,1)
   down=RustCore.speedBps(pRx,rx,ms);up=RustCore.speedBps(pTx,tx,ms)
   pRx=rx;pTx=tx;pT=now}}
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge,
  colors=CardDefaults.cardColors(
   containerColor=MaterialTheme.colorScheme.primaryContainer)){
  Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
   Text("Current speed",style=MaterialTheme.typography.labelLarge,
    color=MaterialTheme.colorScheme.onPrimaryContainer)
   AnimatedContent(RustCore.formatSpeed(down+up,bits,false),label="speed"){
    Text(it,style=MaterialTheme.typography.displayMedium,
     color=MaterialTheme.colorScheme.onPrimaryContainer)}
   Text("↓ ${RustCore.formatSpeed(down,bits,false)}    ↑ ${RustCore.formatSpeed(up,bits,false)}",
    style=MaterialTheme.typography.titleMedium,
    color=MaterialTheme.colorScheme.onPrimaryContainer)
   Text("Session  ↓ ${RustCore.formatUsage(Session.down,bits)}  ↑ ${RustCore.formatUsage(Session.up,bits)}" +
    "  ·  peak ${RustCore.formatSpeed(Session.peak,bits,false)}",
    style=MaterialTheme.typography.bodySmall,
    color=MaterialTheme.colorScheme.onPrimaryContainer)}}}
@Composable fun Section(t:String){Text(t,style=MaterialTheme.typography.titleSmall,
 color=MaterialTheme.colorScheme.primary,modifier=Modifier.padding(start=8.dp,top=8.dp))}
@Composable fun SwitchRow(title:String,sub:String,value:Boolean,onChange:(Boolean)->Unit){
 ListItem(headlineContent={Text(title)},
  supportingContent={AnimatedContent(sub,transitionSpec={
    fadeIn(spring(stiffness=Spring.StiffnessMedium)) togetherWith fadeOut()},
   label="sub"){Text(it)}},
  trailingContent={Switch(checked=value,onCheckedChange=onChange)},
  modifier=Modifier.fillMaxWidth().selectable(value){onChange(!value)})}
@Composable fun <T> ChoiceCard(title:String,value:T,options:List<Pair<T,String>>,onPick:(T)->Unit){
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column(Modifier.padding(8.dp)){
  Text(title,style=MaterialTheme.typography.titleMedium,modifier=Modifier.padding(8.dp))
  options.forEach{(v,label)->
   Row(Modifier.fillMaxWidth().selectable(v==value){onPick(v)}.padding(8.dp),
    verticalAlignment=Alignment.CenterVertically){
    RadioButton(v==value,{onPick(v)})
    Spacer(Modifier.width(8.dp));Text(label)}}}}}

@Composable fun FontCard(prefs:Prefs,onDone:()->Unit){
 var scale by remember{mutableFloatStateOf(prefs.notifFont)}
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column(Modifier.padding(16.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
   verticalAlignment=Alignment.CenterVertically){
   Text("Notification font size",style=MaterialTheme.typography.titleMedium)
   Text("${(scale*100).toInt()}%",style=MaterialTheme.typography.labelLarge,
    color=MaterialTheme.colorScheme.primary)}
  Spacer(Modifier.height(8.dp))
  // live preview at the chosen size (status-bar stacked + shade line)
  Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
    .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(12.dp),
   horizontalAlignment=Alignment.CenterHorizontally){
   Text("3.20",fontSize=(22*scale).sp,lineHeight=(24*scale).sp,
    style=MaterialTheme.typography.titleLarge)
   Text("kB/s",fontSize=(15*scale).sp,lineHeight=(17*scale).sp,
    style=MaterialTheme.typography.bodyLarge)
   Text("↓ 3.20 kB/s   ↑ 1.10 kB/s",fontSize=(13*scale).sp,
    color=MaterialTheme.colorScheme.onSurfaceVariant)}
  Slider(scale,{scale=it;prefs.notifFont=it},valueRange=0.8f..2.0f,steps=11,
   onValueChangeFinished=onDone)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
   Text("80%",style=MaterialTheme.typography.labelSmall)
   Text("200%",style=MaterialTheme.typography.labelSmall)}}}}
@Composable fun HistoryCard(bits:Boolean){
 val ctx=LocalContext.current;val rows=remember{History.read(ctx)}
 val nowH=System.currentTimeMillis()/3600000
 val last24=(0..23).map{h->rows.filter{it.hour==nowH-23+h}.sumOf{it.mobile+it.wifi}}
 val today=rows.filter{it.hour>nowH-24}.sumOf{it.mobile+it.wifi}
 val week=rows.filter{it.hour>nowH-24*7}.sumOf{it.mobile+it.wifi}
 val primary=MaterialTheme.colorScheme.primary
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column(Modifier.padding(16.dp)){
  Text("Last 24 hours",style=MaterialTheme.typography.titleMedium)
  val maxV=(last24.maxOrNull()?:0).coerceAtLeast(1)
  val anim by animateFloatAsState(1f,spring(stiffness=Spring.StiffnessLow),label="chart")
  Canvas(Modifier.fillMaxWidth().height(96.dp).padding(top=12.dp)){
   val bw=size.width/24
   last24.forEachIndexed{i,v->val h=(v.toFloat()/maxV)*size.height*anim
    drawRoundRect(primary,topLeft=Offset(i*bw+2,size.height-h),
     size=androidx.compose.ui.geometry.Size(bw-4,h.coerceAtLeast(2f)),
     cornerRadius=androidx.compose.ui.geometry.CornerRadius(4f,4f))}}
  Spacer(Modifier.height(8.dp))
  Text("24h  ${RustCore.formatUsage(today,bits)}    7 days  ${RustCore.formatUsage(week,bits)}",
   style=MaterialTheme.typography.bodyMedium)
  if(rows.isEmpty())Text("History builds up while the indicator runs.",
   style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
 }}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun SeedCard(prefs:Prefs,mode:String,onMode:(String)->Unit,onSeed:(Long)->Unit){
 var seed by remember{mutableLongStateOf(prefs.seed)}
 var hue by remember{mutableFloatStateOf(
   if(prefs.seed!=0L){val a=Color(prefs.seed);val mx=maxOf(a.red,a.green,a.blue)
    val mn=minOf(a.red,a.green,a.blue);val d=mx-mn
    if(d==0f)262f else {val h=60*when(mx){a.red->((a.green-a.blue)/d)%6
     a.green->(a.blue-a.red)/d+2;else->(a.red-a.green)/d+4};(h+360)%360}} else 262f)}
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column(Modifier.padding(16.dp)){
  Text("Seed color",style=MaterialTheme.typography.titleMedium)
  Text("Generate a full Material theme from one color, or use your wallpaper colors.",
   style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Spacer(Modifier.height(12.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   listOf("SYSTEM" to "System","LIGHT" to "Light","DARK" to "Dark").forEach{(m,label)->
    FilterChip(selected=mode==m,onClick={prefs.themeMode=m;onMode(m)},label={Text(label)})}}
  Spacer(Modifier.height(12.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   SeedColor.presets.take(5).forEach{c->
    Box(Modifier.size(40.dp).clip(CircleShape).background(c)
     .border(if(seed==(c.toArgb().toLong() and 0xFFFFFFFFL))3.dp else 0.dp,
      MaterialTheme.colorScheme.onSurface,CircleShape)
     .clickable{seed=c.toArgb().toLong() and 0xFFFFFFFFL;prefs.seed=seed;onSeed(seed)})}}
  Spacer(Modifier.height(8.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   SeedColor.presets.drop(5).forEach{c->
    Box(Modifier.size(40.dp).clip(CircleShape).background(c)
     .border(if(seed==(c.toArgb().toLong() and 0xFFFFFFFFL))3.dp else 0.dp,
      MaterialTheme.colorScheme.onSurface,CircleShape)
     .clickable{seed=c.toArgb().toLong() and 0xFFFFFFFFL;prefs.seed=seed;onSeed(seed)})}
   AssistChip(onClick={seed=0;prefs.seed=0;onSeed(0)},label={Text("Wallpaper")})}
  Spacer(Modifier.height(8.dp))
  Text("Custom hue  ${hue.toInt()}°",style=MaterialTheme.typography.labelMedium)
  // rainbow track preview + live scheme swatches so rotation is visible instantly
  Box(Modifier.fillMaxWidth().height(14.dp).clip(MaterialTheme.shapes.small).background(
   androidx.compose.ui.graphics.Brush.horizontalGradient(
    (0..12).map{Color.hsl(it*30f,0.65f,0.5f)})))
  Slider(hue,{hue=it;val c=Color.hsl(it,0.65f,0.45f)
    seed=c.toArgb().toLong() and 0xFFFFFFFFL;onSeed(seed)},
   valueRange=0f..360f,onValueChangeFinished={prefs.seed=seed})
  Row(Modifier.fillMaxWidth().height(36.dp).clip(MaterialTheme.shapes.small)){
   listOf(MaterialTheme.colorScheme.primary,MaterialTheme.colorScheme.secondary,
    MaterialTheme.colorScheme.tertiary,MaterialTheme.colorScheme.primaryContainer,
    MaterialTheme.colorScheme.surfaceContainerHigh).forEach{c->
    Box(Modifier.weight(1f).fillMaxHeight().background(c))}}
 }}}

@Composable fun DailyUsageCard(bits:Boolean){
 val ctx=LocalContext.current
 var access by remember{mutableStateOf(Tools.hasUsageAccess(ctx))}
 var rows by remember{mutableStateOf<List<Tools.DayUsage>>(emptyList())}
 var loading by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 fun load(){loading=true;scope.launch(kotlinx.coroutines.Dispatchers.IO){
  val r=if(Tools.hasUsageAccess(ctx))Tools.dailyUsage(ctx) else emptyList()
  kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main){
   rows=r;access=Tools.hasUsageAccess(ctx);loading=false}}}
 LaunchedEffect(Unit){load()}
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column(Modifier.padding(16.dp),
  verticalArrangement=Arrangement.spacedBy(8.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
   verticalAlignment=Alignment.CenterVertically){
   Text("Wi-Fi / mobile per day",style=MaterialTheme.typography.titleMedium)
   TextButton(onClick={load()},enabled=!loading){Text(if(loading)"Loading…" else "Refresh")}}
  if(!access){
   Text("Needs usage access to read accurate system totals.",
    style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   Button(onClick={runCatching{ctx.startActivity(Intent(
     Settings.ACTION_USAGE_ACCESS_SETTINGS,Uri.parse("package:${ctx.packageName}")))}
     .onFailure{ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}}){
    Text("Grant usage access")}}
  else if(rows.isEmpty()&&!loading)Text("No usage recorded yet.",
   style=MaterialTheme.typography.bodySmall)
  val maxV=(rows.maxOfOrNull{it.wifi+it.mobile}?:0).coerceAtLeast(1)
  rows.forEach{r->
   Column{
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
     Text(r.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")),
      style=MaterialTheme.typography.bodyMedium)
     Text(RustCore.formatUsage(r.wifi+r.mobile,bits),
      style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.primary)}
    Row(Modifier.fillMaxWidth().height(8.dp).clip(MaterialTheme.shapes.small)
      .background(MaterialTheme.colorScheme.surfaceContainerHigh)){
     if(r.wifi>0)Box(Modifier.fillMaxHeight()
      .weight((r.wifi.toFloat()/maxV).coerceAtLeast(0.01f))
      .background(MaterialTheme.colorScheme.primary))
     if(r.mobile>0)Box(Modifier.fillMaxHeight()
      .weight((r.mobile.toFloat()/maxV).coerceAtLeast(0.01f))
      .background(MaterialTheme.colorScheme.tertiary))
     Box(Modifier.weight((1f-(r.wifi+r.mobile).toFloat()/maxV).coerceAtLeast(0.01f)))}
    Text("Wi-Fi ${RustCore.formatUsage(r.wifi,bits)}   Mobile ${RustCore.formatUsage(r.mobile,bits)}",
     style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}}}

@Composable fun UsageTableCard(bits:Boolean){
 val ctx=LocalContext.current
 var access by remember{mutableStateOf(Tools.hasUsageAccess(ctx))}
 var rows by remember{mutableStateOf<List<Tools.DayUsage>>(emptyList())}
 var loading by remember{mutableStateOf(true)}
 var range by remember{mutableIntStateOf(30)}
 val scope=rememberCoroutineScope()
 fun load(){loading=true;scope.launch(kotlinx.coroutines.Dispatchers.IO){
  val r=if(Tools.hasUsageAccess(ctx))Tools.dailyUsage(ctx,30) else emptyList()
  kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main){
   rows=r;access=Tools.hasUsageAccess(ctx);loading=false}}}
 LaunchedEffect(Unit){load()}
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
    verticalAlignment=Alignment.CenterVertically){
    Text("Data usage",style=MaterialTheme.typography.titleMedium)
    TextButton(onClick={load()},enabled=!loading){Text("Refresh")}}
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    listOf(7,30).forEach{d->FilterChip(selected=range==d,onClick={range=d},
     label={Text("Last $d days")})}}
   if(loading){
    val pulse=rememberInfiniteTransition(label="skeleton")
    val alpha by pulse.animateFloat(0.35f,0.8f,infiniteRepeatable(
     tween(700),RepeatMode.Reverse),label="alpha")
    repeat(6){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
     listOf(0.28f,0.22f,0.22f,0.22f).forEach{w->
      Box(Modifier.weight(w).height(18.dp).clip(MaterialTheme.shapes.small)
       .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha=alpha)))}}}}
   else if(!access){
    Text("Needs usage access to read accurate system totals.",
     style=MaterialTheme.typography.bodySmall,
     color=MaterialTheme.colorScheme.onSurfaceVariant)
    Button(onClick={runCatching{ctx.startActivity(Intent(
      Settings.ACTION_USAGE_ACCESS_SETTINGS,Uri.parse("package:${ctx.packageName}")))}
      .onFailure{ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}}){
     Text("Grant usage access")}}
   else{
    val shown=rows.take(range)
    val totW=shown.sumOf{it.wifi};val totM=shown.sumOf{it.mobile}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
     listOf("Wi-Fi" to totW,"Mobile" to totM,"Total" to totW+totM).forEach{(label,v)->
      Column(Modifier.weight(1f).clip(MaterialTheme.shapes.large)
        .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(12.dp)){
       Text(label,style=MaterialTheme.typography.labelMedium,
        color=MaterialTheme.colorScheme.onSurfaceVariant)
       Text(RustCore.formatUsage(v,bits),style=MaterialTheme.typography.titleMedium,
        color=MaterialTheme.colorScheme.primary,maxLines=1)}}}
    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp)){
     listOf("Date" to 0.30f,"Wi-Fi" to 0.23f,"Mobile" to 0.23f,"Total" to 0.24f)
      .forEach{(label,w)->Text(label,Modifier.weight(w),
       style=MaterialTheme.typography.labelMedium,
       color=MaterialTheme.colorScheme.onSurfaceVariant)}}
    HorizontalDivider()
    shown.forEachIndexed{i,r->
     Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
       .background(if(i%2==0)MaterialTheme.colorScheme.surfaceContainerLow
        else Color.Transparent).padding(horizontal=8.dp,vertical=7.dp),
      verticalAlignment=Alignment.CenterVertically){
      Text(r.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")),
       Modifier.weight(0.30f),style=MaterialTheme.typography.bodyMedium,maxLines=1)
      Text(RustCore.formatUsage(r.wifi,bits),Modifier.weight(0.23f),
       style=MaterialTheme.typography.bodyMedium,maxLines=1)
      Text(RustCore.formatUsage(r.mobile,bits),Modifier.weight(0.23f),
       style=MaterialTheme.typography.bodyMedium,maxLines=1)
      Text(RustCore.formatUsage(r.wifi+r.mobile,bits),Modifier.weight(0.24f),
       style=MaterialTheme.typography.bodyMedium,maxLines=1,
       color=MaterialTheme.colorScheme.primary)}}
    if(shown.isEmpty())Text("No usage recorded yet.",
     style=MaterialTheme.typography.bodySmall)}}}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun UsageGridScreen(bits:Boolean,onBack:()->Unit){
 val ctx=LocalContext.current
 var days by remember{mutableIntStateOf(30)}
 var rows by remember{mutableStateOf<List<Tools.DayUsage>>(emptyList())}
 var selected by remember{mutableStateOf<Tools.DayUsage?>(null)}
 var access by remember{mutableStateOf(Tools.hasUsageAccess(ctx))}
 var loading by remember{mutableStateOf(true)}
 BackHandler{onBack()}
 LaunchedEffect(days){loading=true
  rows=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){
   if(Tools.hasUsageAccess(ctx))Tools.dailyUsage(ctx,days).reversed() else emptyList()}
  access=Tools.hasUsageAccess(ctx);selected=rows.lastOrNull();loading=false}
 Scaffold(topBar={TopAppBar(title={Text("Usage — last $days days")},
   navigationIcon={IconButton(onClick=onBack){Text("‹",
    style=MaterialTheme.typography.headlineLarge)}},
   colors=TopAppBarDefaults.topAppBarColors(
    containerColor=MaterialTheme.colorScheme.surfaceContainer))}){pad->
  Column(Modifier.padding(pad).fillMaxSize().padding(horizontal=16.dp)){
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    listOf(30,60,90).forEach{d->FilterChip(selected=days==d,
     onClick={days=d},label={Text("$d days")})}}
   Spacer(Modifier.height(12.dp))
   if(!access){
    Text("Needs usage access to read accurate system totals.")
    Spacer(Modifier.height(8.dp))
    Button(onClick={runCatching{ctx.startActivity(Intent(
      Settings.ACTION_USAGE_ACCESS_SETTINGS,Uri.parse("package:${ctx.packageName}")))}
      .onFailure{ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}}){
     Text("Grant usage access")}}
   else if(loading)Text("Loading…")
   else{
    val totW=rows.sumOf{it.wifi};val totM=rows.sumOf{it.mobile}
    val maxDay=rows.maxByOrNull{it.wifi+it.mobile}
    Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){
     Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
      Text("Total ${RustCore.formatUsage(totW+totM,bits)}",
       style=MaterialTheme.typography.headlineSmall,color=MaterialTheme.colorScheme.primary)
      Text("Wi-Fi ${RustCore.formatUsage(totW,bits)}   Mobile ${RustCore.formatUsage(totM,bits)}")
      Text("Daily average ${RustCore.formatUsage((totW+totM)/maxOf(days,1),bits)}" +
       (maxDay?.let{"   Busiest ${it.date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))} ${RustCore.formatUsage(it.wifi+it.mobile,bits)}"}?:""),
       style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
      selected?.let{r->Text("${r.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM yyyy"))}: " +
       "Wi-Fi ${RustCore.formatUsage(r.wifi,bits)} · Mobile ${RustCore.formatUsage(r.mobile,bits)} · " +
       "Total ${RustCore.formatUsage(r.wifi+r.mobile,bits)}",
       style=MaterialTheme.typography.bodyMedium)}}}
    Spacer(Modifier.height(12.dp))
    val maxV=(rows.maxOfOrNull{it.wifi+it.mobile}?:0).coerceAtLeast(1)
    val today=java.time.LocalDate.now()
    LazyVerticalGrid(columns=GridCells.Fixed(5),
     horizontalArrangement=Arrangement.spacedBy(8.dp),
     verticalArrangement=Arrangement.spacedBy(8.dp),
     contentPadding=PaddingValues(bottom=16.dp)){
     items(rows){r->
      val frac=(r.wifi+r.mobile).toFloat()/maxV
      val bg=MaterialTheme.colorScheme.primary.copy(alpha=0.08f+0.55f*frac)
      Column(Modifier.aspectRatio(0.82f).clip(MaterialTheme.shapes.large).background(bg)
        .border(if(r.date==today)2.dp else if(selected==r)2.dp else 0.dp,
         if(r.date==today)MaterialTheme.colorScheme.primary
         else MaterialTheme.colorScheme.onSurface,MaterialTheme.shapes.large)
        .clickable{selected=r}.padding(6.dp),
       verticalArrangement=Arrangement.SpaceBetween){
       Text("${r.date.dayOfMonth}",style=MaterialTheme.typography.titleMedium)
       Column{
        Text(RustCore.formatUsage(r.wifi+r.mobile,bits),
         style=MaterialTheme.typography.labelMedium,maxLines=1)
        Text(r.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE")),
         style=MaterialTheme.typography.labelSmall,
         color=MaterialTheme.colorScheme.onSurfaceVariant)}}}}}}}}
@Composable fun ToolsCard(prefs:Prefs,bits:Boolean){
 val ctx=LocalContext.current
 var output by remember{mutableStateOf("")}
 var cap by remember{mutableStateOf(if(prefs.capGb>0)prefs.capGb.toString() else "")}
 val scope=rememberCoroutineScope()
 fun run(block:()->String){scope.launch(kotlinx.coroutines.Dispatchers.IO){
  val r=runCatching{block()}.getOrElse{it.message?:"Failed"}
  kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main){output=r}}}
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column(Modifier.padding(16.dp),
  verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text("Session",style=MaterialTheme.typography.titleMedium)
  Text("↓ ${RustCore.formatUsage(Session.down,bits)}   ↑ ${RustCore.formatUsage(Session.up,bits)}   " +
   "peak ${RustCore.formatSpeed(Session.peak,bits,false)}",
   style=MaterialTheme.typography.bodyMedium)
  OutlinedTextField(cap,{cap=it;prefs.capGb=it.toFloatOrNull()?:0f},
   label={Text("Monthly data cap (GB, 0 = off)")},singleLine=true,
   modifier=Modifier.fillMaxWidth())
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   FilledTonalButton(onClick={run{Tools.ping()}}){Text("Ping")}
   FilledTonalButton(onClick={run{Tools.ipInfo()}}){Text("IP info")}
   FilledTonalButton(onClick={run{
     val apps=Tools.perApp(ctx)
     if(apps.isEmpty())"Grant usage access in Settings → Special app access → Usage access"
     else apps.joinToString("\n"){"${it.first}: ${RustCore.formatUsage(it.second,bits)}"}}}
    ){Text("Per-app (24h)")}}
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   FilledTonalButton(onClick={
     val f=Tools.exportCsv(ctx)
     val uri=androidx.core.content.FileProvider.getUriForFile(ctx,"com.jaber.netspeed.files",f)
     ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{
      type="text/csv";putExtra(Intent.EXTRA_STREAM,uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Export history"))}
    ){Text("Export CSV")}
   FilledTonalButton(onClick={ctx.startActivity(
     Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}){Text("Usage access")}}
  AnimatedVisibility(output.isNotEmpty()){
   Text(output,style=MaterialTheme.typography.bodyMedium)}}
 }}
