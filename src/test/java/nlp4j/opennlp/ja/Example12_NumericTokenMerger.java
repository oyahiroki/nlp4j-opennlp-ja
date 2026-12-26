// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;
import nlp4j.dictionary.DictionaryEntry;

/** Compare original lattice boundaries with numeric post-processing. */
public final class Example12_NumericTokenMerger {
    public static void main(String[] args) throws IOException {
        if (System.getProperty("opennlp.max.matrix.cells") == null)
            System.setProperty("opennlp.max.matrix.cells", "240452888");

        // Common: set up UniDic, a user dictionary and the dependency parser.
        var analyzer = JapaneseAnalyzer.builder()
                .installIfMissing(!Boolean.getBoolean("unidic.offline"))
                .addEntry(DictionaryEntry.builder()
                        .surface("日本IBM").lemma("日本IBM").upos("PROPN")
                        .reading("ニホンアイビーエム").alias("日本アイ・ビー・エム").build())
                .expandAliases(true)
                // THIS PART DIFFERS: merge adjacent digit tokens BEFORE parsing.
                .mergeNumericTokens(true)
                .build();

        for (String sentence : new String[]{"100年前に作られた道具。",
                "私は３０年間日本アイ・ビー・エムで仕事をしています。"}) {
            var result = analyzer.analyze(sentence);

            System.out.println("Original UniDic tokens:");
            for (var token : result.rawTokens())
                System.out.printf("%s\t%s\t%s\t%d\t%d%n",
                        token.surface(), token.lemma(), token.upos(), token.start(), token.end());

            System.out.println("Analysis tokens and dependencies:");
            System.out.print(result.toConllu());
            System.out.print(result.toTree());
            System.out.print(result.toXml());
        }
    }
}
