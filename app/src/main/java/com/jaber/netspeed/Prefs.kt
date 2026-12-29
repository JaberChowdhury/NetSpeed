package com.jaber.netspeed
import android.content.Context
enum class IconSpeed{TOTAL,DOWN,UP}
enum class NotifFormat{STACKED,INLINE}
enum class NotifPosition{TOP,NORMAL,LOW,BOTTOM}
class Prefs(c:Context){
 private val p=c.getSharedPreferences("netspeed",Context.MODE_PRIVATE)
 var enabled get()=p.getBoolean("enabled",true);set(v)=p.edit().putBoolean("enabled",v).apply()
 var iconSpeed get()=IconSpeed.valueOf(p.getString("icon","TOTAL")!!);set(v)=p.edit().putString("icon",v.name).apply()
 var bits get()=p.getBoolean("bits",false);set(v)=p.edit().putBoolean("bits",v).apply()
 var dailyData get()=p.getBoolean("dailyData",false);set(v)=p.edit().putBoolean("dailyData",v).apply()
 var dailyWifi get()=p.getBoolean("dailyWifi",false);set(v)=p.edit().putBoolean("dailyWifi",v).apply()
 var downUp get()=p.getBoolean("downUp",true);set(v)=p.edit().putBoolean("downUp",v).apply()
 var compact get()=p.getBoolean("compact",true);set(v)=p.edit().putBoolean("compact",v).apply()
 var format get()=NotifFormat.valueOf(p.getString("format","STACKED")!!);set(v)=p.edit().putString("format",v.name).apply()
 var position get()=NotifPosition.valueOf(p.getString("position","LOW")!!);set(v)=p.edit().putString("position",v.name).apply()
 var capGb get()=p.getFloat("capGb",0f);set(v)=p.edit().putFloat("capGb",v).apply()
 var capAlerted get()=p.getString("capAlerted","");set(v)=p.edit().putString("capAlerted",v).apply()
 // seed stored as unsigned ARGB. v0.1.0 stored Compose Color.value (packed,
 // ARGB in high 32 bits) which reconstructed as transparent black -> migrate.
 var seed get():Long{val r=p.getLong("seed",0)
   return if(r<0||r>0xFFFFFFFFL)(r ushr 32) and 0xFFFFFFFFL else r}
  set(v)=p.edit().putLong("seed",v and 0xFFFFFFFFL).apply()
 var themeMode get()=p.getString("themeMode","SYSTEM")!!;set(v)=p.edit().putString("themeMode",v).apply()
 var notifFont get()=p.getFloat("notifFont",1.35f);set(v)=p.edit().putFloat("notifFont",v).apply()
 var startBoot get()=p.getBoolean("boot",false);set(v)=p.edit().putBoolean("boot",v).apply()
 // daily baseline (TrafficStats is since-boot)
 fun daily(key:String,current:Long):Long{
  val today=java.time.LocalDate.now().toString()
  if(p.getString("$key-day","")!=today||current<p.getLong("$key-base",0))
   p.edit().putString("$key-day",today).putLong("$key-base",current).apply()
  return (current-p.getLong("$key-base",current)).coerceAtLeast(0)}
}
