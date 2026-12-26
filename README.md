# NLP4J OpenNLP Japanese

Japanese morphological analysis and dependency parsing in one Java process,
using Apache OpenNLP, UniDic CWJ 3.1.1 and the trained UD Japanese-GSD model.

## Features

- Morphological analysis with OpenNLP's LatticeTokenizer.
- User-defined terms from Java, native MeCab-compatible CSV or NLP4J JSONL.
- Canonical spellings and aliases using reusable NLP4J Dictionary and DictionaryEntry objects.
- UniDic POS to Universal POS mapping with configurable sahen policy.
- Optional numeric token merging before dependency parsing.
- Dependency parsing with the feedforward model trained on UD Japanese-GSD.
- Native OpenNLP Morpheme, DependencyTree, DependencySample and Document APIs.
- CoNLL-U export, console tree and nested XML output.
- Sentence-local analyses with original text offsets.

```mermaid
flowchart TD
    A[Japanese text] --> B[OpenNLP LatticeTokenizer]
    C[UniDic CWJ] --> B
    D[NLP4J Dictionary and aliases] --> U[UniDic user lexicon]
    U --> B
    B --> E[Raw morphemes and UPOS]
    E --> P[Optional numeric token merging]
    P --> F[OpenNLP DependencyParser]
    G[Model trained on UD Japanese-GSD] --> F
    F --> H[OpenNLP DependencyTree]
    E --> I[Analysis result]
    P --> I
    H --> I
    I --> J[OpenNLP Document]
    I --> K[CoNLL-U]
```

By default the analyzer passes the exact morpheme boundaries selected by the
lattice to the dependency parser. Optional numeric token merging adapts the
parser input without changing the original UniDic morphemes, preserving
native OpenNLP types and UniDic feature lists. Conversion to NLP4J KeywordWithDependency and PatternMatcher
integration belong in a separate adapter; this library has no nlp4j-core dependency.

## Maven

Java 21 or later is required. Build using Maven 3.9.x.

```shell
mvn clean install
```

For a consumer project after local installation (or after publishing):

```xml
<dependency>
    <groupId>org.nlp4j</groupId>
    <artifactId>nlp4j-opennlp-ja</artifactId>
    <version>0.1.0.0</version>
</dependency>
```

The OpenNLP runtime, NLP4J Dictionary, UniDic adapter and GSD model are
regular Maven dependencies and are resolved transitively for consumers.
The source ZIP contains no downloaded dictionaries, model binaries or build output.
Model binaries are obtained via Maven Central. UniDic data is installed separately.

## Dictionary installation and JVM options

Run with these JVM options (Eclipse: Run Configurations → Arguments → VM arguments).

```text
-Xmx8g -Dopennlp.max.matrix.cells=240452888
```

The cell limit is required for UniDic CWJ 3.1.1. Use an appropriate heap for the
available machine. Installation downloads about 526 MiB and prepares about
3.7 GiB of dictionary files. Allow at least 5 GiB of free disk space.

By default the library reads an existing dictionary without network access.
Explicitly call `Unidic.install()` or set `installIfMissing(true)` to allow a download.
For offline installation:

```java
Unidic.install(Path.of("unidic-cwj-3.1.1.zip"));
```

Download location: [NLP4J data mirror](https://data.nlp4j.org/dictionary/ja/unidic/).
The cache root follows the existing UniDic adapter: `-Dnlp4j.home=PATH`, then
`NLP4J_HOME`, then `${user.home}/.nlp4j`. Its versioned cache is
`dictionary/ja/unidic/3.1.1`. Reuse the same analyzer instance across sentences
to avoid reloading the large dictionary and parser model.

## Basic API

```java
import nlp4j.opennlp.ja.JapaneseAnalyzer;
import opennlp.tools.depparse.DependencyTree;
import opennlp.tools.tokenize.lattice.Morpheme;
import java.util.List;

// Inside a method that throws IOException
var analyzer = JapaneseAnalyzer.builder()
        .installIfMissing(true)
        .build();
var result = analyzer.analyze("私は本を読みます。");

List<Morpheme> morphemes = result.morphemes();
DependencyTree tree = result.dependencyTree();
System.out.print(result.toConllu());
//# text = 私は本を読みます。
//1	私	私-代名詞	PRON	代名詞	_	5	nsubj	_	SpaceAfter=No
//2	は	は	ADP	助詞-係助詞	_	1	case	_	SpaceAfter=No
//3	本	本	NOUN	名詞-普通名詞-一般	_	5	obj	_	SpaceAfter=No
//4	を	を	ADP	助詞-格助詞	_	3	case	_	SpaceAfter=No
//5	読み	読む	VERB	動詞-一般	_	0	root	_	SpaceAfter=No
//6	ます	ます	AUX	助動詞	_	5	aux	_	SpaceAfter=No
//7	。	。	PUNCT	補助記号-句点	_	5	punct	_	_

```

The feedforward GSD model is the default. To select the other bundled model:

```java
var analyzer = JapaneseAnalyzer.builder()
        .dependencyParser(nlp4j.model.ja.dependency.gsd.JapaneseGsdModel.createMaximumEntropyParser())
        .build();
```

For morphology only, use `JapaneseAnalyzer.builder().dependencyParsing(false).build()`.
No parser is loaded. The dependencyTree is null and dependencySample is empty.
Blank input produces no tokens and no tree. CoNLL-U-style export of morphology-only
results uses underscores for unavailable HEAD and DEPREL.

## Numeric token post-processing

UniDic may return an Arabic numeral as several short-unit morphemes,
for example `1` and `00` in `100年`, or `３` and `０` in `３０年間`.
The GSD parser can instead receive a single numeric token when this option
is enabled.

```java
var analyzer = JapaneseAnalyzer.builder()
        .mergeNumericTokens(true)
        .build();

var result = analyzer.analyze("100年前に作られた道具。");
System.out.println(result.rawTokens());       // Original token boundaries
System.out.println(result.analysisTokens());  // Parser input
System.out.print(result.toConllu());
```

The rule is deliberately narrow: combine consecutive tokens only if each is
tagged `NUM`, each consists exclusively of ASCII or fullwidth digits, and
their source spans touch. A merged token retains the exact surface and
combined offsets; its lemma uses ASCII digits (leading zeros are preserved).
Already intact numbers and all other tokens are unchanged. A merged token
inherits XPOS when all constituent XPOS tags agree, otherwise uses `_`.

| Original tokens | Analysis tokens | Merged lemma |
| --- | --- | --- |
| 1 / 00 | 100 | 100 |
| ３ / ０ | ３０ | 30 |
| ０ / 0 / １ | ０0１ | 001 |
| 3 / (space) / 0 | 3 / 0 | Not merged |
| 3 / . / 5 | 3 / . / 5 | Not merged |
| 三 / 十 | 三 / 十 | Not merged |
| ３ / ０ / 年 | ３０ / 年 | 30 |

This option defaults to false and also works with `dependencyParsing(false)`.
It runs **after** UPOS mapping and **before** dependency parsing, without
modifying the source string, dictionary, or native lattice morpheme features.
Parser input, result token IDs, UPOS, lemmas, offsets and all dependency
output formats refer to the same post-processed sequence.

When merging is enabled, `morphemes()` (also `rawMorphemes()`) and
`rawTokens()` may be longer than `analysisTokens()`. Use `analysisTokens()`
when iterating by dependency tree indices. No synthetic native morpheme
features are generated. Decimal separators, signs, counters and kanji
numerals are outside the scope of this rule. Merging reflects a tokenization
choice, not a guarantee of improved dependency accuracy.

The lightweight `nlp4j.tokenize.Token`, `TokenPostProcessor` and
`NumericTokenMerger` (the last two in `nlp4j.tokenize.postprocess`) have
no OpenNLP or UniDic dependencies, so the rule can be reused by other
analysis pipelines. No XML/JSON rule language is needed for this feature.

## User dictionaries

Register terms before building the analyzer. All three methods below use the
same output tokenization and UPOS as parser input.

**Builder**

```java
var analyzer = JapaneseAnalyzer.builder()
        .addWord("自然言語処理", "シゼンゲンゴショリ")
        .addWord("米騒動", "コメソウドウ")
        .build();
```

**CSV**

```java
var analyzer = JapaneseAnalyzer.builder()
        .addCsv(Path.of("examples/user.csv"))
        .build();
```

**JSONL**

```java
var analyzer = JapaneseAnalyzer.builder()
        .addJsonl(Path.of("examples/user.jsonl"))
        .build();
```

The add methods can be combined. For advanced features such as reading from
InputStream, custom default word costs or custom UniDic fields, construct an
`UnidicUserDictionary` using the existing adapter. Pass it via
`JapaneseAnalyzer.builder().userDictionary(users)`. This prebuilt dictionary
option is separate from the convenience add methods.

The base cache is unchanged. The UniDic adapter loads user entries in a temporary
directory using hard links where supported, with a file-copy fallback (allow about
4 GiB of extra space on such systems). The temporary files are removed on normal
completion. Reload the analyzer to change dictionary entries.

User dictionary selection follows the lattice's word and connection costs.
It cannot guarantee that a registered term will always be selected.
User-defined compounds may differ from UD's short-unit tokenization and can
affect parsing quality. Evaluate accuracy on your own domain.

## Alternate spellings (aliases)

The engine-independent data model comes from the published
[nlp4j-dictionary](https://repo1.maven.org/maven2/org/nlp4j/nlp4j-dictionary/0.1.0.0/)
artifact. The UniDic adapter converts canonical spellings and aliases to native
user lexicon rows. The analyzer does not define another dictionary format.

**Convenience Builder**

```java
var analyzer = JapaneseAnalyzer.builder()
        .addWordWithAliases("日本IBM", "日本アイ・ビー・エム", "日本アイビーエム", "日本ＩＢＭ")
        .build();
```

The first argument is the canonical spelling. This method enables alias
expansion and uses the same default noun (NOUN) settings as addWord.
Use a DictionaryEntry to specify the proper-noun UPOS (PROPN), reading,
or an explicit canonical lemma.

**Shared NLP4J Dictionary (UTF-8 JSONL)**

In `examples/aliases.jsonl`:

```json
{"surface":"日本IBM","lemma":"日本IBM","upos":"PROPN","reading":"ニホンアイビーエム","aliases":["日本アイ・ビー・エム","日本アイビーエム","日本ＩＢＭ"]}
```

```java
import nlp4j.dictionary.Dictionary;
import java.nio.file.Path;

var dictionary = Dictionary.load(Path.of("examples/aliases.jsonl"));
var analyzer = JapaneseAnalyzer.builder()
        .addDictionary(dictionary)
        .expandAliases(true)
        .build();
```

The same file can be loaded by `addJsonl(Path.of("examples/aliases.jsonl"))`
with `expandAliases(true)`.

**Shared NLP4J DictionaryEntry (Java)**

```java
import nlp4j.dictionary.DictionaryEntry;

var entry = DictionaryEntry.builder()
        .surface("日本IBM")
        .lemma("日本IBM")
        .upos("PROPN")
        .reading("ニホンアイビーエム")
        .alias("日本アイ・ビー・エム")
        .alias("日本アイビーエム")
        .alias("日本ＩＢＭ")
        .build();
var analyzer = JapaneseAnalyzer.builder()
        .addEntry(entry)
        .expandAliases(true)
        .build();
```

The API uses the existing UniDic adapter's alias expansion. Each registered
spelling has the same lemma (the explicit lemma, or the entry's canonical
surface when no lemma is specified). The original surface, UTF-16 offsets and
dependency parser input for the registered spelling remain unchanged.

| Surface | Lemma |
| --- | --- |
| 日本IBM | 日本IBM |
| 日本アイ・ビー・エム | 日本IBM |
| 日本アイビーエム | 日本IBM |
| 日本ＩＢＭ | 日本IBM |

```java
var result = analyzer.analyze("日本アイ・ビー・エムが発表した。");
System.out.println(result.tokens()[0]); // 日本アイ・ビー・エム
System.out.println(result.lemma(0));   // 日本IBM
System.out.print(result.toConllu());
```

These examples assume the user-defined spelling is selected as one token.
Alias registration participates in the ordinary lattice search; it does
not guarantee a match for every context, and does not perform substring
replacement, case-folding or automatic Unicode normalization. Avoid conflicting
aliases in different entries when a unique canonical spelling is required.
A token's lemma is a lexical value, not a separate entity identifier.

Alias expansion is disabled by default for backward compatibility.
`expandAliases(true)` enables it for all registered entries, and
`addWordWithAliases` also enables it. A later `expandAliases(false)` disables it
again. The add methods can be combined with `addWord`, `addCsv` and `addJsonl`.
They cannot be mixed with `userDictionary(UnidicUserDictionary)`; configure
aliases on a prebuilt user dictionary before passing it in.

## OpenNLP result and offsets

`analyze(text)` expects one sentence. `analyzeText(text)` uses the JDK Japanese
sentence BreakIterator and returns a list of sentence results. Its segmentation
is a baseline, especially for quotations, abbreviations and mixed-language text.
Provide sentence boundaries yourself when more control is needed.

- `morphemes()` and `rawMorphemes()` retain native features, unknown flags, and sentence-local spans.
- `rawTokens()` exposes original tokens with mapped UPOS; `analysisTokens()` exposes the post-processed sequence.
- `upos()` is the immutable UPOS list aligned with `analysisTokens()`.
- `lemma(i)` and `lemmas()` expose lemmas, including canonical spellings
  of registered aliases and ASCII digits for merged numbers. An unavailable
  lemma is returned as `_`.
- `dependencyTree()` is the native OpenNLP tree. Token and head indices are
  zero-based, with -1 for the root head.
- `dependencySample()` returns an Optional containing the native sample when parsed.
- `startOffset()` and `absoluteSpan(i)` locate tokens in the original text.
  Offsets are Java UTF-16 code units.
- `toConllu()` converts indices to one-based IDs and head 0 for the root.
  The lemma is taken from UniDic feature index 7 for unchanged tokens; merged
  numeric tokens use the ASCII digit string.
  Morphological FEATS and enhanced dependencies are not inferred.
- `toDocument()` creates a native sentence-local OpenNLP Document with standard
  SENTENCES, TOKENS and POS_TAGS layers, plus `JapaneseLayers.MORPHEMES`
  (raw), `JapaneseLayers.ANALYSIS_TOKENS` (post-processed), and
  `JapaneseLayers.DEPENDENCIES` when a tree is available.
  POS_TAGS contains UPOS. The tree uses indices into TOKENS and ANALYSIS_TOKENS.

An analyzer serializes calls to its parser and tokenizer. If passing a custom
tokenizer or parser, do not share those instances across independently concurrent
analyzers without ensuring their thread safety. The builder and standard result
objects do not require any NLP4J-specific Document implementation.

## Dependency tree and XML output

For a parsed sentence, print either format directly from the result.

```java
var result = analyzer.analyze("私は本を読みます。");
System.out.print(result.toTree());
System.out.print(result.toXml());
```

Example console tree:

```text
読み [VERB] (root)
├── 私 [PRON] (nsubj)
│   └── は [ADP] (case)
├── 本 [NOUN] (obj)
│   └── を [ADP] (case)
├── ます [AUX] (aux)
└── 。 [PUNCT] (punct)
```

The same hierarchy is available as nested XML. Each token is a child of
its governing token. The `id` attribute preserves the original one-based
token ID. `surface`, `lemma`, `upos` and `relation` hold the input word,
lexical form, tag and dependency label. The sentence text is included when
available. For example, a merged fullwidth number has `surface="３０"` and
`lemma="30"`; a registered alias can have `surface="日本アイ・ビー・エム"`
and `lemma="日本IBM"`.
XML special characters and attribute whitespace are escaped.

The independent formatter also works with native OpenNLP dependency samples
without any Japanese dictionary data.

```java
import nlp4j.opennlp.depparse.DependencyTreeFormatter;

var sample = result.dependencySample().orElseThrow();
String tree = DependencyTreeFormatter.toTree(sample);
String xml = DependencyTreeFormatter.toXml(sample, result.text(), result.lemmas());
```

The one-argument `toXml(sample)` omits the original text because
DependencySample does not store exact source whitespace. Both original
formatter overloads omit the lemma attribute; supply lemmas explicitly to
include them, as in the example above. The formatter
expects UPOS tags and preserves the supplied labels. Siblings appear in
original token order. These XML and tree formats are presentation formats;
the native dependency tree remains the authoritative analysis.
They require a nonempty dependency sample. Calling `result.toTree()` or
`result.toXml()` on morphology-only or empty results throws IllegalStateException.
Use a UTF-8 console or Eclipse console encoding for the tree connectors and Japanese.

## Runnable examples

Each example has one main method. From the project directory, run on Windows:

```bat
scripts\example.bat
scripts\example.bat -Dexec.mainClass=nlp4j.opennlp.ja.Example03_UserDictionary_Builder
```

On Linux, macOS or WSL, use `bash scripts/example.sh` with the same arguments.
The scripts supply the required JVM options. To run the new output examples:

```bat
scripts\example.bat -Dexec.mainClass=nlp4j.opennlp.ja.Example07_DependencyTree
scripts\example.bat -Dexec.mainClass=nlp4j.opennlp.ja.Example08_DependencyXml
scripts\example.bat -Dexec.mainClass=nlp4j.opennlp.ja.Example12_NumericTokenMerger
```

Examples explicitly opt into
the initial dictionary download; add `-Dunidic.offline=true` to use a prepared cache.
Run from the project root. The following classes are in src/test/java under
package nlp4j.opennlp.ja and can also be run directly in Eclipse.

| Class | Purpose |
| --- | --- |
| Example01_Morphology | Morphology without a parser |
| Example02_DependencyParsing | Default integrated parser |
| Example03_UserDictionary_Builder | Register words in Java |
| Example04_UserDictionary_CSV | Load native CSV |
| Example05_UserDictionary_JSONL | Load NLP4J JSONL |
| Example06_OpenNlpDocument | Sentence-local native OpenNLP document layers |
| Example07_DependencyTree | Console tree with user terms |
| Example08_DependencyXml | Nested XML with user terms |
| Example09_UserDictionary_Aliases_Builder | Register canonical spelling and aliases |
| Example10_UserDictionary_Aliases_JSONL | Use a shared NLP4J Dictionary loaded from JSONL |
| Example11_UserDictionary_Aliases_Entry | Build and register a shared DictionaryEntry with metadata |
| Example12_NumericTokenMerger | Original UniDic tokens and merged numbers before parsing |

## Tests

```shell
mvn clean verify
```

The default tests cover numeric runs, merging boundaries, raw/processed alignment,
parser input and export formats. They use a tiny MeCab-format fixture, the published GSD parser
models, synthetic dependency samples for tree/XML formatting, and tests of the
shared dictionary and alias expansion API. No full UniDic data download is necessary.
For a real-dictionary test,
first install the dictionary, then run:

```shell
mvn -Dtest=FullDictionaryTest -Dunidic.integration=true "-DargLine=-Xmx8g -Dopennlp.max.matrix.cells=240452888" test
```

If needed, set the same nlp4j.home or NLP4J_HOME as used during installation.
The integration test verifies the three user dictionary representations,
token alignment, and actual model inference. It is skipped by default.

To verify alias expansion using the actual UniDic and GSD model, run:

```shell
mvn -Dtest=FullDictionaryAliasesTest -Dunidic.integration=true "-DargLine=-Xmx8g -Dopennlp.max.matrix.cells=240452888" test
```

For example, run the JSONL alias example on Windows:

```bat
scripts\example.bat -Dexec.mainClass=nlp4j.opennlp.ja.Example10_UserDictionary_Aliases_JSONL
```

## Dependencies and provenance

- [Apache OpenNLP 3.0.1](https://opennlp.apache.org/): tokenizer, native data types and dependency parser implementation.
- [NLP4J UniDic adapter 0.4.0.0](https://repo1.maven.org/maven2/org/nlp4j/nlp4j-dictionary-ja-unidic/0.4.0.0/):
  UniDic CWJ 3.1.1 installation, user lexicons and UPOS mapping.
- [UniDic](https://clrd.ninjal.ac.jp/unidic/): dictionary developed by NINJAL.
- [NLP4J GSD model 0.1.0.0](https://repo1.maven.org/maven2/org/nlp4j/nlp4j-model-ja-dependency-gsd/0.1.0.0/):
  feedforward and maximum entropy dependency models trained on
  [UD Japanese-GSD](https://github.com/UniversalDependencies/UD_Japanese-GSD).
- [NLP4J Dictionary 0.1.0.0](https://repo1.maven.org/maven2/org/nlp4j/nlp4j-dictionary/0.1.0.0/):
  shared JSONL dictionary definition and public Dictionary/DictionaryEntry types.

The integration code is Apache-2.0 licensed. The dictionary and pretrained models
retain their upstream terms. The GSD model artifact declares CC BY-SA 4.0 for
its model files. This integration does not redistribute those resources within
its own JAR. Refer to the original artifacts and upstream sources for attribution.
