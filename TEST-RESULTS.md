# Verification results

Test environment: Linux, OpenJDK 21.0.13.1, Maven 3.9.11.
Dependencies resolved from Maven Central.

## Standard build (alias API update)

Command: `mvn clean verify`

```text
Tests run: 22, Failures: 0, Errors: 0, Skipped: 2
BUILD SUCCESS
```

Twenty default tests passed (six new alias API tests, eight pipeline tests,
six tree/XML formatter tests). The optional full-dictionary tests are skipped
by default. JAR, sources and Javadoc were built successfully.

The alias API tests cover convenience registration, duplicate aliases,
Dictionary/DictionaryEntry/JSONL equivalence, opt-in and opt-out behavior,
combining user dictionary sources, incompatible prebuilt dictionary usage,
and actual tokenization and dependency parsing with a small MeCab fixture.
They verify the original surface, end offset, lemma, UPOS and native parser tokens.

## Real dictionary alias integration (alias API update)

Command (with an existing UniDic cache):

```shell
mvn -Dtest=FullDictionaryAliasesTest -Dunidic.integration=true "-DargLine=-Xmx6g -Dopennlp.max.matrix.cells=240452888" test
```

Tested with UniDic CWJ 3.1.1 and the published UD Japanese-GSD feedforward model.
The test loaded examples/aliases.jsonl using nlp4j-dictionary, registered it with
addDictionary, enabled alias expansion, and analyzed four sentences.

```text
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Actual first-token CoNLL-U rows (from the four sentences):

```text
1	日本IBM	日本IBM	PROPN	名詞-固有名詞-一般	_	3	nsubj	_	SpaceAfter=No
1	日本アイ・ビー・エム	日本IBM	PROPN	名詞-固有名詞-一般	_	3	nsubj	_	SpaceAfter=No
1	日本アイビーエム	日本IBM	PROPN	名詞-固有名詞-一般	_	3	nsubj	_	SpaceAfter=No
1	日本ＩＢＭ	日本IBM	PROPN	名詞-固有名詞-一般	_	3	nsubj	_	SpaceAfter=No
```

All four spellings were selected as a single proper noun, retained the exact
source spelling and UTF-16 span, and shared the lemma 日本IBM. In these
sentences, all four received the nsubj relation. The fixture and integration
tests are smoke tests, not a guarantee of token selection or parsing accuracy
in all contexts. The individual example main methods were compiled but not
all executed separately. Windows and Eclipse execution were not tested.

The original full-dictionary formatter test is retained, and its output from
the previous revision is recorded below for reference; it was not rerun in
this update.

## Previous formatter-version integration (historical)

UniDic CWJ 3.1.1 ZIP verified against the SHA-256 expected by the
published UniDic adapter. The previous formatter-version integration test checked identical user
lexicon bytes from Builder, CSV and JSONL, then loaded the JSONL lexicon
with the actual dictionary and feedforward GSD model.

```
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Actual CoNLL-U output (full-dictionary test):

```text
# text = 自然言語処理で米騒動を調べる。
1	自然言語処理	自然言語処理	NOUN	名詞-普通名詞-一般	_	5	obl	_	SpaceAfter=No
2	で	で	ADP	助詞-格助詞	_	1	case	_	SpaceAfter=No
3	米騒動	米騒動	NOUN	名詞-普通名詞-一般	_	5	obj	_	SpaceAfter=No
4	を	を	ADP	助詞-格助詞	_	3	case	_	SpaceAfter=No
5	調べる	調べる	VERB	動詞-一般	_	0	root	_	SpaceAfter=No
6	。	。	PUNCT	補助記号-句点	_	5	punct	_	_

# text = 私は本を読みます。
1	私	私-代名詞	PRON	代名詞	_	5	nsubj	_	SpaceAfter=No
2	は	は	ADP	助詞-係助詞	_	1	case	_	SpaceAfter=No
3	本	本	NOUN	名詞-普通名詞-一般	_	5	obj	_	SpaceAfter=No
4	を	を	ADP	助詞-格助詞	_	3	case	_	SpaceAfter=No
5	読み	読む	VERB	動詞-一般	_	0	root	_	SpaceAfter=No
6	ます	ます	AUX	助動詞	_	5	aux	_	SpaceAfter=No
7	。	。	PUNCT	補助記号-句点	_	5	punct	_	_

```

Actual console tree and XML (full-dictionary test):

```text
調べる [VERB] (root)
├── 自然言語処理 [NOUN] (obl)
│   └── で [ADP] (case)
├── 米騒動 [NOUN] (obj)
│   └── を [ADP] (case)
└── 。 [PUNCT] (punct)
XML:
<sentence text="自然言語処理で米騒動を調べる。">
  <token id="5" surface="調べる" upos="VERB" relation="root">
    <token id="1" surface="自然言語処理" upos="NOUN" relation="obl">
      <token id="2" surface="で" upos="ADP" relation="case"/>
    </token>
    <token id="3" surface="米騒動" upos="NOUN" relation="obj">
      <token id="4" surface="を" upos="ADP" relation="case"/>
    </token>
    <token id="6" surface="。" upos="PUNCT" relation="punct"/>
  </token>
</sentence>
```

These are inference smoke tests, not a corpus-level precision evaluation.
Windows and Eclipse execution were not tested.
