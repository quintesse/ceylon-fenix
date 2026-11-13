"""Supplemental M14 untaken initializer/member P2 barrier; no application execution."""
import argparse, datetime, hashlib, json, os, shutil, subprocess, uuid
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('--jdk',required=True,type=Path);a=p.parse_args()
root=Path.cwd();fixture=root/'specs/experiments/014-instance-state';out=root/'build/acceptance-instance-state-untaken'/(datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8]);out.mkdir(parents=True)
shutil.copytree(root/'cli/build/parser/lib',out/'lib');shutil.copy2(root/'cli/compile.java',out/'compile.java');shutil.copy2(fixture/'ProductionAdmission.java',out/'ProductionAdmission.java');shutil.copy2(__file__,out/'untaken.py')
case=out/'cases/untaken-state';case.mkdir(parents=True);source=(fixture/'untaken-state.ceylon').read_text().strip();(case/'bad.ceylon').write_text(source+' shared void run(){}');(case/'good.ceylon').write_text('Integer good()=>1;')
home=out/'home';home.mkdir();env=os.environ.copy()
for k in ['CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS']:env.pop(k,None)
env['HOME']=env['USERPROFILE']=str(home);records=[];jars=list((out/'lib').glob('*.jar'));cp=os.pathsep.join(map(str,jars))
inputs=[*jars,case/'bad.ceylon',case/'good.ceylon',out/'ProductionAdmission.java',out/'untaken.py'];hashes={str(f):hashlib.sha256(f.read_bytes()).hexdigest() for f in inputs};(out/'input-sha256.json').write_text(json.dumps(hashes,indent=2))
def tool(name,*args,expected=0):
 command=[str(a.jdk/'bin'/(name+'.exe')),*(['-Duser.home='+str(home)] if name=='java' else []),*map(str,args)]
 r=subprocess.run(command,cwd=root,env=env,capture_output=True,text=True,encoding='utf-8',timeout=180);records.append({'command':command,'exit':r.returncode,'expected':expected,'stdout':r.stdout,'stderr':r.stderr});(out/'commands.json').write_text(json.dumps(records,indent=2));assert r.returncode==expected,records[-1];return r
probe=out/'probe';tool('javac','-cp',cp,'-d',probe,out/'ProductionAdmission.java');r=tool('java','-cp',str(probe)+os.pathsep+cp,'org.eclipse.ceylon.fenix.jvm.ProductionAdmission',out/'cases','6');assert 'PASS 6' in r.stdout
for order in range(2):
 target=out/('rejected-'+str(order));r=tool('java','-cp',str(out/'lib/*'),out/'compile.java','--out',target,'--entry','run',*sorted(case.glob('*.ceylon'),reverse=bool(order)),expected=1)
 assert not r.stdout and r.stderr.count('stringification')==2 and not target.exists(),r
 for line,text in enumerate(source.splitlines(),1):
  if 'print(' in text:assert f'bad.ceylon:{line}:{text.index("print(")+1}:' in r.stderr,r.stderr
assert not list(out.rglob('.fenix-staging-*')) and not (home/'.ceylon').exists()
for f,digest in hashes.items():assert hashlib.sha256(Path(f).read_bytes()).hexdigest()==digest
summary={'result':'PASS','commands':len(records),'api_batches':6,'cli_rejections':2,'application_execution':False};(out/'summary.json').write_text(json.dumps(summary,indent=2));print(out);print(json.dumps(summary))
