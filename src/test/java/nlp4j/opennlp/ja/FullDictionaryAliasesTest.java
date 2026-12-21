// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import nlp4j.dictionary.Dictionary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Optional integration test using UniDic CWJ 3.1.1 and the published GSD parser. */
@EnabledIfSystemProperty(named = "unidic.integration", matches = "true")
class FullDictionaryAliasesTest {
    @Test void originalAndAliasUseSameLemmaWithoutRewritingInput() throws IOException {
        var analyzer = JapaneseAnalyzer.builder()
                .addDictionary(Dictionary.load(Path.of("examples/aliases.jsonl")))
                .expandAliases(true)
                .build();
        for (String surface : List.of("日本IBM", "日本アイ・ビー・エム", "日本アイビーエム", "日本ＩＢＭ")) {
            var result = analyzer.analyze(surface + "が発表した。");
            assertEquals(surface, result.tokens()[0]);
            assertEquals("日本IBM", result.lemma(0));
            assertEquals("PROPN", result.tags()[0]);
            assertEquals(surface.length(), result.morphemes().getFirst().span().getEnd());
            assertEquals(surface, result.dependencySample().orElseThrow().getTokens()[0]);
            assertTrue(result.hasDependencyTree());
            System.out.print(result.toConllu());
        }
    }
}
