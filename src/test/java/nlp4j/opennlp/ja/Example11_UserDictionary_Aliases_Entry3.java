// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;
import nlp4j.dictionary.DictionaryEntry;

/** Define a reusable dictionary entry including UPOS and reading. */
public final class Example11_UserDictionary_Aliases_Entry3 {
	public static void main(String[] args) throws IOException {
		if (System.getProperty("opennlp.max.matrix.cells") == null) {
			System.setProperty("opennlp.max.matrix.cells", "240452888");
		}
		// Configure the dictionary. This is the part that differs between examples.
		var entry = DictionaryEntry.builder() //
				.surface("日本IBM") //
				.lemma("日本IBM") //
				.upos("PROPN") //
				.reading("ニホンアイビーエム") //
				.alias("日本アイ・ビー・エム") //
				.alias("IBMJ") //
				.build();
		JapaneseAnalyzer analyzer = JapaneseAnalyzer.builder() //
				.installIfMissing(!Boolean.getBoolean("unidic.offline")) //
				.addEntry(entry) //
				.expandAliases(true) //
				.build();

		// Common: parse the original text and print surface, lemma, UPOS and
		// dependencies.
		for (String sentence : new String[] { "私は日本IBMのオフィスでモーニング娘。の音楽を聴きます。" }) {
			var result = analyzer.analyze(sentence);
			System.out.print(result.toConllu());
			System.out.print(result.toTree());
			System.out.print(result.toXml());
			System.out.println("---");
		}
	}
}
//SLF4J(W): No SLF4J providers were found.
//SLF4J(W): Defaulting to no-operation (NOP) logger implementation
//SLF4J(W): See https://www.slf4j.org/codes.html#noProviders for further details.
//# text = 私は日本IBMのオフィスでモーニング娘。の音楽を聴きます。
//1	私	私-代名詞	PRON	代名詞	_	13	nsubj	_	SpaceAfter=No
//2	は	は	ADP	助詞-係助詞	_	1	case	_	SpaceAfter=No
//3	日本IBM	日本IBM	PROPN	名詞-固有名詞-一般	_	5	nmod	_	SpaceAfter=No
//4	の	の	ADP	助詞-格助詞	_	3	case	_	SpaceAfter=No
//5	オフィス	オフィス-office	NOUN	名詞-普通名詞-一般	_	8	nmod	_	SpaceAfter=No
//6	で	で	ADP	助詞-格助詞	_	5	case	_	SpaceAfter=No
//7	モーニング	モーニング-morning	NOUN	名詞-普通名詞-一般	_	8	compound	_	SpaceAfter=No
//8	娘	娘	NOUN	名詞-普通名詞-一般	_	11	nmod	_	SpaceAfter=No
//9	。	。	PUNCT	補助記号-句点	_	8	punct	_	SpaceAfter=No
//10	の	の	ADP	助詞-格助詞	_	8	case	_	SpaceAfter=No
//11	音楽	音楽	NOUN	名詞-普通名詞-一般	_	13	obj	_	SpaceAfter=No
//12	を	を	ADP	助詞-格助詞	_	11	case	_	SpaceAfter=No
//13	聴き	聞く	VERB	動詞-一般	_	0	root	_	SpaceAfter=No
//14	ます	ます	AUX	助動詞	_	13	aux	_	SpaceAfter=No
//15	。	。	PUNCT	補助記号-句点	_	13	punct	_	_
//
//聴き [VERB] (root)
//├── 私 [PRON] (nsubj)
//│   └── は [ADP] (case)
//├── 音楽 [NOUN] (obj)
//│   ├── 娘 [NOUN] (nmod)
//│   │   ├── オフィス [NOUN] (nmod)
//│   │   │   ├── 日本IBM [PROPN] (nmod)
//│   │   │   │   └── の [ADP] (case)
//│   │   │   └── で [ADP] (case)
//│   │   ├── モーニング [NOUN] (compound)
//│   │   ├── 。 [PUNCT] (punct)
//│   │   └── の [ADP] (case)
//│   └── を [ADP] (case)
//├── ます [AUX] (aux)
//└── 。 [PUNCT] (punct)
//<sentence text="私は日本IBMのオフィスでモーニング娘。の音楽を聴きます。">
//  <token id="13" surface="聴き" lemma="聞く" upos="VERB" relation="root">
//    <token id="1" surface="私" lemma="私-代名詞" upos="PRON" relation="nsubj">
//      <token id="2" surface="は" lemma="は" upos="ADP" relation="case"/>
//    </token>
//    <token id="11" surface="音楽" lemma="音楽" upos="NOUN" relation="obj">
//      <token id="8" surface="娘" lemma="娘" upos="NOUN" relation="nmod">
//        <token id="5" surface="オフィス" lemma="オフィス-office" upos="NOUN" relation="nmod">
//          <token id="3" surface="日本IBM" lemma="日本IBM" upos="PROPN" relation="nmod">
//            <token id="4" surface="の" lemma="の" upos="ADP" relation="case"/>
//          </token>
//          <token id="6" surface="で" lemma="で" upos="ADP" relation="case"/>
//        </token>
//        <token id="7" surface="モーニング" lemma="モーニング-morning" upos="NOUN" relation="compound"/>
//        <token id="9" surface="。" lemma="。" upos="PUNCT" relation="punct"/>
//        <token id="10" surface="の" lemma="の" upos="ADP" relation="case"/>
//      </token>
//      <token id="12" surface="を" lemma="を" upos="ADP" relation="case"/>
//    </token>
//    <token id="14" surface="ます" lemma="ます" upos="AUX" relation="aux"/>
//    <token id="15" surface="。" lemma="。" upos="PUNCT" relation="punct"/>
//  </token>
//</sentence>
//---

