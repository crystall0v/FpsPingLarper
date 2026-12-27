#!/usr/bin/env python3
"""Build against real Minecraft/dependency binaries with Fabric TinyRemapper.
No fabricated API classes, mixin stubs, external services or device access.
Alternative to Gradle for environments without AF_UNIX (Loom probes it at startup).
"""
import concurrent.futures, hashlib, io, json, os, pathlib, shutil, subprocess, sys, time, urllib.request, zipfile

P = pathlib.Path
ROOT = P(__file__).resolve().parents[1]
CACHE = P(os.environ.get("FPL_CACHE", str(ROOT / ".portable"))).resolve()
CACHE.mkdir(exist_ok=True)
JDK = P(os.environ.get("JAVA_HOME", str(ROOT / ".toolchains/jdk25"))) / "bin"
JAVA = str(JDK / ("java.exe" if os.name == "nt" else "java"))
JAVAC = str(JDK / ("javac.exe" if os.name == "nt" else "javac"))
FAB = "https://maven.fabricmc.net/"
V = "1.21.11"
VER = "1.1.0+mc1.21.11"

def get(u):
    req=urllib.request.Request(u, headers={"User-Agent":"FpsPingLarper-build/1.0 (Minecraft mod build)"})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(req,timeout=75) as r: return r.read()
        except Exception:
            if attempt==2: raise
            time.sleep(attempt+1)

def download(u, name=None, sha=None):
    p=CACHE / (name or u.split("/")[-1])
    p.parent.mkdir(exist_ok=True,parents=True)
    def matches(data): return not sha or hashlib.new("sha1" if len(sha)==40 else "sha256",data).hexdigest().lower()==sha.lower()
    if p.exists() and p.stat().st_size and matches(p.read_bytes()): return p
    data=get(u)
    if not matches(data): raise ValueError("Artifact checksum mismatch: "+u)
    tmp=p.with_suffix(p.suffix+".part");tmp.write_bytes(data);tmp.replace(p)
    return p

def maven(base,name,ver,group,artifact=None):
    file=(artifact or (name+"-"+ver))+".jar"
    url=base.rstrip("/")+"/"+group.replace(".","/")+"/"+name+"/"+ver+"/"+file
    return download(url,file,get(url+".sha1").decode().split()[0].strip())

def par(fn,items):
    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as pool: return list(pool.map(fn,items))

def write_json(path,obj): path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")

def main():
    print("Preparing official Minecraft/Fabric dependencies",flush=True)
    if "--offline" in sys.argv:
        # Explicit opt-in: existing cache must have been populated and verified by a previous networked build.
        # Never claim fresh verification or download in this mode.
        gn=CACHE/"client-named.jar";dep_n=CACHE/"mods-named.jar";yp=CACHE/"intermediary-yarn.tiny"
        tiny=CACHE/"tiny-remapper-0.13.1-fat.jar"
        ext=[*CACHE.glob("fabric-loader-*.jar"),*CACHE.glob("asm*.jar"),*CACHE.glob("sponge-mixin-*.jar"),*(CACHE/"libraries").rglob("*.jar")]
        def remap(src,out,m,ns1,ns2,cp=[],flags=[]):
            subprocess.run([JAVA,"-XX:ActiveProcessorCount=2","-Xmx1500M","-jar",str(tiny),str(src),str(out),str(m),ns1,ns2,*map(str,cp),"--threads=2",*flags],check=True)
    else:
        gn,dep_n,yp,ext,remap=prepare()
    compile_mod(gn,dep_n,yp,ext,remap)

def prepare():
    # The version manifest links a content-addressed game metadata file and SHA-1 for each Mojang artifact.
    m=json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
    ent=next(x for x in m["versions"] if x["id"]==V)
    meta=json.loads(download(ent["url"],"version.json",ent["sha1"]).read_bytes())
    a=meta["downloads"]["client"]
    game=download(a["url"],"client-obfuscated.jar",a["sha1"])
    libs=[l["downloads"]["artifact"] for l in meta["libraries"] if "artifact" in l.get("downloads",{}) and ":natives-" not in l["name"]]
    ext=par(lambda l:download(l["url"],"libraries/"+l["path"],l["sha1"]),libs)
    prof=json.loads(get("https://meta.fabricmc.net/v2/versions/loader/"+V+"/0.20.1/profile/json"))
    write_json(CACHE/"loader-profile.json",prof)
    def get_loader(l):
        g,art,ver=l["name"].split(":")[:3]
        if art=="intermediary": return None
        if l.get("sha256"):
            filename=art+"-"+ver+".jar"
            url=l.get("url",FAB).rstrip("/")+"/"+g.replace(".","/")+"/"+art+"/"+ver+"/"+filename
            return download(url,filename,l["sha256"])
        return maven(l.get("url",FAB),art,ver,g)
    ext += [p for p in par(get_loader,prof["libraries"]) if p is not None]
    spec=[
        (FAB,"tiny-remapper","0.13.1","net.fabricmc","tiny-remapper-0.13.1-fat"),
        (FAB,"intermediary",V,"net.fabricmc","intermediary-"+V+"-v2"),
        (FAB,"yarn","1.21.11+build.3","net.fabricmc","yarn-1.21.11+build.3-v2"),
        (FAB,"fabric-api","0.141.4+1.21.11","net.fabricmc.fabric-api",None),
    ]
    tiny,inter,yarn,api=par(lambda t:maven(*t),spec)
    def modrinth(path):
        file=json.loads(get("https://api.modrinth.com/v2/"+path))["files"][0]
        return download(file["url"],file["filename"],file["hashes"]["sha1"])
    cloth,modmenu=par(modrinth,["version/xuX40TN5","project/modmenu/version/17.0.1"])
    mp=CACHE/"official-intermediary.tiny";yp=CACHE/"intermediary-yarn.tiny"
    for z,p in [(inter,mp),(yarn,yp)]:
        with zipfile.ZipFile(z) as f:p.write_bytes(f.read("mappings/mappings.tiny"))
    def remap(src,out,m,ns1,ns2,cp=[],flags=[]):
        stage=out.with_name(out.stem+".incomplete.jar")
        if stage.exists(): stage.unlink()
        subprocess.run([JAVA,"-XX:ActiveProcessorCount=2","-Xmx1500M","-jar",str(tiny),str(src),str(stage),str(m),ns1,ns2,*map(str,cp),"--threads=2",*flags],check=True)
        stage.replace(out)
    # Use the actual game's official-to-intermediary and intermediary-to-Yarn maps.
    gi=CACHE/"client-intermediary.jar";gn=CACHE/"client-named.jar"
    if not gi.exists():
        print("Remapping official game to intermediary namespace",flush=True);remap(game,gi,mp,"official","intermediary",ext,["--ignoreConflicts","--fixPackageAccess"])
    if not gn.exists():
        print("Remapping actual game to source namespace",flush=True);remap(gi,gn,yp,"intermediary","named",ext,["--ignoreConflicts","--fixPackageAccess"])
    dep_i=CACHE/"mods-intermediary.jar";dep_n=CACHE/"mods-named.jar"
    if not dep_n.exists():
        print("Preparing real Fabric, Cloth Config and Mod Menu compile classpath",flush=True)
        # Only the classes of the actual dependencies are merged, strictly as a temporary compile classpath.
        seen=set()
        def extract(inputfile,out):
            with zipfile.ZipFile(inputfile) as f:
                for x in f.namelist():
                    if x.startswith("META-INF/jars/") and x.endswith(".jar"): extract(io.BytesIO(f.read(x)),out)
                    elif x.endswith(".class") and not x.startswith("META-INF/") and x!="module-info.class" and x not in seen:
                        out.writestr(x,f.read(x));seen.add(x)
        with zipfile.ZipFile(dep_i,"w",zipfile.ZIP_DEFLATED) as z:
            for p in (api,cloth,modmenu):extract(p,z)
        remap(dep_i,dep_n,yp,"intermediary","named",[gi,*ext],["--ignoreConflicts","--fixPackageAccess"])
    return gn,dep_n,yp,ext,remap

def compile_mod(gn,dep_n,yp,ext,remap):
    print("Compiling Java sources against actual named APIs",flush=True)
    classes=CACHE/"classes";
    if classes.exists(): shutil.rmtree(classes)
    classes.mkdir()
    sources=list((ROOT/"src/main/java").rglob("*.java"));cp=os.pathsep.join(map(str,[gn,dep_n,*ext]))
    subprocess.run([JAVAC,"--release","21","-proc:none","-encoding","UTF-8","-cp",cp,"-d",str(classes),*map(str,sources)],check=True)
    checkdir=CACHE/"test-classes";checkdir.mkdir(exist_ok=True)
    subprocess.run([JAVAC,"--release","21","-proc:none","-encoding","UTF-8","-cp",str(classes),"-d",str(checkdir),str(ROOT/"src/test/java/dev/fpspinglarper/MetricsTest.java")],check=True)
    subprocess.run([JAVA,"-cp",os.pathsep.join(map(str,[classes,checkdir])),"dev.fpspinglarper.MetricsTest"],check=True)
    tmp=CACHE/"project-named.jar"
    with zipfile.ZipFile(tmp,"w",zipfile.ZIP_DEFLATED) as z:
        for f in classes.rglob("*.class"):z.write(f,f.relative_to(classes))
        for f in (ROOT/"src/main/resources").rglob("*"):
            if f.is_file(): z.writestr(f.relative_to(ROOT/"src/main/resources").as_posix(),f.read_bytes().replace(b'${version}',VER.encode()))
        z.write(ROOT/"LICENSE","LICENSE")
    outdir=ROOT/"build/libs";outdir.mkdir(exist_ok=True,parents=True)
    out=outdir/("FpsPingLarper-"+VER+".jar")
    if out.exists():out.unlink()
    print("Remapping mod and Mixin annotations to Fabric production namespace",flush=True)
    remap(tmp,out,yp,"named","intermediary",[gn,dep_n,*ext],["--mixin"])
    with zipfile.ZipFile(out) as z:
        assert z.testzip() is None
        for cls,want in [("ClientFpsMixin","method_47599"),("LocalLatencyMixin","method_2959"),("VanillaFpsAccess","field_1738"),("OriginalPerformanceSampleMixin","method_47783")]:
            b=z.read("dev/fpspinglarper/mixin/"+cls+".class")
            assert want.encode() in b, "Mixin selector was not remapped: "+cls
        assert not any(n.startswith(("net/minecraft/","net/fabricmc/","me/shedaniel/","com/terraformersmc/")) for n in z.namelist()),"Bundled third-party class!"
        assert json.loads(z.read("fabric.mod.json"))["version"]==VER
    print(out.name,hashlib.sha256(out.read_bytes()).hexdigest(),flush=True)
if __name__=='__main__': main()
