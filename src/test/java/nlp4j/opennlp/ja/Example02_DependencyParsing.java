// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;

/** Morphological analysis and UD dependency parsing. */
public final class Example02_DependencyParsing {
    public static void main(String[] args) throws IOException {
        // Configure the pipeline. This is the part that differs between examples.
        var analyzer = JapaneseAnalyzer.builder()
                .installIfMissing(!Boolean.getBoolean("unidic.offline"))
                .build();

        // Common: use the tokenizer's exact output for UPOS and dependency parsing.
        var result = analyzer.analyze("私は本を読みます。");

        // Common: print the aligned token, UPOS, HEAD and DEPREL columns.
        System.out.print(result.toConllu());
    }
}
