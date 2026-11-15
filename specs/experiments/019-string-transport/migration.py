"""Explicit M19 mappings shared by historical acceptance modes; production compiler only."""
import json, os, re, shutil
from pathlib import Path

def migrate(root,evidence,dist,tool,kind,cases):
    work=evidence/'m19-migrations';work.mkdir()
    helper=root/'specs/experiments/019-string-transport/MigrationProof.java'
    shutil.copy2(helper,work/helper.name)
    (work/'cases.tsv').write_text(''.join('\t'.join(row)+'\n' for row in cases))
    if kind=='m17':
        src=work/'dependency/src/demo/Text.java';src.parent.mkdir(parents=True)
        src.write_text('package demo;public final class Text{public static String read(){return null;}}')
        tool('javac','-proc:none','-d',work/'dependency/classes',src)
    jars=sorted((dist/'lib').glob('*.jar'));classes=work/'proof-classes'
    tool('javac','-proc:none','-cp',os.pathsep.join(map(str,jars)),'-d',classes,work/helper.name)
    tool('java','-cp',os.pathsep.join(map(str,[classes,*jars])),'org.eclipse.ceylon.fenix.jvm.MigrationProof',work,kind)
    ledger=[]
    for id,positive,negative in cases:
        for layout in ((0,4,5) if kind=='m16' else (0,)):
            for polarity in ('success','replacement'):
                folder=work/f'{id}-{polarity}'/('cli-original' if kind in ('m17','m18') else f'layout-{layout}');out=work/f'{id}-{polarity}-cli-{layout}'
                entry=(folder/'entry.txt').read_text()
                files=sorted(folder.rglob('*.ceylon'),reverse=kind in ('m17','m18') or bool(layout%2))
                expected_files=({'m13':{0:['bad.ceylon']},'m16':{0:['bad.ceylon','good.ceylon'],4:['alpha/0.ceylon','zeta/1.ceylon'],5:['zeta/2.ceylon','alpha/1.ceylon']}}.get(kind,{}).get(layout)
                                if kind in ('m13','m16') else ['app/z.ceylon','app/a.ceylon'])
                assert [f.relative_to(folder).as_posix() for f in files]==expected_files,(kind,layout,files)
                dependencies=['--java-dependency',work/'dependency/classes'] if kind=='m17' and polarity=='replacement' else []
                arguments=['-cp',dist/'lib/*',dist/'compile.java','--source-root',folder,'--entry',entry,'--out',out,*dependencies,*files]
                r=tool('java',*arguments,expected=0 if polarity=='success' else 1)
                if polarity=='success':
                    assert not r.stderr
                    r=tool('java','-cp',out/'classes','org.eclipse.ceylon.fenix.generated.Program')
                    assert r.stdout==('false\n' if kind in ('m17','m18') else '') and not r.stderr
                else:
                    assert not out.exists() and not r.stdout and 'Entry function not found' not in r.stderr
                    assert re.search(r':\d+:\d+: error:',r.stderr),r.stderr
                    assert ('nullable storage or exists narrowing' if kind=='m17' else 'Generic arguments require') in r.stderr
                ledger.append(dict(id=id+'-'+polarity,layout=layout,route='CLI',result='PASS',arguments=list(map(str,arguments)),operands=expected_files,java_dependency=bool(dependencies)))
        ledger.append(dict(id=id+'-success',route='API',layouts=2 if kind=='m13' else 6,result='PASS',execution='entry only; former negative remains dormant'))
        ledger.append(dict(id=id+'-replacement',route='API',layouts=2 if kind=='m13' else 6,result='PASS',boundary='physical null' if kind=='m17' else 'generic actual'))
    (work/'ledger.json').write_text(json.dumps(ledger,indent=2)+'\n')
