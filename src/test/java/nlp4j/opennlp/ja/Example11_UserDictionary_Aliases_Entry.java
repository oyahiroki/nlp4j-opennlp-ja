// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;
import nlp4j.dictionary.DictionaryEntry;

/** Define a reusable dictionary entry including UPOS and reading. */
public final class Example11_UserDictionary_Aliases_Entry {
	public static void main(String[] args) throws IOException {
		if (System.getProperty("opennlp.max.matrix.cells") == null) {
			System.setProperty("opennlp.max.matrix.cells", "240452888");
		}
		// Configure the dictionary. This is the part that differs between examples.
		var entry = DictionaryEntry.builder() //
				.surface("任天堂") //
				.lemma("任天堂") //
				.upos("PROPN") //
				.reading("ニンテンドー") //
				.alias("ニンテンドー") //
				.alias("NINTENDO") //
				.alias("にんてんどう") //
				.build();
		JapaneseAnalyzer analyzer = JapaneseAnalyzer.builder() //
				.installIfMissing(!Boolean.getBoolean("unidic.offline")) //
				.addEntry(entry) //
				.expandAliases(true) //
				.build();

		// Common: parse the original text and print surface, lemma, UPOS and
		// dependencies.
		for (String sentence : new String[] { "私はNINTENDOのゲームが好きです。" }) {
			var result = analyzer.analyze(sentence);
			System.out.print(result.toConllu());
			System.out.print(result.toTree());
			System.out.print(result.toXml());
			System.out.println("---");
		}
	}
}
//# text = 私はNINTENDOのゲームが好きです。
//1	私	私-代名詞	PRON	代名詞	_	7	nsubj:outer	_	SpaceAfter=No
//2	は	は	ADP	助詞-係助詞	_	1	case	_	SpaceAfter=No
//3	NINTENDO	任天堂	PROPN	名詞-固有名詞-一般	_	5	nmod	_	SpaceAfter=No
//4	の	の	ADP	助詞-格助詞	_	3	case	_	SpaceAfter=No
//5	ゲーム	ゲーム-game	NOUN	名詞-普通名詞-一般	_	7	nsubj	_	SpaceAfter=No
//6	が	が	ADP	助詞-格助詞	_	5	case	_	SpaceAfter=No
//7	好き	好き	ADJ	形状詞-一般	_	0	root	_	SpaceAfter=No
//8	です	です	AUX	助動詞	_	7	aux	_	SpaceAfter=No
//9	。	。	PUNCT	補助記号-句点	_	7	punct	_	_
//
//好き [ADJ] (root)
//├── 私 [PRON] (nsubj:outer)
//│   └── は [ADP] (case)
//├── ゲーム [NOUN] (nsubj)
//│   ├── NINTENDO [PROPN] (nmod)
//│   │   └── の [ADP] (case)
//│   └── が [ADP] (case)
//├── です [AUX] (aux)
//└── 。 [PUNCT] (punct)
//<sentence text="私はNINTENDOのゲームが好きです。">
//  <token id="7" surface="好き" upos="ADJ" relation="root">
//    <token id="1" surface="私" upos="PRON" relation="nsubj:outer">
//      <token id="2" surface="は" upos="ADP" relation="case"/>
//    </token>
//    <token id="5" surface="ゲーム" upos="NOUN" relation="nsubj">
//      <token id="3" surface="NINTENDO" upos="PROPN" relation="nmod">
//        <token id="4" surface="の" upos="ADP" relation="case"/>
//      </token>
//      <token id="6" surface="が" upos="ADP" relation="case"/>
//    </token>
//    <token id="8" surface="です" upos="AUX" relation="aux"/>
//    <token id="9" surface="。" upos="PUNCT" relation="punct"/>
//  </token>
//</sentence>
//---

