// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;

/** Morphological analysis only. */
public final class Example01_Morphology {
    public static void main(String[] args) throws IOException {
        // Configure the pipeline. This is the part that differs between examples.
        var analyzer = JapaneseAnalyzer.builder()
                .installIfMissing(!Boolean.getBoolean("unidic.offline"))
                .dependencyParsing(false)
                .build();

        // Common: use the tokenizer's exact output for UPOS and dependency parsing.
        var result = analyzer.analyze("私は本を読みます。");

        // Read the native morphemes. Feature indices 7 and 20 are UniDic lemma and kana.
        System.out.println("Surface\tStart\tEnd\tLemma\tKana\tUPOS\tUnknown");
        for (int i = 0; i < result.morphemes().size(); i++) {
            var m = result.morphemes().get(i);
            String lemma = m.features().size() > 7 ? m.features().get(7) : "*";
            String kana = m.features().size() > 20 ? m.features().get(20) : "*";
            System.out.printf("%s\t%d\t%d\t%s\t%s\t%s\t%b%n",
                    m.surface(), m.span().getStart(), m.span().getEnd(), lemma, kana,
                    result.upos().get(i), m.unknown());
        }
    }
}
