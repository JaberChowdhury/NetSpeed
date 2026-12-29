package com.jaber.netspeed
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import kotlin.math.*
/** Material seed-color generator: one seed -> full light/dark scheme.
 *  Tonal palettes in HSL (primary/secondary/tertiary/neutral), M3 tone mapping. */
object SeedColor{
 val presets=listOf(0xFF6750A4,0xFF0061A4,0xFF146C2E,0xFFB3261E,0xFF8B5000,
  0xFF006A6A,0xFF984061,0xFF4C662B,0xFF705D00,0xFF00639B).map{Color(it)}
 private fun hsl(c:Color):Triple<Float,Float,Float>{
  val r=c.red;val g=c.green;val b=c.blue;val mx=max(r,max(g,b));val mn=min(r,min(g,b))
  val l=(mx+mn)/2;if(mx==mn)return Triple(0f,0f,l)
  val d=mx-mn;val s=if(l>0.5f)d/(2-mx-mn)else d/(mx+mn)
  val h=60*when(mx){r->((g-b)/d)%6;g->(b-r)/d+2;else->(r-g)/d+4}
  return Triple((h+360)%360,s,l)}
 private fun tone(h:Float,s:Float,t:Float):Color{ // t = M3 tone 0..100
  val l=t/100f;val c=(1-abs(2*l-1))*s;val x=c*(1-abs((h/60)%2-1));val m=l-c/2
  val(r,g,b)=when{(h<60)->Triple(c,x,0f);h<120->Triple(x,c,0f);h<180->Triple(0f,c,x)
   h<240->Triple(0f,x,c);h<300->Triple(x,0f,c);else->Triple(c,0f,x)}
  return Color(r+m,g+m,b+m)}
 fun scheme(seed:Color,dark:Boolean):ColorScheme{
  val(h,s,_)=hsl(seed);val ps=max(s,0.35f)
  fun p(t:Float)=tone(h,ps,t)
  fun sec(t:Float)=tone(h,ps*0.35f,t)
  fun ter(t:Float)=tone((h+60)%360,ps*0.6f,t)
  fun n(t:Float)=tone(h,0.08f,t)
  fun nv(t:Float)=tone(h,0.16f,t)
  return if(!dark)lightColorScheme(
   primary=p(40f),onPrimary=p(100f),primaryContainer=p(90f),onPrimaryContainer=p(10f),
   secondary=sec(40f),onSecondary=sec(100f),secondaryContainer=sec(90f),onSecondaryContainer=sec(10f),
   tertiary=ter(40f),onTertiary=ter(100f),tertiaryContainer=ter(90f),onTertiaryContainer=ter(10f),
   background=n(98f),onBackground=n(10f),surface=n(98f),onSurface=n(10f),
   surfaceVariant=nv(90f),onSurfaceVariant=nv(30f),outline=nv(50f),outlineVariant=nv(80f),
   surfaceContainerLow=n(96f),surfaceContainer=n(94f),surfaceContainerHigh=n(92f),
   surfaceContainerHighest=n(90f),surfaceContainerLowest=n(100f),inverseSurface=n(20f),
   inverseOnSurface=n(95f),inversePrimary=p(80f),scrim=n(0f))
  else darkColorScheme(
   primary=p(80f),onPrimary=p(20f),primaryContainer=p(30f),onPrimaryContainer=p(90f),
   secondary=sec(80f),onSecondary=sec(20f),secondaryContainer=sec(30f),onSecondaryContainer=sec(90f),
   tertiary=ter(80f),onTertiary=ter(20f),tertiaryContainer=ter(30f),onTertiaryContainer=ter(90f),
   background=n(6f),onBackground=n(90f),surface=n(6f),onSurface=n(90f),
   surfaceVariant=nv(30f),onSurfaceVariant=nv(80f),outline=nv(60f),outlineVariant=nv(30f),
   surfaceContainerLow=n(10f),surfaceContainer=n(12f),surfaceContainerHigh=n(17f),
   surfaceContainerHighest=n(22f),surfaceContainerLowest=n(4f),inverseSurface=n(90f),
   inverseOnSurface=n(20f),inversePrimary=p(40f),scrim=n(0f))}}
