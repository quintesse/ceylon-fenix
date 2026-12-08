import ceylon.language.meta { modules }
import ceylon.language.meta.declaration { Import, Module }
shared class LoopCalls() {
 shared Boolean every(Iterable<Integer?,Null> input, Integer limit) => input.every((Integer? n) => (n else 0) >= limit);
 shared Integer? find(Iterable<Integer?,Null> input, Integer limit) => input.find((Integer n) => n >= limit);
 shared Integer? findLast(Iterable<Integer?,Null> input, Integer limit) => input.findLast((Integer n) => n >= limit);
 shared Integer count(Iterable<Integer?,Null> input, Integer limit) => input.count((Integer? n) => (n else 0) >= limit);
 shared void each(Iterable<Integer?,Null> input, Integer bias) {
  input.each(void (Integer? n) { print((n else 0)+bias); });
 }
 shared String reduce(Iterable<Integer?,Null> input, String tag) {
  if (is String result = input.reduce<String>((String|Integer? prior, Integer? n) =>
        (if (is String previous = prior) then previous else tag) + (n else 0).string)) {
    return result;
  }
  return "none";
 }
 shared Integer? findLastArray(Array<Integer?> input, Integer limit) => input.findLast((Integer n) => n >= limit);
 shared Character? findLastString(String input, Character expected) => input.findLast((Character n) => n == expected);
 shared Module[] modulesList() => modules.list;
 shared Import[] dependencies(Module input) => input.dependencies;
}
