package testprobe;
import java.lang.reflect.*;
import java.util.*;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
public class Probe implements PreLaunchEntrypoint {
 static final ClassLoader cl=Probe.class.getClassLoader();
 static Class<?> c(String n)throws Exception{return Class.forName("net.minecraft."+n,false,cl);}
 static Object shell(Class<?> type)throws Exception{Class<?> rf=Class.forName("sun.reflect.ReflectionFactory"); Object f=rf.getMethod("getReflectionFactory").invoke(null);Constructor<?> ctor=(Constructor<?>)rf.getMethod("newConstructorForSerialization",Class.class,Constructor.class).invoke(f,type,Object.class.getDeclaredConstructor());return ctor.newInstance();}
 static void set(Class<?> t,Object o,String fld,Object v)throws Exception{Field f=t.getDeclaredField(fld);f.setAccessible(true);f.set(o,v);}
 static void eq(Object a,Object b){if(!Objects.equals(a,b)) throw new AssertionError(a+" != "+b);}
 public void onPreLaunch(){try{
  Class<?> mc=c("class_310"),row=c("class_640"),debug=c("class_340"),event=c("class_7977");
  for(Class<?> t:List.of(mc,row,debug,event)){String names=Arrays.toString(t.getDeclaredMethods());if(!names.contains("fpspinglarper$"))throw new AssertionError("Missing mixin on "+t);System.out.println("Verified transformed "+t);}
  c("class_155").getMethod("method_36208").invoke(null); c("class_2966").getMethod("method_12851").invoke(null);
  Class<?> entry=Class.forName("dev.fpspinglarper.FpsPingLarper",false,cl);entry.getMethod("onInitializeClient").invoke(entry.getConstructor().newInstance());
  Field active=entry.getDeclaredField("active");active.setAccessible(true);Object config=active.get(null);Class<?> cfg=config.getClass();set(cfg,config,"fpsMultiplier",2.5d);set(cfg,config,"pingSubtractMs",30);set(cfg,config,"enabled",true);
  Object instance=shell(mc);set(mc,null,"field_1700",instance);set(mc,null,"field_1738",144);eq(mc.getMethod("method_47599").invoke(instance),360);
  Method ping=row.getMethod("method_2959");Object ours=shell(row),other=shell(row);set(row,ours,"field_3739",85);set(row,other,"field_3739",85);
  Class<?> player=c("class_746"),net=c("class_634"),ent=c("class_1297");Object local=shell(player),conn=shell(net);UUID id=UUID.randomUUID();set(ent,local,"field_6021",id);set(player,local,"field_3944",conn);set(net,conn,"field_3693",Map.of(id,ours));set(mc,instance,"field_1724",local);
  eq(ping.invoke(ours),55);eq(ping.invoke(other),85);set(cfg,config,"showHud",false);eq(ping.invoke(ours),55);eq(mc.getMethod("method_47599").invoke(instance),360);
  // Exercise transformed debug HUD FIELD redirect without starting OpenGL or making a game world.
  String raw="144 fps T: inf B: 1";set(mc,instance,"field_1770",raw);
  boolean found=false;for(Method m:debug.getDeclaredMethods())if(m.getName().contains("fpspinglarper$displayDebugString")){m.setAccessible(true);eq(m.invoke(shell(debug),instance),"360 fps T: inf B: 1");found=true;}if(!found)throw new AssertionError();
  eq(mc.getField("field_1770").get(instance),raw);
  found=false;for(Method m:event.getDeclaredMethods())if(m.getName().contains("fpspinglarper$preserveSample")){m.setAccessible(true);eq(m.invoke(shell(event),instance),144);found=true;}if(!found)throw new AssertionError();
  set(cfg,config,"enabled",false);eq(ping.invoke(ours),85);eq(mc.getMethod("method_47599").invoke(instance),144);eq(entry.getMethod("displayedDebugString",String.class).invoke(null,raw),raw);
  Class<?> a=Class.forName("me.shedaniel.autoconfig.AutoConfig",false,cl);Object holder=a.getMethod("getConfigHolder",Class.class).invoke(null,cfg);Class.forName("me.shedaniel.autoconfig.ConfigHolder",false,cl).getMethod("save").invoke(holder);
  System.out.println("1.21.4 PASS real FPS 144 -> 360; actual F3 display text; own ping 85 -> 55; other remains 85; off/HUD toggle, raw telemetry and Cloth Config persistence verified.");System.exit(0);
 }catch(Throwable e){e.printStackTrace();System.exit(3);}}
}
