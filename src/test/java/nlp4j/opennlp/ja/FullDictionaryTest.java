// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import nlp4j.dictionary.ja.unidic.UnidicUserDictionary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Optional real UniDic + published GSD model integration test, without downloading. */
@EnabledIfSystemProperty(named = "unidic.integration", matches = "true")
class FullDictionaryTest {
    @Test void userDictionaryPipeline() throws IOException {
        var csv = UnidicUserDictionary.builder().addCsv(Path.of("examples/user.csv")).build();
        var jsonl = UnidicUserDictionary.builder().addJsonl(Path.of("examples/user.jsonl")).build();
        var builder = UnidicUserDictionary.builder().add("自然言語処理","シゼンゲンゴショリ")
                .add("米騒動","コメソウドウ").build();
        byte[] expected = Files.readAllBytes(Path.of("examples/user.csv"));
        for (var users : java.util.List.of(csv, jsonl, builder)) {
            var out = new ByteArrayOutputStream();
            users.writeCsv(out);
            assertArrayEquals(expected, out.toByteArray());
        }
        var analyzer = JapaneseAnalyzer.builder().userDictionary(jsonl).mergeNumericTokens(true).build();
        var r = analyzer.analyze("自然言語処理で米騒動を調べる。");
        assertArrayEquals(new String[]{"自然言語処理","で","米騒動","を","調べる","。"}, r.tokens());
        assertEquals(r.morphemes().size(), r.dependencyTree().size());
        System.out.print(r.toConllu());
        assertTrue(r.toTree().contains("米騒動 [NOUN] (obj)"));
        assertTrue(r.toXml().contains("surface=\"米騒動\" lemma=\"米騒動\" upos=\"NOUN\" relation=\"obj\""));
        System.out.println("Tree:");
        System.out.print(r.toTree());
        System.out.println("XML:");
        System.out.print(r.toXml());
        var plain = analyzer.analyze("私は本を読みます。");
        assertArrayEquals(new String[]{"私","は","本","を","読み","ます","。"}, plain.tokens());
        assertTrue(plain.hasDependencyTree());
        System.out.print(plain.toConllu());
        for (String text : java.util.List.of("100年前に作られた道具。", "私は３０年間仕事をしています。")) {
            var numeric = analyzer.analyze(text);
            String expectedNumber = text.startsWith("100") ? "100" : "３０";
            assertTrue(numeric.analysisTokens().stream()
                    .anyMatch(t -> t.surface().equals(expectedNumber) && t.upos().equals("NUM")));
            assertEquals(numeric.analysisTokens().size(), numeric.dependencyTree().size());
            System.out.print(numeric.toConllu());
        }
    }
}
