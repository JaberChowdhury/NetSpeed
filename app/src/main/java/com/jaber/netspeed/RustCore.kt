package com.jaber.netspeed
object RustCore{
 init{System.loadLibrary("netspeed_core")}
 external fun formatSpeed(bps:Long,bits:Boolean,stacked:Boolean):String
 external fun formatUsage(bytes:Long,bits:Boolean):String
 external fun speedBps(prev:Long,now:Long,ms:Long):Long
}
