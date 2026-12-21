// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;

/** Print dependencies as nested XML. */
public final class Example08_DependencyXml {
    public static void main(String[] args) throws IOException {
        // Common: configure the analyzer and register user terms.
        var analyzer = JapaneseAnalyzer.builder()
                .installIfMissing(!Boolean.getBoolean("unidic.offline"))
                .addWord("自然言語処理", "シゼンゲンゴショリ")
                .addWord("米騒動", "コメソウドウ")
                .build();

        // Common: analyze the sentence.
        var result = analyzer.analyze("自然言語処理で米騒動を調べる。");

        // THIS PART DIFFERS: print nested XML.
        System.out.print(result.toXml());
    }
}
