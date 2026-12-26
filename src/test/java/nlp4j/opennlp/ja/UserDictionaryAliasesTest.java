// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import nlp4j.dictionary.Dictionary;
import nlp4j.dictionary.DictionaryEntry;
import nlp4j.dictionary.ja.unidic.UnidicUserDictionary;
import opennlp.tools.tokenize.lattice.LatticeTokenizer;
import opennlp.tools.tokenize.lattice.MecabDictionary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UserDictionaryAliasesTest {
    @TempDir Path dir;
    private static final String CANONICAL = "日本IBM";
    private static final String ALIAS = "日本アイ・ビー・エム";

    private List<String[]> rows(JapaneseAnalyzer.Builder builder) throws IOException {
        var out = new ByteArrayOutputStream();
        builder.buildUserDictionary().writeCsv(out);
        return out.toString(StandardCharsets.UTF_8).lines().map(s -> s.split(",", -1)).toList();
    }

    @Test void convenienceMethodExpandsAliasesAndSharesLemma() throws IOException {
        var csv = rows(JapaneseAnalyzer.builder()
                .addWordWithAliases(CANONICAL, ALIAS, "日本ＩＢＭ", ALIAS));
        assertEquals(List.of(CANONICAL, ALIAS, "日本ＩＢＭ"), csv.stream().map(row -> row[0]).toList());
        // Four dictionary columns precede UniDic feature index 7 (lemma).
        for (String[] row : csv) {
            assertEquals(CANONICAL, row[11]);
        }
    }

    @Test void dictionaryJsonlAndSharedApiGenerateSameRows() throws IOException {
        Path path = Path.of("examples/aliases.jsonl");
        var dictionary = Dictionary.load(path);
        assertEquals(1, dictionary.size());
        var direct = JapaneseAnalyzer.builder().addDictionary(dictionary).expandAliases(true);
        var jsonl = JapaneseAnalyzer.builder().addJsonl(path).expandAliases(true);
        var entry = JapaneseAnalyzer.builder().addEntry(dictionary.entries().getFirst()).expandAliases(true);
        var expected = rows(direct);
        assertEquals(4, expected.size());
        for (var other : List.of(rows(jsonl), rows(entry))) {
            assertEquals(expected.size(), other.size());
            for (int i = 0; i < expected.size(); i++) assertArrayEquals(expected.get(i), other.get(i));
        }
        for (String[] row : expected) {
            assertEquals(CANONICAL, row[11]);
            assertEquals("名詞", row[4]);
            assertEquals("固有名詞", row[5]);
        }
    }

    @Test void aliasExpansionIsOptInAndCanBeDisabled() throws IOException {
        var dictionary = Dictionary.load(Path.of("examples/aliases.jsonl"));
        assertEquals(1, rows(JapaneseAnalyzer.builder().addDictionary(dictionary)).size());
        assertEquals(1, rows(JapaneseAnalyzer.builder()
                .addWordWithAliases(CANONICAL, ALIAS).expandAliases(false)).size());
        assertEquals(4, rows(JapaneseAnalyzer.builder()
                .expandAliases(true).addDictionary(dictionary)).size());
    }

    @Test void combinesExistingAndNewRegistrationMethods() throws IOException {
        var dictionary = new Dictionary();
        dictionary.add("製品名");
        var csv = rows(JapaneseAnalyzer.builder().addWord("自然言語処理")
                .addDictionary(dictionary).addEntry(DictionaryEntry.builder().surface("米騒動").build())
                .addWordWithAliases(CANONICAL, ALIAS));
        assertEquals(List.of("自然言語処理", "製品名", "米騒動", CANONICAL, ALIAS),
                csv.stream().map(row -> row[0]).toList());
    }

    @Test void prebuiltDictionaryCannotBeMixedWithNewAddMethods() {
        var prebuilt = UnidicUserDictionary.builder().add("本").build();
        assertThrows(IllegalStateException.class, () -> JapaneseAnalyzer.builder()
                .userDictionary(prebuilt).addDictionary(new Dictionary()));
        assertThrows(IllegalStateException.class, () -> JapaneseAnalyzer.builder()
                .addWordWithAliases(CANONICAL, ALIAS).userDictionary(prebuilt));
        assertThrows(IllegalStateException.class, () -> JapaneseAnalyzer.builder()
                .userDictionary(prebuilt).expandAliases(true));
    }

    @Test void nativeAnalysisPreservesSurfaceSpanAndDependencyTokens() throws IOException {
        // Create a tiny MeCab fixture; use context IDs 0 only in this test dictionary.
        Files.writeString(dir.resolve("matrix.def"), "1 1\n0 0 0\n");
        Files.writeString(dir.resolve("char.def"), "DEFAULT 0 1 0\n");
        Files.writeString(dir.resolve("unk.def"), "DEFAULT,0,0,10000,未知語\n");
        Files.writeString(dir.resolve("lex.csv"), """
                ３,0,0,100,名詞,数詞,*,*,*,*,サン,三
                ０,0,0,100,名詞,数詞,*,*,*,*,ゼロ,零
                が,0,0,100,助詞,格助詞,*,*,*,*,ガ,が
                発表,0,0,100,名詞,普通名詞,サ変可能,*,*,*,ハッピョウ,発表
                した,0,0,100,動詞,一般,*,*,*,*,シタ,する
                。,0,0,100,補助記号,句点,*,*,*,*,*,。
                """);
        var entry = DictionaryEntry.builder().surface(CANONICAL).alias(ALIAS)
                .lemma(CANONICAL).upos("PROPN").reading("ニホンアイビーエム")
                .additionalProperty("unidic", Map.of("leftId", 0, "rightId", 0)).build();
        JapaneseAnalyzer.builder().addEntry(entry).expandAliases(true).buildUserDictionary()
                .writeCsv(dir.resolve("user.csv"));
        var analyzer = JapaneseAnalyzer.builder().tokenizer(new LatticeTokenizer(MecabDictionary.load(dir))).mergeNumericTokens(true).build();

        for (String surface : List.of(CANONICAL, ALIAS)) {
            var result = analyzer.analyze(surface + "が発表した。");
            assertEquals(surface, result.tokens()[0]);
            assertEquals(CANONICAL, result.lemma(0));
            assertEquals(CANONICAL, result.lemmas()[0]);
            assertEquals("PROPN", result.tags()[0]);
            assertEquals(surface.length(), result.morphemes().getFirst().span().getEnd());
            assertEquals(surface, result.dependencySample().orElseThrow().getTokens()[0]);
            assertTrue(result.toConllu().contains("1\t" + surface + "\t" + CANONICAL + "\tPROPN"));
            assertTrue(result.toXml().contains("surface=\"" + surface + "\" lemma=\"" + CANONICAL + "\""));
            assertEquals("する", result.lemma(3));
        }
        var numeric = analyzer.analyze("３０" + ALIAS + "が発表した。");
        assertEquals("３０", numeric.tokens()[0]);
        assertEquals("30", numeric.lemma(0));
        assertEquals(ALIAS, numeric.tokens()[1]);
        assertEquals(CANONICAL, numeric.lemma(1));
        assertEquals("PROPN", numeric.tags()[1]);
        assertEquals(2, numeric.absoluteSpan(1).getStart());
        assertEquals(numeric.tokens().length + 1, numeric.rawMorphemes().size());
        assertEquals(numeric.tokens().length, numeric.dependencyTree().size());
    }
}
