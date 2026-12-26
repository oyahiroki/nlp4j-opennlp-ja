// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;
import nlp4j.dictionary.DictionaryEntry;

/** Define a reusable dictionary entry including UPOS and reading. */
public final class Example11_UserDictionary_Aliases_Entry2 {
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
		for (String sentence : new String[] { "私は30年間日本アイ・ビー・エムで仕事をしています。私はエンジニアです。" }) {
			var result = analyzer.analyze(sentence);
			System.out.print(result.toConllu());
			System.out.print(result.toTree());
			System.out.print(result.toXml());
			System.out.println("---");
		}
	}
}
//# text = 私は30年間日本アイ・ビー・エムで仕事をしています。私はエンジニアです。
//1	私	私-代名詞	PRON	代名詞	_	10	nsubj	_	SpaceAfter=No
//2	は	は	ADP	助詞-係助詞	_	1	case	_	SpaceAfter=No
//3	3	三	NUM	名詞-数詞	_	6	compound	_	SpaceAfter=No
//4	0	ゼロ-zero	NUM	名詞-数詞	_	6	compound	_	SpaceAfter=No
//5	年間	年間	NOUN	名詞-普通名詞-助数詞可能	_	6	compound	_	SpaceAfter=No
//6	日本アイ・ビー・エム	日本IBM	PROPN	名詞-固有名詞-一般	_	10	obl	_	SpaceAfter=No
//7	で	で	ADP	助詞-格助詞	_	6	case	_	SpaceAfter=No
//8	仕事	仕事	NOUN	名詞-普通名詞-サ変可能	_	10	obj	_	SpaceAfter=No
//9	を	を	ADP	助詞-格助詞	_	8	case	_	SpaceAfter=No
//10	し	為る	VERB	動詞-非自立可能	_	17	acl	_	SpaceAfter=No
//11	て	て	SCONJ	助詞-接続助詞	_	10	mark	_	SpaceAfter=No
//12	い	居る	VERB	動詞-非自立可能	_	11	fixed	_	SpaceAfter=No
//13	ます	ます	AUX	助動詞	_	10	aux	_	SpaceAfter=No
//14	。	。	PUNCT	補助記号-句点	_	10	punct	_	SpaceAfter=No
//15	私	私-代名詞	PRON	代名詞	_	17	nsubj	_	SpaceAfter=No
//16	は	は	ADP	助詞-係助詞	_	15	case	_	SpaceAfter=No
//17	エンジニア	エンジニア-engineer	NOUN	名詞-普通名詞-一般	_	0	root	_	SpaceAfter=No
//18	です	です	AUX	助動詞	_	17	cop	_	SpaceAfter=No
//19	。	。	PUNCT	補助記号-句点	_	17	punct	_	_
//
//エンジニア [NOUN] (root)
//├── し [VERB] (acl)
//│   ├── 私 [PRON] (nsubj)
//│   │   └── は [ADP] (case)
//│   ├── 日本アイ・ビー・エム [PROPN] (obl)
//│   │   ├── 3 [NUM] (compound)
//│   │   ├── 0 [NUM] (compound)
//│   │   ├── 年間 [NOUN] (compound)
//│   │   └── で [ADP] (case)
//│   ├── 仕事 [NOUN] (obj)
//│   │   └── を [ADP] (case)
//│   ├── て [SCONJ] (mark)
//│   │   └── い [VERB] (fixed)
//│   ├── ます [AUX] (aux)
//│   └── 。 [PUNCT] (punct)
//├── 私 [PRON] (nsubj)
//│   └── は [ADP] (case)
//├── です [AUX] (cop)
//└── 。 [PUNCT] (punct)
//<sentence text="私は30年間日本アイ・ビー・エムで仕事をしています。私はエンジニアです。">
//  <token id="17" surface="エンジニア" lemma="エンジニア-engineer" upos="NOUN" relation="root">
//    <token id="10" surface="し" lemma="為る" upos="VERB" relation="acl">
//      <token id="1" surface="私" lemma="私-代名詞" upos="PRON" relation="nsubj">
//        <token id="2" surface="は" lemma="は" upos="ADP" relation="case"/>
//      </token>
//      <token id="6" surface="日本アイ・ビー・エム" lemma="日本IBM" upos="PROPN" relation="obl">
//        <token id="3" surface="3" lemma="三" upos="NUM" relation="compound"/>
//        <token id="4" surface="0" lemma="ゼロ-zero" upos="NUM" relation="compound"/>
//        <token id="5" surface="年間" lemma="年間" upos="NOUN" relation="compound"/>
//        <token id="7" surface="で" lemma="で" upos="ADP" relation="case"/>
//      </token>
//      <token id="8" surface="仕事" lemma="仕事" upos="NOUN" relation="obj">
//        <token id="9" surface="を" lemma="を" upos="ADP" relation="case"/>
//      </token>
//      <token id="11" surface="て" lemma="て" upos="SCONJ" relation="mark">
//        <token id="12" surface="い" lemma="居る" upos="VERB" relation="fixed"/>
//      </token>
//      <token id="13" surface="ます" lemma="ます" upos="AUX" relation="aux"/>
//      <token id="14" surface="。" lemma="。" upos="PUNCT" relation="punct"/>
//    </token>
//    <token id="15" surface="私" lemma="私-代名詞" upos="PRON" relation="nsubj">
//      <token id="16" surface="は" lemma="は" upos="ADP" relation="case"/>
//    </token>
//    <token id="18" surface="です" lemma="です" upos="AUX" relation="cop"/>
//    <token id="19" surface="。" lemma="。" upos="PUNCT" relation="punct"/>
//  </token>
//</sentence>
//---
