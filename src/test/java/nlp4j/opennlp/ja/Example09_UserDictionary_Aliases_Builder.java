// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;

/** Register a canonical spelling and its aliases directly in Java. */
public final class Example09_UserDictionary_Aliases_Builder {
    public static void main(String[] args) throws IOException {
        // Configure the dictionary. This is the part that differs between examples.
        var analyzer = JapaneseAnalyzer.builder()
                .installIfMissing(!Boolean.getBoolean("unidic.offline"))
                .addWordWithAliases("日本IBM", "日本アイ・ビー・エム", "日本アイビーエム", "日本ＩＢＭ")
                .build();

        // Common: parse the original text and print surface, lemma, UPOS and dependencies.
        for (String sentence : new String[]{"日本IBMが発表した。", "日本アイ・ビー・エムが発表した。"}) {
            var result = analyzer.analyze(sentence);
            System.out.print(result.toConllu());
        }
    }
}
