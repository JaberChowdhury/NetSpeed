package com.jaber.netspeed
import android.appwidget.*
import android.content.*
import android.net.TrafficStats
import android.widget.RemoteViews
class SpeedWidget:AppWidgetProvider(){
 override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
  val prefs=Prefs(c);val today=prefs.daily("total",
   TrafficStats.getTotalRxBytes()+TrafficStats.getTotalTxBytes())
  ids.forEach{id->val v=RemoteViews(c.packageName,R.layout.widget)
   v.setTextViewText(R.id.widget_text,
    "NetSpeed\nToday: ${RustCore.formatUsage(today,prefs.bits)}")
   m.updateAppWidget(id,v)}}}
