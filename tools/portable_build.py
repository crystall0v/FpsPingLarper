#!/usr/bin/env python3
"""Build FpsPingLarper for the unobfuscated Java 26.3 release (JDK 25)."""
from concurrent.futures import ThreadPoolExecutor
import os, pathlib, hashlib, json, shutil, subprocess, sys, urllib.request, zipfile
P=pathlib.Path
ROOT=P(__file__).resolve().parents[1]
V='26.3'
VERSION='1.1.0+mc'+V
MODS=['uim1dISX','vlfDgGDj','l3vdx2pJ']
CACHE=ROOT/'.portable'
CACHE.mkdir(exist_ok=True)
def read(url):
    with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'FpsPingLarper-project-build/1.1'}),timeout=75) as r: return r.read()
def acquire(url,dest,digest):
    path=CACHE/dest; path.parent.mkdir(exist_ok=True,parents=True)
    def ok(data):return hashlib.new({40:'sha1',64:'sha256',128:'sha512'}[len(digest)],data).hexdigest()==digest
    if path.exists() and ok(path.read_bytes()):return path
    shared=os.getenv('FP_DEPS_CACHE')
    if shared and (q:=P(shared)/dest).is_file() and ok(q.read_bytes()):shutil.copy2(q,path);return path
    data=read(url)
    if not ok(data):raise ValueError('Checksum mismatch: '+url)
    path.write_bytes(data);return path
def maven(l):
    g,n,v=l['name'].split(':');dest=n+'-'+v+'.jar'
    u=l.get('url','https://maven.fabricmc.net/').rstrip('/')+'/'+g.replace('.','/')+'/'+n+'/'+v+'/'+dest
    return acquire(u,dest,l.get('sha256') or read(u+'.sha1').decode().split()[0])
def mod(which):
    file=next(f for f in json.loads(read('https://api.modrinth.com/v2/version/'+which))['files'] if f['primary'])
    return acquire(file['url'],file['filename'],file['hashes']['sha512'])
def gather():
    v=next(v for v in json.loads(read('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'))['versions'] if v['id']==V)
    assert v['type']=='release'
    j=json.loads(acquire(v['url'],'version.json',v['sha1']).read_bytes());a=j['downloads']['client']
    game=acquire(a['url'],'client.jar',a['sha1'])
    libs=[a for l in j['libraries'] if ':natives-' not in l['name'] and (a:=l.get('downloads',{}).get('artifact'))]
    profile=json.loads(read('https://meta.fabricmc.net/v2/versions/loader/'+V+'/0.20.1/profile/json'))
    (CACHE/'loader-profile.json').write_text(json.dumps(profile))
    with ThreadPoolExecutor(max_workers=12) as ex:
        cp=list(ex.map(lambda a:acquire(a['url'],'libraries/'+a['path'],a['sha1']),libs))+list(ex.map(maven,[l for l in profile['libraries'] if l['name'].split(':')[1]!='intermediary']))
        mods=list(ex.map(mod,MODS))
    cp.extend(mods)
    def extract(p):
        with zipfile.ZipFile(p) as z:
            for name in z.namelist():
                if name.startswith('META-INF/jars/') and name.endswith('.jar'):
                    d=CACHE/'nested'/P(name).name;d.parent.mkdir(exist_ok=True);d.write_bytes(z.read(name));cp.append(d);extract(d)
    for p in mods: extract(p)
    cp.insert(0,game);return cp
def main():
    cp=[P(x) for x in (CACHE/"cp.txt").read_text().split(os.pathsep)] if "--offline" in sys.argv else gather()
    pathsep=os.pathsep.join(map(str,cp));(CACHE/'cp.txt').write_text(pathsep)
    if '--deps' in sys.argv: return
    jdk=P(os.environ['JAVA_HOME'])/'bin';exe='.exe' if os.name=='nt' else ''
    classes=CACHE/'classes'
    if classes.exists():shutil.rmtree(classes)
    classes.mkdir()
    src=list((ROOT/'src/main/java').rglob('*.java'))
    subprocess.run([jdk/('javac'+exe),'--release','25','-proc:none','-encoding','UTF-8','-cp',pathsep,'-d',classes,*src],check=True)
    tests=CACHE/'test';tests.mkdir(exist_ok=True)
    subprocess.run([jdk/('javac'+exe),'--release','25','-cp',classes,'-d',tests,ROOT/'src/test/java/dev/fpspinglarper/MetricsTest.java'],check=True)
    subprocess.run([jdk/('java'+exe),'-cp',os.pathsep.join(map(str,[classes,tests])),'dev.fpspinglarper.MetricsTest'],check=True)
    out=ROOT/'build/libs'/('FpsPingLarper-'+VERSION+'.jar');out.parent.mkdir(exist_ok=True,parents=True)
    with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
        for p in sorted(classes.rglob('*.class')): z.write(p,p.relative_to(classes))
        resources=ROOT/'src/main/resources'
        for p in sorted(resources.rglob('*')):
            if p.is_file(): z.writestr(p.relative_to(resources).as_posix(),p.read_bytes().replace(b'${version}',VERSION.encode()))
        z.write(ROOT/'LICENSE','LICENSE')
    print(out,hashlib.sha256(out.read_bytes()).hexdigest())
if __name__=='__main__':main()
