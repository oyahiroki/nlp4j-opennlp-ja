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
                .mergeNumericTokens(true)
                .build();
        for (String surface : List.of("日本IBM", "日本アイ・ビー・エム", "日本アイビーエム", "日本ＩＢＭ")) {
            var result = analyzer.analyze(surface + "が発表した。");
            assertEquals(surface, result.tokens()[0]);
            assertEquals("日本IBM", result.lemma(0));
            assertEquals("PROPN", result.tags()[0]);
            assertEquals(surface.length(), result.morphemes().getFirst().span().getEnd());
            assertEquals(surface, result.dependencySample().orElseThrow().getTokens()[0]);
            assertTrue(result.hasDependencyTree());
            assertTrue(result.toXml().contains("surface=\"" + surface + "\" lemma=\"日本IBM\""));
            System.out.print(result.toConllu());
        }
        var numeric = analyzer.analyze("私は３０年間日本アイ・ビー・エムで仕事をしています。");
        assertTrue(numeric.analysisTokens().stream().anyMatch(t -> t.surface().equals("３０") && t.upos().equals("NUM")));
        assertTrue(numeric.analysisTokens().stream().anyMatch(t -> t.surface().equals("日本アイ・ビー・エム")
                && t.lemma().equals("日本IBM") && t.upos().equals("PROPN")));
        assertEquals(numeric.analysisTokens().size(), numeric.dependencyTree().size());
        System.out.print(numeric.toConllu());
        System.out.print(numeric.toXml());
    }
}
