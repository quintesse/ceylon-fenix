shared class SummaryCalls(Integer bias) {
    shared Map<String,Integer?> totals(Iterable<Integer,Null> source)
        => source.summarize<String,Integer?>(
            (Integer element) => if (element==0) then null else if (element>0) then "pos" else "neg",
            (Integer? partial, Integer element) => if (element==9) then null else (partial else bias) + element);
    shared Map<String,Integer?> first(Iterable<String->Integer?,Null> source)
        => map<String,Integer?>(source);
    shared Map<String,Integer?> chosen(Iterable<String->Integer?,Null> source)
        => map<String,Integer?>(source, (Integer? earlier, Integer? later)
            => (earlier else 0)*10 + (later else bias));
    shared Map<String,Character?> collect(Iterable<Character,Null> input)
        => input.summarize<String,Character?>((Character e) => "bucket",
            (Character? prior, Character e) => if (e=='z') then null else e);
    shared Map<String,Integer> existsTotal(Iterable<Integer,Null> input)
        => input.summarize<String,Integer>((Integer e) => "bucket",
            (Integer? prior, Integer e) => if (exists prior) then prior+e else e);
    shared Map<String,Integer> arrayTotal(Array<Integer> input)
        => input.summarize<String,Integer>((Integer e) => "bucket",
            (Integer? prior, Integer e) => if (exists prior) then prior+e else e);
    shared Map<String,Integer> sizedTotal(Integer count)
        => Array<Integer>.ofSize(count, 7).summarize<String,Integer>((Integer e) => "bucket",
            (Integer? prior, Integer e) => if (exists prior) then prior+e else e);
}
