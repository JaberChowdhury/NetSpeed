
//! NetSpeed core: speed maths + formatting. No dependencies.
#[derive(Clone,Copy,PartialEq,Debug)] pub enum Units{Bytes,Bits}
pub fn speed_bps(prev:u64,now:u64,elapsed_ms:u64)->u64{
 if elapsed_ms==0||now<prev{return 0} ((now-prev) as u128*1000/elapsed_ms as u128) as u64}
/// (value, unit) e.g. (3.0,"kB") ; bytes mode B/kB/MB/GB, bits mode b/kb/Mb/Gb
pub fn split(bps:u64,units:Units)->(f64,&'static str){
 let (mut v,labels)=match units{Units::Bytes=>(bps as f64,["B","kB","MB","GB","TB"]),
  Units::Bits=>(bps as f64*8.0,["b","kb","Mb","Gb","Tb"])};
 let mut i=0; while v>=1024.0&&i<4{v/=1024.0;i+=1} (v,labels[i])}
pub fn format_value(v:f64)->String{
 if v>=100.0{format!("{v:.0}")}else if v>=10.0{format!("{v:.1}")}else{format!("{v:.2}")}}
/// stacked: "3.2\nkB/s"  inline: "3.2 kB/s"
pub fn format_speed(bps:u64,units:Units,stacked:bool)->String{
 let(v,u)=split(bps,units);let n=format_value(v);
 if stacked{format!("{n}\n{u}/s")}else{format!("{n} {u}/s")}}
pub fn format_usage(bytes:u64,units:Units)->String{let(v,u)=split(bytes,units);format!("{} {u}",format_value(v))}
// ---- JNI (manual, zero deps) ----
use std::ffi::{c_char,c_void};
type JNIEnv=*mut c_void; type JClass=*mut c_void; type JString=*mut c_void;
#[repr(C)] struct JNINativeInterface{pad:[usize;167],new_string_utf:unsafe extern "C" fn(JNIEnv,*const c_char)->JString}
unsafe fn jstring(env:JNIEnv,s:String)->JString{
 let c=std::ffi::CString::new(s).unwrap();
 let table=*(env as *const *const JNINativeInterface);
 ((*table).new_string_utf)(env,c.as_ptr())}
#[no_mangle] pub extern "C" fn Java_com_jaber_netspeed_RustCore_formatSpeed(
 env:JNIEnv,_:JClass,bps:i64,bits:bool,stacked:bool)->JString{
 unsafe{jstring(env,format_speed(bps.max(0)as u64,if bits{Units::Bits}else{Units::Bytes},stacked))}}
#[no_mangle] pub extern "C" fn Java_com_jaber_netspeed_RustCore_formatUsage(
 env:JNIEnv,_:JClass,bytes:i64,bits:bool)->JString{
 unsafe{jstring(env,format_usage(bytes.max(0)as u64,if bits{Units::Bits}else{Units::Bytes}))}}
#[no_mangle] pub extern "C" fn Java_com_jaber_netspeed_RustCore_speedBps(
 _:JNIEnv,_:JClass,prev:i64,now:i64,ms:i64)->i64{
 speed_bps(prev.max(0)as u64,now.max(0)as u64,ms.max(0)as u64)as i64}
#[cfg(test)] mod tests{use super::*;
 #[test] fn fmt(){assert_eq!(format_speed(0,Units::Bytes,false),"0.00 B/s");
  assert_eq!(format_speed(3277,Units::Bytes,true),"3.20\nkB/s");
  assert_eq!(format_speed(125000,Units::Bits,false),"977 kb/s");
  assert_eq!(speed_bps(1000,3000,1000),2000);assert_eq!(speed_bps(3000,1000,1000),0)}}
