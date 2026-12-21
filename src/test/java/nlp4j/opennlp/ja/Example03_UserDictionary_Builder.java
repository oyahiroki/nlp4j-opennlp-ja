// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;

/** Register terms directly in Java. */
public final class Example03_UserDictionary_Builder {
    public static void main(String[] args) throws IOException {
        // Configure the pipeline. This is the part that differs between examples.
        var analyzer = JapaneseAnalyzer.builder()
                .installIfMissing(!Boolean.getBoolean("unidic.offline"))
                .addWord("自然言語処理", "シゼンゲンゴショリ")
                .addWord("米騒動", "コメソウドウ")
                .build();

        // Common: use the tokenizer's exact output for UPOS and dependency parsing.
        var result = analyzer.analyze("自然言語処理で米騒動を調べる。");

        // Common: print the aligned token, UPOS, HEAD and DEPREL columns.
        System.out.print(result.toConllu());
    }
}
