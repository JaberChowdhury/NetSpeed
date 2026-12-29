package com.jaber.netspeed
import android.content.Context
import java.io.File
data class Bucket(val hour:Long,val mobile:Long,val wifi:Long)
object History{
 private fun file(c:Context)=File(c.filesDir,"history.csv")
 @Synchronized fun record(c:Context,mobileDelta:Long,wifiDelta:Long){
  if(mobileDelta<=0&&wifiDelta<=0)return
  val hour=System.currentTimeMillis()/3600000
  val rows=read(c).toMutableList();val i=rows.indexOfLast{it.hour==hour}
  if(i>=0)rows[i]=Bucket(hour,rows[i].mobile+mobileDelta,rows[i].wifi+wifiDelta)
  else rows+=Bucket(hour,mobileDelta,wifiDelta)
  val cutoff=hour-24*30
  file(c).writeText(rows.filter{it.hour>=cutoff}
   .joinToString("\n"){"${it.hour},${it.mobile},${it.wifi}"})}
 fun read(c:Context):List<Bucket>{val f=file(c);if(!f.exists())return emptyList()
  return f.readLines().mapNotNull{val p=it.split(',');if(p.size==3)
   Bucket(p[0].toLong(),p[1].toLong(),p[2].toLong())else null}}
}
