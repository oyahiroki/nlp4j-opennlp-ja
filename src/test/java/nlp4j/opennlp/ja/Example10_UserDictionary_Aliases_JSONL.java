// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;
import java.nio.file.Path;
import nlp4j.dictionary.Dictionary;

/** Load an engine-independent NLP4J JSONL dictionary with alternate spellings. */
public final class Example10_UserDictionary_Aliases_JSONL {
    public static void main(String[] args) throws IOException {
        // Configure the dictionary. This is the part that differs between examples.
        var dictionary = Dictionary.load(Path.of("examples/aliases.jsonl"));
        var analyzer = JapaneseAnalyzer.builder()
                .installIfMissing(!Boolean.getBoolean("unidic.offline"))
                .addDictionary(dictionary)
                .expandAliases(true)
                .build();

        // Common: parse the original text and print surface, lemma, UPOS and dependencies.
        for (String sentence : new String[]{"日本IBMが発表した。", "日本アイ・ビー・エムが発表した。"}) {
            var result = analyzer.analyze(sentence);
            System.out.print(result.toConllu());
        }
    }
}
