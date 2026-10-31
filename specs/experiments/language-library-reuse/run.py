"""JDK 25 probes, no source edits outside a fresh build evidence directory.
No stub classes, historical binaries, implicit sourcepath, or reference checkout.
"""
import argparse, collections, hashlib, json, os, pathlib, re, shutil, subprocess, time, uuid

HERE=pathlib.Path(__file__).resolve().parent
ROOT=HERE.parents[2]

def main():
    p=argparse.ArgumentParser(); p.add_argument('--snapshot',type=pathlib.Path,required=True)
    p.add_argument('--jdk',type=pathlib.Path,required=True); a=p.parse_args()
    snap=a.snapshot.resolve(); inventory=json.loads((snap/'inventory.json').read_text(encoding='utf-8'))
    for row in inventory['files']:
        assert hashlib.sha256((snap/row['path']).read_bytes()).hexdigest()==row['sha256'],row['path']
    out=ROOT/'build/experiments/language-library-reuse'/('run-'+time.strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
    out.mkdir(parents=True); (out/'empty').mkdir(); results=[]
    env=os.environ.copy()
    for k in ('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS'): env.pop(k,None)
    env['JAVA_HOME']=str(a.jdk.resolve())
    def command(name,args,timeout=120):
        started=time.monotonic()
        try:
            r=subprocess.run([str(x) for x in args],cwd=out,env=env,capture_output=True,timeout=timeout)
            code=r.returncode; stdout=r.stdout; stderr=r.stderr
        except subprocess.TimeoutExpired as e:
            code='timeout'; stdout=e.stdout or b''; stderr=e.stderr or b''
        (out/(name+'.stdout')).write_bytes(stdout); (out/(name+'.stderr')).write_bytes(stderr)
        row=dict(name=name,command=[str(x) for x in args],cwd=str(out),exit=code,
                 seconds=round(time.monotonic()-started,3),stdout_hex=stdout.hex(),
                 stderr_file=name+'.stderr',stdout_file=name+'.stdout')
        results.append(row); (out/'results.json').write_text(json.dumps(results,indent=2)+'\n',encoding='utf-8')
        print(name,code,round(time.monotonic()-started,2),flush=True)
        return code
    def tool(n): return a.jdk.resolve()/'bin'/(n+'.exe' if os.name=='nt' else n)
    command('version',[tool('java'),'-version'])
    src=out/'source'; src.mkdir()
    # Copy only declared inputs; preserve all original bytes and attribution.
    for row in inventory['files']:
        target=src/row['path']; target.parent.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(snap/row['path'],target)
    generated=[]
    for g in inventory['generators']:
        content=(src/g['input']).read_text(encoding='utf-8')
        for token,value in g['filters'].items(): content=content.replace('@'+token+'@',value)
        generated.append(dict(path=g['output'],matches_checked_in=content.replace('\r\n','\n')==
                              (src/g['output']).read_text(encoding='utf-8').replace('\r\n','\n')))
        (src/g['output']).write_text(content,encoding='utf-8')
    (out/'generation.json').write_text(json.dumps(generated,indent=2)+'\n',encoding='utf-8')
    def compile_set(name,files,cp=None):
        dest=out/name; dest.mkdir(); argfile=out/(name+'.args')
        args=['--release','25','-encoding','UTF-8','-proc:none','-implicit:none','-Xmaxerrs','10000',
              '-classpath',str(cp or out/'empty'),'-sourcepath',str(out/'empty'),
              '--module-path',str(out/'empty'),'-processorpath',str(out/'empty'),'-d',str(dest)]
        argfile.write_text('\n'.join('"'+str(x).replace('\\','/')+'"' for x in args+sorted(files))+'\n',encoding='utf-8')
        return command(name,[tool('javac'),'@'+str(argfile)]),dest
    metadata=list((src/'model/src/org/eclipse/ceylon/compiler/java/metadata').glob('*.java'))
    helpers=src/'language/runtime/org/eclipse/ceylon/compiler/java/language'
    foundation=metadata+list(helpers.glob('VariableBox*.java'))+list(helpers.glob('Getter*.java'))
    shutil.copyfile(HERE/'FoundationProbe.java',out/'FoundationProbe.java')
    status,classes=compile_set('foundation',foundation+[out/'FoundationProbe.java'])
    if status==0:
        command('foundation-run',[tool('java'),'-cp',classes,'FoundationProbe'])
        command('foundation-jdeps',[tool('jdeps'),'--print-module-deps',classes])
        notices=classes/'META-INF/licenses';notices.mkdir(parents=True)
        for original,name in [('language/LICENSE','language-LICENSE'),('model/LICENSE','model-LICENSE'),('dist/NOTICE','upstream-NOTICE')]:
            shutil.copyfile(src/original,notices/name)
        command('foundation-jar',[tool('jar'),'--create','--file',out/'foundation.jar','-C',classes,'.'])
    gradle=out/'gradle-foundation'; gradle.mkdir()
    (gradle/'settings.gradle').write_text("rootProject.name = 'library-foundation-probe'\n",encoding='utf-8')
    file_list=',\n'.join("'"+str(x).replace('\\','/').replace("'","\\'")+"'" for x in foundation)
    (gradle/'build.gradle').write_text("plugins { id 'java' }\nsourceSets.main.java.setSrcDirs([])\n"+
        "tasks.named('compileJava') { source files("+file_list+"); options.release = 25; options.encoding = 'UTF-8'; options.compilerArgs += ['-proc:none', '-implicit:none'] }\n"+
        "tasks.named('jar') { from('"+str(notices).replace('\\','/')+"') { into 'META-INF/licenses' } }\n",encoding='utf-8')
    command('gradle-foundation',[ROOT/('gradlew.bat' if os.name=='nt' else 'gradlew'),'-p',gradle,
                'clean','jar','--offline','--console=plain','--no-daemon'],180)
    # A genuine two-method extraction, explicitly not the boxed String class.
    string_text=(src/'language/runtime/ceylon/language/String.java').read_text(encoding='utf-8')
    extracted=[]
    for signature in ('public static long getSize(java.lang.String value)',
                      'public static boolean getEmpty(java.lang.String value)'):
        start=string_text.index(signature); brace=string_text.index('{',start); depth=1; end=brace+1
        while depth:
            if string_text[end]=='{': depth+=1
            elif string_text[end]=='}': depth-=1
            end+=1
        extracted.append(string_text[start:end])
    header=string_text[:string_text.index('package ')]
    leaf=out/'StringLeaf.java'; leaf.write_text(header+'package ceylon.language;\n'+
        '// Investigation extraction: getSize/getEmpty bodies unchanged; different class, no boxed API.\n'+
        'public class StringLeaf {\n'+'\n'.join(extracted)+'\n}\n',encoding='utf-8')
    leaf_probe=out/'StringLeafProbe.java'; leaf_probe.write_text('''public class StringLeafProbe {
      public static void main(String[] args) {
        String[] values={"", "abc", "a\\ud83d\\ude00b", "e\\u0301", "\\ud800", "a\\u0000b"};
        long[] sizes={0,3,3,2,1,3};
        for(int i=0;i<values.length;i++) {
          if(ceylon.language.StringLeaf.getSize(values[i])!=sizes[i]) throw new AssertionError();
          if(ceylon.language.StringLeaf.getEmpty(values[i])!=(i==0)) throw new AssertionError();
        }
        try { ceylon.language.StringLeaf.getSize(null); throw new AssertionError(); }
        catch(NullPointerException expected) {}
        System.out.println("String leaf: 6 Unicode/empty controls and null propagation passed");
      }
    }''',encoding='utf-8')
    leaf_status,leaf_classes=compile_set('string-leaf',[leaf,leaf_probe])
    if leaf_status==0: command('string-leaf-run',[tool('java'),'-cp',leaf_classes,'StringLeafProbe'])
    # First boundary: actual boxed String, not a rewritten static algorithm.
    compile_set('string-source',[src/'language/runtime/ceylon/language/String.java'],classes)
    # Expand to actual maintained/generated Java closure and model/common inputs.
    java=[x for base in ('language/runtime','model/src','common/src','langtools-classfile/src')
          for x in (src/base).rglob('*.java')]
    compile_set('all-java',java)
    # One mechanical modernization of an actual generator input, no fake types.
    template=src/inventory['generators'][0]['input']
    template.write_text(template.read_text(encoding='utf-8').replace('import javax.annotation.Generated;',
                        'import javax.annotation.processing.Generated;'),encoding='utf-8')
    for g in inventory['generators']:
        content=template.read_text(encoding='utf-8')
        for token,value in g['filters'].items(): content=content.replace('@'+token+'@',value)
        (src/g['output']).write_text(content,encoding='utf-8')
    compile_set('all-java-modern-generated',java)
    model_java=[x for base in ('model/src','common/src','langtools-classfile/src')
                for x in (src/base).rglob('*.java')]
    model_status,model_classes=compile_set('model-common',model_java)
    if model_status==0:
        command('model-common-jdeps',[tool('jdeps'),'--print-module-deps',model_classes])
        (out/'JdkProbe.java').write_text('public class JdkProbe { public static void main(String[] a) { System.out.println("host="+System.getProperty("java.version")+" legacy="+org.eclipse.ceylon.model.cmr.JDKUtils.jdk); } }',encoding='utf-8')
        command('jdk-detection',[tool('java'),'-cp',model_classes,out/'JdkProbe.java'])
    summary={}
    for name in ('string-source','all-java','all-java-modern-generated','model-common'):
        txt=(out/(name+'.stderr')).read_text(encoding='utf-8',errors='replace')
        symbols=sorted(set(re.findall(r'symbol:\s+(?:class|variable|method)\s+([^\r\n]+)',txt)))
        packages=sorted(set(re.findall(r'error: package (.+?) does not exist',txt)))
        summary[name]=dict(error_lines=txt.count('error:'),unresolved_symbol_labels=len(symbols),
                           symbols=symbols,missing_packages=packages)
    (out/'failures.json').write_text(json.dumps(summary,indent=2)+'\n',encoding='utf-8')
    # Public source-launch compiler, unchanged production backend, explicit compiler JARs.
    lib=ROOT/'cli/build/parser/lib'; jars=sorted(lib.glob('*.jar'))
    if len(jars)!=5: raise SystemExit('Stage the existing compiler first; expected five JARs')
    dist=out/'compiler'; dist.mkdir()
    for jar in jars: shutil.copyfile(jar,dist/jar.name)
    probe_sources=[]
    for name in ('FrontendProbe.java','LibraryModelProbe.java'):
        shutil.copyfile(HERE/name,out/name); probe_sources.append(out/name)
    probe_status,probe_classes=compile_set('frontend-probes',probe_sources,os.pathsep.join(str(x) for x in sorted(dist.glob('*.jar'))))
    if probe_status==0:
        probe_cp=str(probe_classes)+os.pathsep+str(dist/'*')
        command('frontend-cases',[tool('java'),'-cp',probe_cp,'FrontendProbe',out/'frontend-cases'],180)
        for backend in ('any','jvm'):
            command('library-model-'+backend,[tool('java'),'-cp',probe_cp,
                'org.eclipse.ceylon.compiler.typechecker.semantic.LibraryModelProbe',src/'language/src',out/('library-model-'+backend),backend],180)
    shutil.copyfile(ROOT/'cli/compile.java',dist/'compile.java')
    shutil.copyfile(ROOT/'examples/jvm/squares.ceylon',out/'scalar.ceylon')
    status=command('scalar-compile',[tool('java'),'-cp',str(dist/'*'),dist/'compile.java',
                    '--out',out/'scalar-app','--entry','run',out/'scalar.ceylon'])
    if status==0:
        command('scalar-runtime-coexistence',[tool('java'),'-cp',str(out/'scalar-app/classes')+os.pathsep+str(out/'foundation.jar'),
                                              'org.eclipse.ceylon.fenix.generated.Program'])
        command('scalar-jdeps',[tool('jdeps'),'--print-module-deps',out/'scalar-app/classes'])
    (out/'inputs.json').write_text(json.dumps(dict(revision=inventory['revision'],snapshot=str(snap),
        files=len(inventory['files']),foundation_sources=len(foundation),all_java_sources=len(java),
        scope='source copies only; no filesystem/network sandbox; no full-library success'),indent=2)+'\n',encoding='utf-8')
    artifacts=[dict(path=str(f.relative_to(out)).replace('\\','/'),sha256=hashlib.sha256(f.read_bytes()).hexdigest(),bytes=f.stat().st_size)
               for f in sorted(out.rglob('*')) if f.is_file() and f.suffix in ('.jar','.class')]
    (out/'artifacts.json').write_text(json.dumps(artifacts,indent=2)+'\n',encoding='utf-8')
    expected_failures={'string-source','all-java','all-java-modern-generated'}
    assert len(results)==21, 'A prerequisite failed or a probe did not run; inspect results.json'
    for result in results:
        assert result['exit']==(1 if result['name'] in expected_failures else 0),result
    assert (out/'foundation-run.stdout').read_text().strip()=='foundation: capture=42, nullable-reference, metadata=ok'
    assert (out/'foundation-jdeps.stdout').read_text().strip()=='java.base'
    assert (out/'model-common-jdeps.stdout').read_text().strip()=='java.base,java.logging'
    assert 'legacy=JDK7' in (out/'jdk-detection.stdout').read_text()
    assert 'files=223 backend=any errors=0' in (out/'library-model-any.stdout').read_text()
    assert 'files=223 backend=jvm errors=157' in (out/'library-model-jvm.stdout').read_text()
    assert 'PASS 8 semantic cases' in (out/'frontend-cases.stdout').read_text()
    assert (out/'scalar-runtime-coexistence.stdout').read_text()=='sum of squares: 55\ntrue\n-2\n-1\n'
    assert (out/'scalar-jdeps.stdout').read_text().strip()=='java.base'
    assert summary['all-java']['error_lines']==5932 and summary['all-java-modern-generated']['error_lines']==5916
    print('PASS 21 process outcomes, including three expected javac failures and the JVM-model diagnostic control')
    print(out)
if __name__=='__main__': main()
