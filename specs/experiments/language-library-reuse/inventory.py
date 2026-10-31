"""Pinned, read-only source acquisition and machine-readable investigation inventory.

Run from the Fenix root. Snapshot creation reads git objects, never builds the
reference checkout. Subsequent run.py consumes only this explicit snapshot.
"""
import argparse, collections, hashlib, json, pathlib, re, subprocess, xml.etree.ElementTree as ET

REV = '060c4faecbcf0f334565832354683b4bb1d31e2c'
ROOTS = ('language/src/', 'language/runtime/', 'language/template/', 'model/src/',
         'common/src/', 'langtools-classfile/src/')
REFS = ('language/build.xml', 'language/language.gradle', 'language/LICENSE',
        'model/LICENSE', 'common/LICENSE', 'langtools-classfile/LICENSE',
        'compiler-java/LICENSE', 'compiler-java/NOTICE', 'dist/NOTICE',
        'LICENSE-ASL', 'LICENSE-GPL-CP', 'LICENSE-LGPL')

GROUPS = {
 'native-java': ('language', 'library implementation and ABI', 'language/LICENSE', 'metadata; generated Ceylon classes/helpers; descriptors; Util'),
 'runtime-helpers': ('language', 'compiler emission/ABI and library implementation', 'language/LICENSE', 'generated core/impl; descriptors; some metamodel; 8 template outputs'),
 'metamodel-java': ('language', 'reflection/reification', 'language/LICENSE', 'generated meta/core; model loader; explicit module registration seam'),
 'reification-loader-java': ('language', 'reification and legacy integration seams', 'language/LICENSE', 'Metamodel; model loader; artifact and classloader contracts'),
 'serialization-java': ('language', 'serialization ABI', 'language/LICENSE', 'generated serialization/core; metadata'),
 'java-collection-wrappers': ('language', 'library implementation/Java collection conversion', 'language/LICENSE', 'generated collections/Entry; native carriers; descriptors'),
 'ide-launcher-excluded': ('language', 'optional IDE integration, excluded from target', 'language/LICENSE', 'Util.loadModule; local IDE launch layout'),
 'array-template': ('language', 'build tooling', 'language/LICENSE', 'language/build.xml filtersets; maintained template -> eight wrapper sources'),
 'metadata': ('model', 'compiler emission/ABI and reflection metadata', 'model/LICENSE', 'JDK annotation APIs'),
 'semantic-model': ('model', 'semantic analysis and runtime reification', 'model/LICENSE', 'common; model utility relationships'),
 'binary-model-loader': ('model', 'binary metadata interpretation/reflection', 'model/LICENSE', 'semantic model; common; artifact contracts; old classfile reader'),
 'model-integration': ('model', 'local artifact contracts plus obsolete JDK/classloader integration', 'model/LICENSE', 'common; six checked-in JDK package lists'),
 'common': ('common', 'shared utilities; broader than minimal runtime closure', 'common/LICENSE', 'JDK; checked-in version/resources'),
 'old-classfile-reader': ('langtools-classfile', 'legacy classfile infrastructure; replace for target', 'langtools-classfile/LICENSE', 'JDK; Oracle GPLv2 plus Classpath Exception source headers'),
 'license-build-reference': ('mixed', 'build/provenance reference only', 'per-file', 'none'),
}

def enrich(doc):
    groups={}
    for row in doc['files']:
        g=row['group']
        owner,role,license_file,inputs=GROUPS.get(g,('language','Ceylon declarations and generated JVM implementation',
            'language/LICENSE','Ceylon frontend/backend; metadata; native selection; generated interface/annotation helpers'))
        groups[g]=dict(owner=owner,role=role,license_file=license_file,build_inputs=inputs,
            count=doc['counts'][g],runtime_role=role,
            status='reference/excluded' if g in ('license-build-reference','ide-launcher-excluded','old-classfile-reader') else 'candidate for reuse, not imported')
        row['owner']=owner;row['license_file']=license_file;row['role']=role
        if row['path'].startswith('language/src/'):
            row['package']=str(pathlib.PurePosixPath(row['path']).parent.relative_to('language/src')).replace('/','.')
        row['status_method']='lexical source hint, not native backend selection proof'
        row['generator_input']=next((x['input'] for x in doc['generators'] if x['output']==row['path']),None)
    doc['groups']=groups
    return doc

def group(path):
    if path.startswith('language/src/'):
        return 'ceylon:' + str(pathlib.PurePosixPath(path).parent.relative_to('language/src')).replace('/', '.')
    if path.startswith('language/template/'): return 'array-template'
    if path.startswith('language/runtime/ceylon/'): return 'native-java'
    if '/runtime/metamodel/' in path: return 'metamodel-java'
    if '/runtime/model/' in path: return 'reification-loader-java'
    if '/runtime/serialization/' in path: return 'serialization-java'
    if '/runtime/ide/' in path: return 'ide-launcher-excluded'
    if '/wrapping/' in path: return 'java-collection-wrappers'
    if path.startswith('language/runtime/'): return 'runtime-helpers'
    if '/compiler/java/metadata/' in path: return 'metadata'
    if path.startswith('model/src/'):
        if '/model/typechecker/' in path: return 'semantic-model'
        if '/model/loader/' in path: return 'binary-model-loader'
        return 'model-integration'
    if path.startswith('common/'): return 'common'
    if path.startswith('langtools-classfile/'): return 'old-classfile-reader'
    return 'license-build-reference'

def main():
    p = argparse.ArgumentParser(); p.add_argument('--legacy', type=pathlib.Path, required=True)
    p.add_argument('--snapshot', type=pathlib.Path, required=True)
    p.add_argument('--inventory', type=pathlib.Path, required=True); a=p.parse_args()
    if a.snapshot.exists(): raise SystemExit('Use a new snapshot directory; existing evidence is never replaced')
    def git(*args): return subprocess.check_output(['git','-C',str(a.legacy),*args])
    assert git('rev-parse',REV).decode().strip()==REV
    names=git('ls-tree','-r','--name-only',REV).decode().splitlines()
    selected=[n for n in names if n.startswith(ROOTS) or n in REFS]
    rows=[]
    for name in selected:
        data=git('show',REV+':'+name); dst=a.snapshot/name
        dst.parent.mkdir(parents=True,exist_ok=True); dst.write_bytes(data)
        source=data.decode('utf-8',errors='replace'); pkg=re.search(r'^package\s+([\w.]+)\s*;',source,re.M)
        spdx=re.search(r'SPDX-License-Identifier:\s*([^\r\n*]+)',source)
        rows.append(dict(path=name,sha256=hashlib.sha256(data).hexdigest(),bytes=len(data),
            group=group(name),package=pkg.group(1) if pkg else str(pathlib.PurePosixPath(name).parent).replace('/','.'),
            language=pathlib.Path(name).suffix.lstrip('.'),
            status='template-derived' if 'THIS IS A GENERATED FILE' in source else
                   'native-header-or-body' if re.search(r'\bnative\b',source) and name.endswith('.ceylon') else 'maintained',
            license_header=spdx.group(1).strip() if spdx else 'inspect component license/header',
            lines=source.count('\n')))
    build=ET.parse(a.snapshot/'language/build.xml')
    gen=[]
    for c in build.findall(".//target[@name='generate.sources.java']/copy"):
        gen.append(dict(input='language/'+c.attrib['file'],output='language/'+c.attrib['tofile'],
                        filters={f.attrib['token']:f.attrib['value'] for f in c.findall('./filterset/filter')}))
    selection=build.find(".//target[@name='ceylon.language.java']/ceylon-compile/files")
    excludes=[x.attrib['name'] for x in selection.findall('exclude')]
    doc=dict(revision=REV,method='git object bytes; all tracked source/resources in stated roots, not a transitive minimal closure',
             roots=ROOTS,counts=dict(collections.Counter(r['group'] for r in rows)),
             generators=gen,native_ceylon_exclusions=excludes,files=rows)
    enrich(doc)
    a.inventory.parent.mkdir(parents=True,exist_ok=True)
    a.inventory.write_text(json.dumps(doc,indent=2)+'\n',encoding='utf-8')
    (a.snapshot/'inventory.json').write_text(json.dumps(doc,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(dict(files=len(rows),counts=doc['counts'],generators=len(gen),native_exclusions=len(excludes)),indent=2))
if __name__=='__main__': main()
