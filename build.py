"""Build from a locally installed Fabric production profile. No game content is packaged."""
import argparse, hashlib, json, os, subprocess, zipfile, tempfile, shutil, urllib.request
from pathlib import Path

root=Path(__file__).resolve().parent
os.chdir(root)
p=argparse.ArgumentParser()
p.add_argument('install',type=Path,help='launcher directory containing versions/ and libraries/')
p.add_argument('instance',type=Path,help='game directory with .fabric/remappedJars/')
p.add_argument('--loader',default='0.19.3')
p.add_argument('--jdk',type=Path,default=Path(os.environ.get('JAVA_HOME','')) or None)
p.add_argument('--test',action='store_true')
args=p.parse_args()
def tool(name):
    binary=args.jdk/'bin'/name
    return str(binary.resolve()) if binary.exists() or binary.with_suffix('.exe').exists() else name
def libraries():
    for profile in ['fabric-loader-'+args.loader+'-1.20.1','1.20.1']:
        data=json.loads((args.install/'versions'/profile/(profile+'.json')).read_text('utf-8-sig'))
        for lib in data['libraries']:
            g,n,v,*extra=lib['name'].split(':')
            if extra and extra!=['natives-windows']: continue
            f=args.install/'libraries'/g.replace('.','/')/n/v/('-'.join([n,v]+extra)+'.jar')
            if f.is_file(): yield str(f.resolve())
mc=args.instance/'.fabric'/'remappedJars'/('minecraft-1.20.1-'+args.loader)/'client-intermediary.jar'
if not mc.exists(): raise SystemExit('Start Fabric 1.20.1 once. Missing: '+str(mc))
out=root/'build'
out.mkdir(exist_ok=True)
voice=out/'voicechat-api-2.5.27.jar'
if not voice.exists():
    url='https://maven.maxhenkel.de/repository/public/de/maxhenkel/voicechat/voicechat-api/2.5.27/'+voice.name
    with urllib.request.urlopen(url,timeout=40) as res: voice.write_bytes(res.read())
if hashlib.sha256(voice.read_bytes()).hexdigest()!='c703caccaf1f6cd641b626a4f0be93982e83b09d9ecccc2b7b40915c69834596':
    raise SystemExit('Unexpected API checksum')
cp=os.pathsep.join([str(mc.resolve()),str(voice),*libraries()])
def compile_to(dst,src,extra=''):
    subprocess.run([tool('javac'),'-proc:none','--release','17','-encoding','UTF-8','-cp',cp+extra,
        '-d',str(dst),*map(str,Path(src).rglob('*.java'))],check=True)
jar=out/'Resonance-0.1.0-alpha.1+fabric-1.20.1.jar'
with tempfile.TemporaryDirectory(dir=out) as tmp:
    tmp=Path(tmp)
    compile_to(tmp,'src')
    with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
        for folder in [tmp,root/'resources']:
            for f in sorted(folder.rglob('*')):
                if f.is_file(): z.writestr(zipfile.ZipInfo(f.relative_to(folder).as_posix()),f.read_bytes(),zipfile.ZIP_DEFLATED)
    if args.test:
        compile_to(tmp,'tests',os.pathsep+str(tmp))
        subprocess.run([tool('java'),'-ea','-cp',str(tmp)+os.pathsep+cp,'resonance.Check'],check=True)
print(jar,hashlib.sha256(jar.read_bytes()).hexdigest())
if args.test:
    with tempfile.TemporaryDirectory(dir=out) as tmp:
        tmp=Path(tmp)
        mods=tmp/'mods'
        mods.mkdir()
        shutil.copyfile(jar,mods/jar.name)
        classes=tmp/'probe'
        compile_to(classes,'smoke',os.pathsep+str(jar))
        with zipfile.ZipFile(mods/'probe.jar','w') as z:
            z.writestr('fabric.mod.json',json.dumps(dict(schemaVersion=1,id='resonance_probe',version='1.0.0',
              entrypoints={'preLaunch':['probe.LoaderCheck']})))
            for f in classes.rglob('*.class'): z.write(f,f.relative_to(classes).as_posix())
        vanilla=args.install/'versions'/'1.20.1'/'1.20.1.jar'
        for mode in ['false','true']:
            classpath=os.pathsep.join([*libraries(),str(vanilla.resolve())]+([str(voice)] if mode=='true' else []))
            subprocess.run([tool('java'),'-Dprobe.voice='+mode,'-Xmx1G','-cp',classpath,
                'net.fabricmc.loader.impl.launch.knot.KnotClient','--gameDir',str(tmp),'--version','1.20.1'],
                cwd=tmp,timeout=90,check=True)
