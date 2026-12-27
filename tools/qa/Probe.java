package testprobe;
import java.lang.reflect.*;
import java.util.*;
import java.nio.file.*;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
public class Probe implements PreLaunchEntrypoint {
 static final ClassLoader cl=Probe.class.getClassLoader();
 static Class<?> c(String n)throws Exception{return Class.forName(n,false,cl);}
 static Object shell(Class<?> type)throws Exception{Class<?> rf=Class.forName("sun.reflect.ReflectionFactory"); Object f=rf.getMethod("getReflectionFactory").invoke(null);Constructor<?> ctor=(Constructor<?>)rf.getMethod("newConstructorForSerialization",Class.class,Constructor.class).invoke(f,type,Object.class.getDeclaredConstructor());return ctor.newInstance();}
 static void set(Class<?> t,Object o,String fld,Object v)throws Exception{Field f=t.getDeclaredField(fld);f.setAccessible(true);f.set(o,v);}
 static void eq(Object a,Object b){if(!Objects.equals(a,b)) throw new AssertionError(a+" != "+b);}
 public void onPreLaunch(){try{
  Class<?> mc=c("net.minecraft.client.Minecraft"),row=c("net.minecraft.client.multiplayer.PlayerInfo"),world=c("net.minecraft.client.multiplayer.ClientLevel"),event=c("net.minecraft.client.telemetry.events.PerformanceMetricsEvent");
  for(Class<?> t:List.of(mc,row,world,event)){String names=Arrays.toString(t.getDeclaredMethods());if(!names.contains("fpspinglarper$"))throw new AssertionError("Missing mixin on "+t);System.out.println("Verified transformed "+t);}
  c("net.minecraft.SharedConstants").getMethod("tryDetectVersion").invoke(null); c("net.minecraft.server.Bootstrap").getMethod("bootStrap").invoke(null);
  Class<?> entry=c("dev.fpspinglarper.FpsPingLarper");entry.getMethod("onInitializeClient").invoke(entry.getConstructor().newInstance());
  Field active=entry.getDeclaredField("active");active.setAccessible(true);Object config=active.get(null);
  Class<?> cfg=config.getClass();set(cfg,config,"fpsMultiplier",2.5d);set(cfg,config,"pingSubtractMs",30);set(cfg,config,"enabled",true);
  Object instance=shell(mc);set(mc,null,"instance",instance);set(mc,null,"fps",144);eq(mc.getMethod("getFps").invoke(instance),360);
  Method getPing=row.getMethod("getLatency");Object ours=shell(row),other=shell(row);set(row,ours,"latency",85);set(row,other,"latency",85);
  Class<?> player=c("net.minecraft.client.player.LocalPlayer"),net=c("net.minecraft.client.multiplayer.ClientPacketListener"),ent=c("net.minecraft.world.entity.Entity");
  Object local=shell(player),conn=shell(net);UUID id=UUID.randomUUID();set(ent,local,"uuid",id);set(player,local,"connection",conn);set(net,conn,"playerInfoMap",Map.of(id,ours));set(mc,instance,"player",local);
  eq(getPing.invoke(ours),55);eq(getPing.invoke(other),85);set(cfg,config,"showHud",false);eq(getPing.invoke(ours),55);eq(mc.getMethod("getFps").invoke(instance),360);
  for(Class<?> t:List.of(world,event)){boolean found=false; for(Method m:t.getDeclaredMethods())if(m.getName().contains("fpspinglarper$preserve")){m.setAccessible(true);eq(m.invoke(shell(t),instance),144);found=true;}if(!found)throw new AssertionError();}
  set(cfg,config,"enabled",false);eq(getPing.invoke(ours),85);eq(mc.getMethod("getFps").invoke(instance),144);
  Object holder=c("me.shedaniel.autoconfig.AutoConfig").getMethod("getConfigHolder",Class.class).invoke(null,cfg); c("me.shedaniel.autoconfig.ConfigHolder").getMethod("save").invoke(holder);
  System.out.println("26.3 PASS own FPS 144 -> 360 and ping 85 -> 55; other unchanged, off/HUD toggle and vanilla raw diagnostics OK; configuration persisted.");System.exit(0);
 }catch(Throwable e){e.printStackTrace();System.exit(3);}}
}
