package com.jaber.netspeed
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import java.io.File
import java.net.*
object Tools{
 fun perApp(c:Context):List<Pair<String,Long>>{
  val nsm=c.getSystemService(NetworkStatsManager::class.java)
  val end=System.currentTimeMillis();val start=end-24*3600000
  val map=mutableMapOf<Int,Long>()
  for(type in listOf(ConnectivityManager.TYPE_WIFI,ConnectivityManager.TYPE_MOBILE)){
   runCatching{val q=nsm.querySummary(type,null,start,end)
    val b=android.app.usage.NetworkStats.Bucket()
    while(q.hasNextBucket()){q.getNextBucket(b)
     map[b.uid]=(map[b.uid]?:0)+b.rxBytes+b.txBytes};q.close()}}
  val pm=c.packageManager
  return map.entries.sortedByDescending{it.value}.take(8).map{(uid,bytes)->
   val name=runCatching{pm.getApplicationLabel(
    pm.getApplicationInfo(pm.getPackagesForUid(uid)?.first()?:"",0)).toString()}
    .getOrDefault("uid $uid")
   name to bytes}}
 fun ping(host:String="1.1.1.1"):String{
  val times=mutableListOf<Long>()
  repeat(4){val t=System.currentTimeMillis()
   val ok=runCatching{Socket().use{it.connect(InetSocketAddress(host,53),2000)};true}
    .getOrDefault(false)
   if(ok)times+=System.currentTimeMillis()-t}
  return if(times.isEmpty())"No reply from $host"
   else "$host  avg ${times.average().toInt()} ms  min ${times.min()}  max ${times.max()}  (${times.size}/4)"}
 fun ipInfo():String{
  val local=runCatching{NetworkInterface.getNetworkInterfaces().toList()
   .flatMap{it.inetAddresses.toList()}.filter{!it.isLoopbackAddress&&it is Inet4Address}
   .joinToString{it.hostAddress?:""}}.getOrDefault("")
  val pub=runCatching{URL("https://api.ipify.org").openStream()
   .bufferedReader().readText().trim()}.getOrDefault("unavailable")
  return "Local: ${local.ifEmpty{"—"}}\nPublic: $pub"}
 fun exportCsv(c:Context):File{
  val f=File(c.cacheDir,"netspeed-history.csv")
  val rows=History.read(c)
  f.writeText("hour_epoch,mobile_bytes,wifi_bytes,total_bytes\n"+
   rows.joinToString("\n"){"${it.hour*3600},${it.mobile},${it.wifi},${it.mobile+it.wifi}"})
  return f}
}
object Session{ // since service start, updated by SpeedService
 @Volatile var down=0L;@Volatile var up=0L;@Volatile var peak=0L
 @Volatile var started=0L
 fun reset(){down=0;up=0;peak=0;started=System.currentTimeMillis()}
}
