"""Summarize actual frontend edges/features and a source-anchored mixed-build graph.
No dependency inference from directory names. Curated group edges are not a
complete symbol resolver; semantic edges are the emitted Member/Type references.
"""
import argparse, collections, csv, json, pathlib

def scc(nodes, edges):
    graph={n:set() for n in nodes}
    for a,b in edges:
        if a in graph and b in graph: graph[a].add(b)
    index={}; low={}; stack=[]; on=set(); result=[]
    def visit(v):
        index[v]=low[v]=len(index); stack.append(v); on.add(v)
        for w in sorted(graph[v]):
            if w not in index: visit(w); low[v]=min(low[v],low[w])
            elif w in on: low[v]=min(low[v],index[w])
        if low[v]==index[v]:
            component=[]
            while True:
                w=stack.pop(); on.remove(w); component.append(w)
                if w==v: break
            result.append(sorted(component))
    for n in sorted(graph):
        if n not in index: visit(n)
    return sorted(result,key=lambda c:(-len(c),c))

def main():
    p=argparse.ArgumentParser();p.add_argument('--run',type=pathlib.Path,required=True)
    p.add_argument('--out',type=pathlib.Path,required=True);a=p.parse_args();a.out.mkdir(parents=True,exist_ok=True)
    def write(name,data): (a.out/name).write_text(json.dumps(data,indent=2)+'\n',encoding='utf-8')
    features=collections.defaultdict(dict)
    with (a.run/'library-model-any/ast-features.tsv').open(encoding='utf-8') as f:
        for r in csv.DictReader(f,delimiter='\t'): features[r['source']][r['node_kind']]=int(r['count'])
    edges=[]
    with (a.run/'library-model-any/semantic-edges.tsv').open(encoding='utf-8') as f:
        for line in f:
            r=line.rstrip('\n').split('\t')
            if r[0]=='from':continue
            edges.append(dict(source=r[0],target=r[1],symbol=r[2]))
    components=scc(features,[(e['source'],e['target']) for e in edges])
    write('semantic-graph.json',dict(evidence='Executed real frontend, backend ANY; member/type nodes only, not Java linkage or a complete native-body graph',
        nodes=len(features),symbol_edges=len(edges),unique_file_edges=len(set((e['source'],e['target']) for e in edges)),
        strongly_connected_components=components,edges=edges))
    totals=collections.Counter(); file_counts=collections.Counter()
    for kinds in features.values(): totals.update(kinds);file_counts.update(kinds.keys())
    write('features.json',dict(evidence='Parser AST counts, all native branches including JS; these are upper bounds, not minimal JVM requirements',
        node_totals=dict(totals),source_file_coverage=dict(file_counts),per_source=features))
    # Paths/symbols checked directly in the pinned source; arrows mean requires.
    E=[
      ('native-java','generated-core','String.java implements SearchableList<Character>; startsWith -> List$impl.startsWith', 'language/runtime/ceylon/language/String.java:53,1214'),
      ('generated-core','native-java','List startsWith compares elements; Iterable iteration and numeric operations use native carriers', 'language/src/ceylon/language/List.ceylon; Iterable.ceylon'),
      ('native-java','generated-impl','StringIterator extends BaseIterator; Array extends generated protocol bases', 'language/runtime/ceylon/language/String.java:1157; language/src/ceylon/language/impl/bases.ceylon'),
      ('generated-impl','generated-core','BaseIterable satisfies Iterable, BaseIterator satisfies Iterator', 'language/src/ceylon/language/impl/bases.ceylon:11'),
      ('native-java','descriptors','String.$TypeDescriptor$ = TypeDescriptor.klass(String.class)', 'language/runtime/ceylon/language/String.java:68'),
      ('generated-core','descriptors','Generated reified classes and interface helpers carry TypeDescriptor arguments', 'compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/expression/literal/SequenceLiteral.src'),
      ('descriptors','metamodel-java','Class.toType and Tuple.toType call Metamodel.getProducedType', 'language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.java:331,553'),
      ('metamodel-java','generated-meta','Static TD_ClosedTypeOfAnything references meta.model.Type and Anything', 'language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.java:159'),
      ('generated-meta','generated-core','Type/ClassModel declaration bounds use Anything, Sequential, annotation types', 'language/src/ceylon/language/meta/model/ClassModel.ceylon'),
      ('metamodel-java','runtime-loader','static resetModuleManager -> RuntimeModuleManager.prepareForTypeChecking', 'language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.java:171,189'),
      ('runtime-loader','metamodel-java','cachedIs -> Metamodel.getTypeDescriptor', 'language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/RuntimeModuleManager.java:221'),
      ('runtime-loader','binary-model','RuntimeModelLoader extends ReflectionModelLoader', 'language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/RuntimeModelLoader.java:44'),
      ('binary-model','semantic-model','AbstractModelLoader constructs/completes real Type/Declaration models', 'model/src/org/eclipse/ceylon/model/loader/AbstractModelLoader.java'),
      ('binary-model','local-artifact-contracts','CachedTOCJars.addJar and contents consume ArtifactResult/ContentAwareArtifactResult', 'model/src/org/eclipse/ceylon/model/loader/impl/reflect/CachedTOCJars.java:61,224'),
      ('binary-model','old-classfile-reader','ClassFileUtil interprets relocated classfile annotations', 'model/src/org/eclipse/ceylon/model/loader/ClassFileUtil.java:12'),
      ('runtime-loader','legacy-module-hook','findModuleForClass calls CeylonModuleClassLoader.registerInMetaModel/load; wait path', 'language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/RuntimeModelLoader.java:170'),
      ('runtime-helpers','generated-core','AbstractCallable uses Callable/Sequential/empty_; Util.apply packages arguments', 'language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractCallable.java:13; Util.java:1614'),
      ('native-java','runtime-helpers','String methods build AbstractCallable/StringTokens and use Util', 'language/runtime/ceylon/language/String.java'),
      ('generated-core','runtime-helpers','Iterable.map comprehension/closures use AbstractCallable/AbstractIterable', 'language/src/ceylon/language/Iterable.ceylon:404; compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/structure/reified/Callable.src'),
      ('runtime-helpers','metamodel-java','Util.isReified/loadModule forwards runtime type/registration work', 'language/runtime/org/eclipse/ceylon/compiler/java/Util.java'),
      ('runtime-helpers','generated-impl','Util.rethrow -> impl.rethrow_; AbstractIterable extends BaseIterable', 'language/runtime/org/eclipse/ceylon/compiler/java/Util.java:1582'),
      ('generated-serialization','generated-core','DeserializationContext/SerializationContext use core classes and collections', 'language/src/ceylon/language/serialization'),
      ('generated-serialization','native-java','serialization.PartialImpl is substituted with real Java implementation', 'language/build.xml:543'),
      ('native-java','generated-serialization','PartialImpl implements Partial and uses Deconstructor/serialization types', 'language/runtime/ceylon/language/serialization/PartialImpl.java'),
      ('native-java','metadata','@Ceylon/@TypeInfo/@TypeParameters retained in classfiles', 'language/runtime/ceylon/language/String.java:39'),
      ('binary-model','metadata','loadCompiledModule and model completion read Ceylon annotations', 'model/src/org/eclipse/ceylon/model/loader/AbstractModelLoader.java'),
      ('generated-core','jvm-native-inputs','process JVM body calls System/BufferedReader; Contextual uses ThreadLocal', 'language/src/ceylon/language/process.ceylon:131; Contextual.ceylon:71'),
      ('array-template','native-java','Generated array wrappers call Array and descriptors', 'language/template/org/eclipse/ceylon/compiler/java/language/PrimitiveArray.java'),
      ('java-collection-wrappers','generated-core','Wrappings builds Entry, wrapped Set/Map/Iterable views', 'language/runtime/org/eclipse/ceylon/compiler/java/wrapping/Wrappings.java'),
    ]
    ns=sorted({x for e in E for x in e[:2]})
    def category(target):
        if target in ('metadata','runtime-helpers'): return 'compiler emission/ABI'
        if target in ('descriptors','metamodel-java','runtime-loader','binary-model','semantic-model','generated-meta'): return 'reflection/reification'
        if target in ('legacy-module-hook','old-classfile-reader'): return 'obsolete infrastructure to replace'
        if target=='local-artifact-contracts': return 'local lookup seam, presently legacy contracts'
        return 'library implementation'
    write('build-graph.json',dict(evidence='Curated source-anchored group dependency graph, not exhaustive symbol graph',
        nodes=ns,edges=[dict(source=s,target=t,reason=r,anchor=a,dependency_class=category(t)) for s,t,r,a in E],
        strongly_connected_components=scc(ns,[(s,t) for s,t,_,_ in E])))
    print(json.dumps(dict(semantic_nodes=len(features),symbol_edges=len(edges),scc_sizes=[len(x) for x in components],
        group_nodes=len(ns),group_edges=len(E),group_scc_sizes=[len(c) for c in scc(ns,[(s,t) for s,t,_,_ in E])]),indent=2))
if __name__=='__main__':main()
