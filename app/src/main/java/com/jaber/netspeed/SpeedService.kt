package com.jaber.netspeed
import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.Icon
import android.net.TrafficStats
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import java.io.File
import android.widget.RemoteViews
import android.util.TypedValue
import android.content.res.Configuration

class SpeedService:Service(){
 private val h=Handler(Looper.getMainLooper());private lateinit var prefs:Prefs
 private var pRx=0L;private var pTx=0L;private var pT=0L;private var pMob=-1L;private var pWifi=-1L
 override fun onBind(i:Intent?)=null
 override fun onCreate(){super.onCreate();prefs=Prefs(this)
  channel()
  Session.reset();startForeground(1,build(0,0));tick()}
 override fun onStartCommand(i:Intent?,f:Int,id:Int)=START_STICKY
 override fun onDestroy(){h.removeCallbacksAndMessages(null);super.onDestroy()}
 // Android orders the shade by channel importance; importance is immutable
 // per channel, so each position gets its own channel id.
 private fun channel():String{
  val(pos,imp)=when(prefs.position){
   NotifPosition.TOP->"top" to NotificationManager.IMPORTANCE_HIGH
   NotifPosition.NORMAL->"normal" to NotificationManager.IMPORTANCE_DEFAULT
   NotifPosition.LOW->"low" to NotificationManager.IMPORTANCE_LOW
   NotifPosition.BOTTOM->"bottom" to NotificationManager.IMPORTANCE_MIN}
  val id="speed-$pos"
  getSystemService(NotificationManager::class.java).createNotificationChannel(
   NotificationChannel(id,"NetSpeed (${pos})",imp).apply{setShowBadge(false)
    if(imp>=NotificationManager.IMPORTANCE_DEFAULT){enableVibration(false);setSound(null,null)}})
  return id}
 private fun wifi():Pair<Long,Long>{ // rx,tx summed over wlan interfaces
  var rx=0L;var tx=0L;runCatching{File("/proc/net/dev").forEachLine{l->
   val t=l.trim();if(t.startsWith("wlan")){val p=t.substringAfter(':').trim().split(Regex("\\s+"))
    rx+=p[0].toLong();tx+=p[8].toLong()}}};return rx to tx}
 private fun tick(){h.postDelayed({
   val rx=TrafficStats.getTotalRxBytes();val tx=TrafficStats.getTotalTxBytes();val now=SystemClock.elapsedRealtime()
   if(pT>0){val ms=now-pT
    val d=RustCore.speedBps(pRx,rx,ms);val u=RustCore.speedBps(pTx,tx,ms)
    Session.down+=(rx-pRx).coerceAtLeast(0);Session.up+=(tx-pTx).coerceAtLeast(0)
    Session.peak=maxOf(Session.peak,d+u);checkCap()
    getSystemService(NotificationManager::class.java).notify(1,build(d,u))}
   if(pT>0&&pMob>=0){val(wr,wt)=wifi();val mob=TrafficStats.getMobileRxBytes()+TrafficStats.getMobileTxBytes()
    History.record(this,(mob-pMob).coerceAtLeast(0),(wr+wt-pWifi).coerceAtLeast(0));pMob=mob;pWifi=wr+wt}
   if(pMob<0){val(wr,wt)=wifi();pMob=TrafficStats.getMobileRxBytes()+TrafficStats.getMobileTxBytes();pWifi=wr+wt}
   pRx=rx;pTx=tx;pT=now;tick()},1000)}
 private fun checkCap(){
  val cap=prefs.capGb;if(cap<=0f)return
  val month=java.time.YearMonth.now().toString()
  if(prefs.capAlerted==month)return
  val used=History.read(this).filter{
   java.time.Instant.ofEpochSecond(it.hour*3600).atZone(java.time.ZoneId.systemDefault())
    .let{z->z.year==java.time.LocalDate.now().year&&z.monthValue==java.time.LocalDate.now().monthValue}}
   .sumOf{it.mobile+it.wifi}
  if(used>=cap*1024*1024*1024){prefs.capAlerted=month
   getSystemService(NotificationManager::class.java).notify(2,
    NotificationCompat.Builder(this,channel()).setSmallIcon(android.R.drawable.stat_sys_warning)
     .setContentTitle("Data cap reached")
     .setContentText("Used ${RustCore.formatUsage(used,prefs.bits)} of $cap GB this month")
     .setAutoCancel(true).build())}}
 // Status-bar slot is a fixed square (~24dp, same height as the clock):
 // Android scales the whole bitmap into it, so a wider bitmap cannot widen
 // the slot. The only lever is filling the square edge-to-edge with as few
 // characters as possible. Slider maps to fill: default 135% is already
 // near full-bleed, 80% leaves margin, 200% bleeds to the edges.
 private fun iconBitmap(text:String):IconCompat{
  val scale=prefs.notifFont.coerceIn(0.8f,2.0f)
  val fill=if(scale<=1.35f)0.78f+0.19f*(scale-0.8f)/0.55f
   else 0.97f+0.03f*(scale-1.35f)/0.65f
  val size=144f
  val bmp=Bitmap.createBitmap(144,144,Bitmap.Config.ARGB_8888)
  val cv=Canvas(bmp);val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.WHITE
   textAlign=Paint.Align.CENTER;textSize=100f
   typeface=Typeface.create("sans-serif-condensed",Typeface.BOLD)
   style=Paint.Style.FILL_AND_STROKE;strokeWidth=3f}
  fun draw(t:String,top:Float,height:Float){
   val bounds=Rect();paint.getTextBounds(t,0,t.length,bounds)
   // measureText = advance width; bounds.width() ignores side bearings and
   // clipped the leading digit ("0.81" showed as ".81")
   var sx=size*fill/maxOf(paint.measureText(t),1f)
   var sy=height*fill/maxOf(bounds.height(),1)
   // Cap anisotropy: stretching each axis independently squashed the unit
   // line into thin wide glyphs (stacked view only half worked). Allow at
   // most 25% stretch either way; the rest is honest fit.
   if(sx>sy*1.25f)sx=sy*1.25f
   if(sy>sx*1.25f)sy=sx*1.25f
   cv.save();cv.translate(size/2f,top+height/2f);cv.scale(sx,sy)
   cv.drawText(t,0f,-bounds.exactCenterY(),paint);cv.restore()}
  if(text.contains('\n')){val(value,unit)=text.split('\n')
   // Equal halves like the original: value and unit same visual weight.
   // 62/38 made the unit unreadably small next to the clock.
   draw(if(value.contains('.'))value.trimEnd('0').removeSuffix(".") else value,0f,size/2f)
   draw(unit,size/2f,size/2f)
  }else draw(text.replace(" ",""),0f,size)
  return IconCompat.createWithBitmap(bmp)}
 private fun remote(title:String,body:String):RemoteViews{
  val scale=prefs.notifFont.coerceIn(0.8f,2.0f)
  val night=(resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES
  val rv=RemoteViews(packageName,R.layout.notif)
  rv.setTextViewText(R.id.notif_title,title);rv.setTextViewText(R.id.notif_text,body)
  rv.setTextViewTextSize(R.id.notif_title,TypedValue.COMPLEX_UNIT_SP,17f*scale)
  rv.setTextViewTextSize(R.id.notif_text,TypedValue.COMPLEX_UNIT_SP,15f*scale)
  rv.setTextColor(R.id.notif_title,if(night)Color.WHITE else Color.BLACK)
  rv.setTextColor(R.id.notif_text,if(night)0xFFCCCCCC.toInt() else 0xFF444444.toInt())
  return rv}
 private fun build(down:Long,up:Long):Notification{
  val stacked=prefs.format==NotifFormat.STACKED
  val iconBps=when(prefs.iconSpeed){IconSpeed.TOTAL->down+up;IconSpeed.DOWN->down;IconSpeed.UP->up}
  val iconText=RustCore.formatSpeed(iconBps,prefs.bits,stacked)
  val lines=mutableListOf<String>()
  if(prefs.downUp)lines+="↓ ${RustCore.formatSpeed(down,prefs.bits,false)}   ↑ ${RustCore.formatSpeed(up,prefs.bits,false)}"
  if(prefs.dailyData)lines+="Daily data: ${RustCore.formatUsage(prefs.daily("mobile",TrafficStats.getMobileRxBytes()+TrafficStats.getMobileTxBytes()),prefs.bits)}"
  if(prefs.dailyWifi){val(wr,wt)=wifi();lines+="Daily Wi-Fi: ${RustCore.formatUsage(prefs.daily("wifi",wr+wt),prefs.bits)}"}
  val title=if(stacked)iconText.replace('\n',' ') else iconText
  val b=NotificationCompat.Builder(this,channel())
   .setSmallIcon(iconBitmap(iconText)).setContentTitle(title)
   .setContentText(lines.firstOrNull()?:"NetSpeed Indicator")
   .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
   .setPriority(when(prefs.position){NotifPosition.TOP->NotificationCompat.PRIORITY_HIGH
     NotifPosition.NORMAL->NotificationCompat.PRIORITY_DEFAULT
     NotifPosition.LOW->NotificationCompat.PRIORITY_LOW
     else->NotificationCompat.PRIORITY_MIN})
   .setContentIntent(PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE))
  b.setCustomContentView(remote(title,lines.firstOrNull()?:"NetSpeed Indicator"))
   .setStyle(NotificationCompat.DecoratedCustomViewStyle())
  if(lines.size>1)b.setCustomBigContentView(remote(title,lines.joinToString("\n")))
  return b.build()}
 companion object{
  fun sync(c:Context){val i=Intent(c,SpeedService::class.java)
   if(Prefs(c).enabled)c.startForegroundService(i) else c.stopService(i)}}}
class BootReceiver:BroadcastReceiver(){
 override fun onReceive(c:Context,i:Intent){if(Prefs(c).startBoot)SpeedService.sync(c)}}
