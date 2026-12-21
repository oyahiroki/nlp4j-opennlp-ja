// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;
import java.nio.file.Path;

/** Read an NLP4J JSONL user dictionary. */
public final class Example05_UserDictionary_JSONL {
    public static void main(String[] args) throws IOException {
        // Configure the pipeline. This is the part that differs between examples.
        var analyzer = JapaneseAnalyzer.builder()
                .installIfMissing(!Boolean.getBoolean("unidic.offline"))
                .addJsonl(Path.of("examples/user.jsonl"))
                .build();

        // Common: use the tokenizer's exact output for UPOS and dependency parsing.
        var result = analyzer.analyze("自然言語処理で米騒動を調べる。");

        // Common: print the aligned token, UPOS, HEAD and DEPREL columns.
        System.out.print(result.toConllu());
    }
}
