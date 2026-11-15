"""Frozen M19 candidate gates, strictly sequential, stop on first failure.
Run only after checkpoint feedback passes. No retries or deadline overrides.
"""
import argparse, datetime, hashlib, json, os, shutil, subprocess, time, uuid
from pathlib import Path
def digest(path):return hashlib.sha256(path.read_bytes()).hexdigest()

def input_snapshot(root):
    paths=subprocess.check_output(['git','ls-files','--cached','--others','--exclude-standard','-z'],cwd=root)
    names=[path.decode('utf-8') for path in paths.split(b'\0')[:-1]]
    names=sorted(set(n for n in names if (not n.endswith('.md') or n in ('AGENTS.md','specs/019-string-transport.md','specs/019-string-transport-implementation-handoff.md')) and not n.startswith('docs/') and (root/n).is_file()))
    return {n:digest(root/n) for n in names}

def staged_snapshot(root):
    return {f.relative_to(root).as_posix():digest(f) for f in sorted((root/'cli/build/parser/lib').glob('*.jar'))}

def verify_snapshot(expected,actual,label):
    added=sorted(actual.keys()-expected.keys())
    removed=sorted(expected.keys()-actual.keys())
    modified=sorted(n for n in expected.keys()&actual.keys() if expected[n]!=actual[n])
    if added or removed or modified:
        raise AssertionError(f'{label}: added={added}, removed={removed}, modified={modified}')

def main():
    p=argparse.ArgumentParser();p.add_argument('--jdk',required=True,type=Path);a=p.parse_args()
    root=Path.cwd();evidence=root/'build/final-m19'/(datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8]);evidence.mkdir(parents=True)
    print('Frozen candidate:',evidence,flush=True)
    frozen=input_snapshot(root);(evidence/'inputs.json').write_text(json.dumps(frozen,indent=2)+'\n')
    
    env=os.environ.copy();env['JAVA_HOME']=str(a.jdk);env['PATH']=str(a.jdk/'bin')+os.pathsep+env['PATH']
    for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS'):env.pop(key,None)
    (evidence/'environment.json').write_text(json.dumps(dict(date=datetime.datetime.now().astimezone().isoformat(),jdk=str(a.jdk),java=subprocess.run([str(a.jdk/'bin/java'),'-version'],env=env,capture_output=True,text=True).stderr,baseline=subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip()),indent=2)+'\n')
    gates=[[str(root/'gradlew.bat'),'clean','check',':cli:prepareCompiler','--offline','--no-build-cache','--console=plain']]
    for spec,flags in [('019-string-transport/production.py',[]),('018-original-and-or/production.py',['--m19-contract']),('017-original-not/production.py',['--m18-contract','--m19-contract']),('016-generic-callables/production.py',['--m19-contract']),('006-nullable-text/run.py',[]),('007-bounded-loops/run.py',[]),('008-reference-objects/run.py',['--m19-contract']),('009-interface-implementations/production.py',['--m19-contract']),('010-interface-properties/production.py',[]),('011-interface-chains/acceptance.py',[]),('012-conditional-expressions/production.py',[]),('013-generic-references/production.py',['--m19-contract']),('014-instance-state/production.py',[]),('014-instance-state/untaken.py',[]),('015-callable-capture/production.py',[])]:
     gates.append(['python','specs/experiments/'+spec,'--jdk',str(a.jdk),*flags])
    gates += [['pwsh','-NoProfile','-File','scripts/verify-jvm.ps1','-SkipBuild','-JdkHome',str(a.jdk)],['pwsh','-NoProfile','-File','scripts/verify-java-interop.ps1','-JdkHome',str(a.jdk)]]
    records=[];staged=None
    for i,command in enumerate(gates,1):
     verify_snapshot(frozen,input_snapshot(root),'frozen inputs')
     if staged is not None:verify_snapshot(staged,staged_snapshot(root),'staged JARs')
     print('START',i,command,flush=True);before=time.monotonic()
     with (evidence/f'{i:02}.log').open('w',encoding='utf-8') as log:
      child=subprocess.run(command,cwd=root,env=env,stdout=log,stderr=subprocess.STDOUT)
     row=dict(gate=i,command=command,cwd=str(root),exit=child.returncode,seconds=time.monotonic()-before,log=f'{i:02}.log');records.append(row)
     (evidence/'gates.json').write_text(json.dumps(records,indent=2)+'\n');print('END',row,flush=True)
     if child.returncode:raise SystemExit(child.returncode)
     if i==1:
      staged=staged_snapshot(root)
      (evidence/'staged.json').write_text(json.dumps(staged,indent=2)+'\n')
      for module in ('model','typechecker','jvm','cli'):
       source=root/module/'build/test-results/test'
       if source.exists():shutil.copytree(source,evidence/'junit'/module)
     verify_snapshot(frozen,input_snapshot(root),'frozen inputs after gate')
     if staged is not None:verify_snapshot(staged,staged_snapshot(root),'staged JARs after gate')
    verify_snapshot(frozen,input_snapshot(root),'frozen inputs at completion')
    verify_snapshot(staged,staged_snapshot(root),'staged JARs at completion')
    (evidence/'summary.json').write_text(json.dumps(dict(result='PASS',gates=len(records),seconds=sum(x['seconds'] for x in records),inputs=len(frozen)),indent=2)+'\n')
    print('PASS all frozen gates',evidence,flush=True)

if __name__=='__main__':main()
