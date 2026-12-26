// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;

/** Print dependencies as a console tree. */
public final class Example_ReadMe1 {
	public static void main(String[] args) throws IOException {
		// Inside a method that throws IOException
		var analyzer = JapaneseAnalyzer.builder().installIfMissing(true).build();
		var result = analyzer.analyze("私は本を読みます。");
		System.out.print(result.toConllu());
	}
}
//# text = 私は本を読みます。
//1	私	私-代名詞	PRON	代名詞	_	5	nsubj	_	SpaceAfter=No
//2	は	は	ADP	助詞-係助詞	_	1	case	_	SpaceAfter=No
//3	本	本	NOUN	名詞-普通名詞-一般	_	5	obj	_	SpaceAfter=No
//4	を	を	ADP	助詞-格助詞	_	3	case	_	SpaceAfter=No
//5	読み	読む	VERB	動詞-一般	_	0	root	_	SpaceAfter=No
//6	ます	ます	AUX	助動詞	_	5	aux	_	SpaceAfter=No
//7	。	。	PUNCT	補助記号-句点	_	5	punct	_	_
