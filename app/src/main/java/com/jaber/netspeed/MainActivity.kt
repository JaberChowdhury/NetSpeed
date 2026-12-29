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
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity:ComponentActivity(){
 override fun onCreate(b:Bundle?){super.onCreate(b)
  if(Build.VERSION.SDK_INT>=33)registerForActivityResult(
   ActivityResultContracts.RequestPermission()){}.launch(Manifest.permission.POST_NOTIFICATIONS)
  setContent{App()}}
}
@Composable fun App(){
 val ctx=LocalContext.current;val dark=isSystemInDarkTheme()
 var seed by remember{mutableLongStateOf(Prefs(ctx).seed)}
 val scheme=if(seed!=0L)SeedColor.scheme(Color(seed),dark)
  else if(Build.VERSION.SDK_INT>=31){
   if(dark)dynamicDarkColorScheme(ctx)else dynamicLightColorScheme(ctx)}
  else if(dark)darkColorScheme()else lightColorScheme()
 MaterialTheme(colorScheme=scheme){SettingsScreen{seed=it}}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun SettingsScreen(onSeed:(Long)->Unit){
 val ctx=LocalContext.current;val prefs=remember{Prefs(ctx)}
 var enabled by remember{mutableStateOf(prefs.enabled)}
 var icon by remember{mutableStateOf(prefs.iconSpeed)}
 var bits by remember{mutableStateOf(prefs.bits)}
 var format by remember{mutableStateOf(prefs.format)}
 var compact by remember{mutableStateOf(prefs.compact)}
 var dailyData by remember{mutableStateOf(prefs.dailyData)}
 var dailyWifi by remember{mutableStateOf(prefs.dailyWifi)}
 var downUp by remember{mutableStateOf(prefs.downUp)}
 var boot by remember{mutableStateOf(prefs.startBoot)}
 fun sync(){SpeedService.sync(ctx)}
 Scaffold(topBar={LargeTopAppBar(title={Text("NetSpeed Indicator")},
   colors=TopAppBarDefaults.largeTopAppBarColors(
    containerColor=MaterialTheme.colorScheme.surfaceContainer))}){pad->
  LazyColumn(Modifier.padding(pad).fillMaxSize(),
   contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   item{Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){
     SwitchRow("Enable indicator","Show NetSpeed indicator in the status bar",enabled){
      enabled=it;prefs.enabled=it;sync()}}}
   item{Section("Notification Settings")}
   item{ChoiceCard("Speed to show in indicator icon",icon,
     listOf(IconSpeed.TOTAL to "Total speed",IconSpeed.DOWN to "Download speed",
      IconSpeed.UP to "Upload speed")){icon=it;prefs.iconSpeed=it;sync()}}
   item{ChoiceCard("Notification format",format,
     listOf(NotifFormat.STACKED to "Stacked\n3.20\nkB/s",
      NotifFormat.INLINE to "Inline\n3.20 kB/s")){format=it;prefs.format=it;sync()}}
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
   item{Section("Usage History")}
   item{HistoryCard(bits)}
   item{Section("Theme Color")}
   item{SeedCard(prefs){onSeed(it)}}
   item{Section("Tools")}
   item{ToolsCard(prefs,bits)}
   item{Section("General Options")}
   item{Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column{
     SwitchRow("Start on boot",
      if(boot)"The indicator will be started on boot" else "The indicator will not be started on boot",boot){
      boot=it;prefs.startBoot=it}
     ListItem(headlineContent={Text("Disable battery optimisations")},
      supportingContent={Text("If the notification keeps disappearing, allow NetSpeed to run unrestricted")},
      modifier=Modifier.fillMaxWidth().selectable(false){ctx.startActivity(Intent(
       Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
       Uri.parse("package:${ctx.packageName}")))} )}}}}
  }}}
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
@Composable fun SeedCard(prefs:Prefs,onSeed:(Long)->Unit){
 var seed by remember{mutableLongStateOf(prefs.seed)}
 var hue by remember{mutableFloatStateOf(262f)}
 Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge){Column(Modifier.padding(16.dp)){
  Text("Seed color",style=MaterialTheme.typography.titleMedium)
  Text("Generate a full Material theme from one color, or use your wallpaper colors.",
   style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Spacer(Modifier.height(12.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   SeedColor.presets.take(5).forEach{c->
    Box(Modifier.size(40.dp).clip(CircleShape).background(c)
     .border(if(seed==c.value.toLong())3.dp else 0.dp,
      MaterialTheme.colorScheme.onSurface,CircleShape)
     .clickable{seed=c.value.toLong();prefs.seed=seed;onSeed(seed)})}}
  Spacer(Modifier.height(8.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   SeedColor.presets.drop(5).forEach{c->
    Box(Modifier.size(40.dp).clip(CircleShape).background(c)
     .clickable{seed=c.value.toLong();prefs.seed=seed;onSeed(seed)})}
   AssistChip(onClick={seed=0;prefs.seed=0;onSeed(0)},label={Text("Wallpaper")})}
  Spacer(Modifier.height(8.dp))
  Text("Custom hue  ${hue.toInt()}°",style=MaterialTheme.typography.labelMedium)
  Slider(hue,{hue=it;val c=Color.hsl(it,0.55f,0.45f);seed=c.value.toLong();prefs.seed=seed;onSeed(seed)},
   valueRange=0f..360f)
 }}}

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
