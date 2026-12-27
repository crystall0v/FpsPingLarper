#!/usr/bin/env python3
"""Build Minecraft 26.2 from official unobfuscated jars and real dependencies."""
import concurrent.futures, hashlib, io, json, os, pathlib, subprocess, sys, time, urllib.request, zipfile, shutil
P=pathlib.Path
ROOT=P(__file__).resolve().parents[1]
CACHE=ROOT/'.portable'; CACHE.mkdir(exist_ok=True)
JDK=P(os.environ.get("JAVA_HOME",str(ROOT/".toolchains/jdk25")))/"bin"
JAVA=str(JDK/("java.exe" if os.name=="nt" else "java"))
JAVAC=str(JDK/("javac.exe" if os.name=="nt" else "javac"))
V="26.2"
VER="1.1.0+mc26.2"
LOADER="0.20.1"
VERSION_IDS={"fabric-api":"DObWGuFb","cloth-config":"22sdCgYy","modmenu":"20.0.5"}
def get(url):
 req=urllib.request.Request(url,headers={"User-Agent":"FpsPingLarper-build/1.0 (Minecraft mod build)"})
 for attempt in range(3):
  try:
   with urllib.request.urlopen(req,timeout=75) as r: return r.read()
  except Exception:
   if attempt==2: raise
   time.sleep(attempt+1)
def download(url,name,sha):
 p=CACHE/name;p.parent.mkdir(exist_ok=True,parents=True)
 algo={40:"sha1",64:"sha256",128:"sha512"}[len(sha)]
 def match(data): return hashlib.new(algo,data).hexdigest().lower()==sha.lower()
 if p.exists() and p.stat().st_size and match(p.read_bytes()): return p
 data=get(url); assert match(data),url
 tmp=p.with_suffix(p.suffix+'.part'); tmp.write_bytes(data);tmp.replace(p);return p
def par(fn,items):
 with concurrent.futures.ThreadPoolExecutor(max_workers=8) as pool: return list(pool.map(fn,items))
def stage():
 m=json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"));ent=next(x for x in m["versions"] if x["id"]==V)
 meta=json.loads(download(ent["url"],"version.json",ent["sha1"]).read_bytes())
 a=meta["downloads"]["client"];game=download(a["url"],"client.jar",a["sha1"])
 libs=[l["downloads"]["artifact"] for l in meta["libraries"] if "artifact" in l.get("downloads",{}) and ":natives-" not in l["name"]]
 ext=par(lambda l:download(l["url"],"libraries/"+l["path"],l["sha1"]),libs)
 prof=json.loads(get("https://meta.fabricmc.net/v2/versions/loader/"+V+"/"+LOADER+"/profile/json"))
 (CACHE/"loader-profile.json").write_text(json.dumps(prof,indent=2))
 def loader(l):
  g,a,v=l['name'].split(':')[:3]
  if a=="intermediary": return None
  fn=a+"-"+v+".jar";url=l['url'].rstrip("/")+"/"+g.replace(".","/")+"/"+a+"/"+v+"/"+fn
  return download(url,fn,l.get("sha256") or get(url+".sha256").decode().split()[0])
 ext += [p for p in par(loader,prof['libraries']) if p]
 def modrinth(item):
  k,i=item;v=json.loads(get(("https://api.modrinth.com/v2/project/modmenu/version/"+i if k=="modmenu" else "https://api.modrinth.com/v2/version/"+i)));assert V in v["game_versions"] and "fabric" in v["loaders"],v["version_number"]
  a=next(f for f in v["files"] if f["primary"])
  return download(a["url"],a["filename"],a["hashes"]["sha512"])
 mods=par(modrinth,VERSION_IDS.items())
 cpfiles=[game,*ext]
 deps=CACHE/"mods-classes.jar"
 seen=set()
 def extract(path,z):
  with zipfile.ZipFile(path) as f:
   for x in f.namelist():
    if x.startswith("META-INF/jars/") and x.endswith(".jar"):extract(io.BytesIO(f.read(x)),z)
    elif x.endswith(".class") and not x.startswith("META-INF/") and x!="module-info.class" and x not in seen:
     z.writestr(x,f.read(x));seen.add(x)
 with zipfile.ZipFile(deps,"w",zipfile.ZIP_DEFLATED) as z:
  for f in mods:extract(f,z)
 (CACHE/"runtime-classpath.txt").write_text(os.pathsep.join(map(str,cpfiles)))
 (CACHE/"compile-classpath.txt").write_text(os.pathsep.join(map(str,[*cpfiles,deps])))
 (CACHE/"runtime-mods.txt").write_text("\n".join(map(str,mods)))
 print("Official downloads verified:",V,LOADER,", ".join(x.name for x in mods),flush=True)
 if "--stage" in sys.argv:return
def main():
 if not (CACHE/"compile-classpath.txt").exists() or "--stage" in sys.argv: stage()
 if "--stage" in sys.argv:return
 cp=(CACHE/"compile-classpath.txt").read_text()
 classes=CACHE/"classes";classes.mkdir(exist_ok=True)
 print("Compiling against unobfuscated Minecraft 26.2 and exact mod dependencies",flush=True)
 subprocess.run([JAVAC,"--release","25","-proc:none","-encoding","UTF-8","-cp",cp,"-d",str(classes),*map(str,(ROOT/"src/main/java").rglob("*.java"))],check=True)
 tests=CACHE/"test-classes"; tests.mkdir(exist_ok=True)
 subprocess.run([JAVAC,"--release","25","-proc:none","-encoding","UTF-8","-cp",str(classes),"-d",str(tests),*map(str,(ROOT/"src/test/java").rglob("*.java"))],check=True)
 subprocess.run([JAVA,"-cp",os.pathsep.join(map(str,[classes,tests])),"dev.fpspinglarper.MetricsTest"],check=True)
 outdir=ROOT/"build/libs";outdir.mkdir(parents=True,exist_ok=True);out=outdir/("FpsPingLarper-"+VER+".jar")
 with zipfile.ZipFile(out,"w",zipfile.ZIP_DEFLATED) as z:
  for f in classes.rglob("*.class"):z.write(f,f.relative_to(classes))
  for f in (ROOT/"src/main/resources").rglob("*"):
   if f.is_file():z.writestr(f.relative_to(ROOT/"src/main/resources").as_posix(),f.read_bytes().replace(b'${version}',VER.encode()))
  z.write(ROOT/"LICENSE","LICENSE")
 with zipfile.ZipFile(out) as z:
  assert z.testzip() is None
  assert json.loads(z.read("fabric.mod.json"))['version']==VER
  assert not any(n.startswith(("net/minecraft/","net/fabricmc/","me/shedaniel/","com/terraformersmc/")) for n in z.namelist())
 print(out.name,hashlib.sha256(out.read_bytes()).hexdigest(),flush=True)
if __name__=='__main__':main()
