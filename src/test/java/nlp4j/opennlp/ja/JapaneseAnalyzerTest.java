// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import nlp4j.dictionary.ja.unidic.UnidicUserDictionary;
import nlp4j.dictionary.ja.unidic.SahenPolicy;
import nlp4j.model.ja.dependency.gsd.JapaneseGsdModel;
import opennlp.tools.depparse.DependencyTree;
import opennlp.tools.document.Layers;
import opennlp.tools.tokenize.lattice.LatticeTokenizer;
import opennlp.tools.tokenize.lattice.MecabDictionary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JapaneseAnalyzerTest {
    @TempDir Path dir;

    private LatticeTokenizer tokenizer(boolean user) throws IOException {
        Files.writeString(dir.resolve("matrix.def"), "1 1\n0 0 0\n");
        Files.writeString(dir.resolve("char.def"), "DEFAULT 0 1 0\n");
        Files.writeString(dir.resolve("unk.def"), "DEFAULT,0,0,10000,未知語\n");
        Files.writeString(dir.resolve("lex.csv"), """
                私,0,0,100,代名詞,*,*,*,*,*,ワタクシ,私
                は,0,0,100,助詞,係助詞,*,*,*,*,ハ,は
                本,0,0,100,名詞,普通名詞,一般,*,*,*,ホン,本
                を,0,0,100,助詞,格助詞,*,*,*,*,ヲ,を
                読み,0,0,100,動詞,一般,*,*,*,*,ヨミ,読む
                ます,0,0,100,助動詞,*,*,*,*,*,マス,ます
                。,0,0,100,補助記号,句点,*,*,*,*,*,。
                米,0,0,100,名詞,普通名詞,一般
                騒動,0,0,100,名詞,普通名詞,一般
                開発,0,0,100,名詞,普通名詞,サ変可能
                """);
        if (user) Files.writeString(dir.resolve("user.csv"), "米騒動,0,0,-100,名詞,普通名詞,一般\n");
        return new LatticeTokenizer(MecabDictionary.load(dir));
    }

    @Test void morphologyOnly() throws IOException {
        var a = JapaneseAnalyzer.builder().tokenizer(tokenizer(false)).dependencyParsing(false).build();
        var r = a.analyze("私は本を読みます。");
        assertArrayEquals(new String[]{"私","は","本","を","読み","ます","。"}, r.tokens());
        assertArrayEquals(new String[]{"PRON","ADP","NOUN","ADP","VERB","AUX","PUNCT"}, r.tags());
        assertNull(r.dependencyTree());
        assertTrue(r.dependencySample().isEmpty());
        assertThrows(IllegalStateException.class, r::toTree);
        assertThrows(IllegalStateException.class, r::toXml);
        assertTrue(r.toConllu().contains("5\t読み\t読む\tVERB"));
        assertEquals("_", r.toConllu().lines().filter(s -> s.startsWith("1\t")).findFirst().orElseThrow().split("\t")[6]);
    }

    @Test void realPublishedParserAndDocument() throws IOException {
        var r = JapaneseAnalyzer.builder().tokenizer(tokenizer(false)).build().analyze("私は本を読みます。");
        assertTrue(r.hasDependencyTree());
        assertEquals(nlp4j.opennlp.depparse.DependencyTreeFormatter.toTree(r.dependencySample().orElseThrow()), r.toTree());
        assertEquals(nlp4j.opennlp.depparse.DependencyTreeFormatter.toXml(r.dependencySample().orElseThrow(), r.text()), r.toXml());
        assertEquals(7, r.dependencyTree().size());
        assertEquals(-1, r.dependencyTree().headOf(r.dependencyTree().root()));
        assertArrayEquals(r.tokens(), r.dependencySample().orElseThrow().getTokens());
        assertEquals(r.dependencyTree(), r.dependencySample().orElseThrow().getTree());
        var rows = r.toConllu().lines().filter(s -> !s.startsWith("#") && !s.isBlank()).toList();
        for (int i = 0; i < rows.size(); i++) {
            var columns = rows.get(i).split("\t", -1);
            assertEquals(10, columns.length);
            assertEquals(Integer.toString(i+1), columns[0]);
            assertEquals(r.upos().get(i), columns[3]);
            assertEquals(Integer.toString(r.dependencyTree().headOf(i)+1), columns[6]);
            assertEquals(r.dependencyTree().relationOf(i), columns[7]);
        }
        var doc = r.toDocument();
        assertEquals(r.text(), doc.text().toString());
        assertEquals(r.morphemes().size(), doc.get(Layers.TOKENS).size());
        assertEquals("VERB", doc.get(Layers.POS_TAGS).get(4).value());
        assertEquals(r.morphemes().getFirst(), doc.get(JapaneseLayers.MORPHEMES).getFirst().value());
        assertEquals(r.dependencyTree(), doc.get(JapaneseLayers.DEPENDENCIES).getFirst().value());
    }

    @Test void customParserReceivesExactUserTokens() throws IOException {
        var plain = JapaneseAnalyzer.builder().tokenizer(tokenizer(false)).dependencyParsing(false).build();
        assertArrayEquals(new String[]{"米","騒動"}, plain.analyze("米騒動").tokens());
        var a = JapaneseAnalyzer.builder().tokenizer(tokenizer(true)).dependencyParser((words,tags) -> {
            assertArrayEquals(new String[]{"米騒動"}, words);
            assertArrayEquals(new String[]{"NOUN"}, tags);
            return DependencyTree.of(new int[]{-1}, new String[]{"root"});
        }).build();
        assertEquals("米騒動", a.analyze("米騒動").dependencySample().orElseThrow().getTokens()[0]);
    }

    @Test void sentenceOffsetsAndBlankInput() throws IOException {
        AtomicInteger calls = new AtomicInteger();
        var a = JapaneseAnalyzer.builder().tokenizer(tokenizer(false)).dependencyParser((words,tags) -> {
            calls.incrementAndGet();
            int[] heads = new int[words.length];
            String[] labels = new String[words.length];
            heads[0] = -1;
            java.util.Arrays.fill(labels, "dep");
            labels[0] = "root";
            return DependencyTree.of(heads, labels);
        }).build();
        String text = "私は本を読みます。私は本を読みます。";
        var sentences = a.analyzeText(text);
        assertEquals(2, sentences.size());
        var second = sentences.get(1);
        assertEquals(9, second.startOffset());
        assertEquals("私", text.substring(second.absoluteSpan(0).getStart(), second.absoluteSpan(0).getEnd()));
        assertEquals(0, second.morphemes().getFirst().span().getStart());
        assertEquals(2, calls.get());
        assertTrue(a.analyze("  ").morphemes().isEmpty());
        assertEquals("", a.analyze("").toConllu());
        assertTrue(a.analyzeText(" ").isEmpty());
        assertEquals(2, calls.get());
    }

    @Test void sahenPolicyAndAlternativeModel() throws IOException {
        var a = JapaneseAnalyzer.builder().tokenizer(tokenizer(false)).sahenPolicy(SahenPolicy.ALWAYS_VERB)
                .dependencyParser(JapaneseGsdModel.createMaximumEntropyParser()).build();
        assertEquals(List.of("VERB"), a.analyze("開発").upos());
    }

    @Test void rejectAmbiguousOptions() throws IOException {
        assertThrows(IllegalStateException.class, () -> JapaneseAnalyzer.builder().addWord("本")
                .userDictionary(UnidicUserDictionary.builder().build()));
        assertThrows(IllegalStateException.class, () -> JapaneseAnalyzer.builder().tokenizer(tokenizer(false))
                .addWord("本").build());
    }

    @Test void literalAsteriskIsPreserved() throws IOException {
        var a = JapaneseAnalyzer.builder().tokenizer(tokenizer(false)).dependencyParsing(false).build();
        assertTrue(a.analyze("*").toConllu().contains("1\t*\t"));
    }

    @Test void returnedArraysAndListsAreDetached() throws IOException {
        var r = JapaneseAnalyzer.builder().tokenizer(tokenizer(false)).dependencyParsing(false).build().analyze("本");
        r.tokens()[0] = "changed";
        r.tags()[0] = "X";
        assertEquals("本", r.tokens()[0]);
        assertEquals("NOUN", r.tags()[0]);
        assertThrows(UnsupportedOperationException.class, () -> r.upos().add("X"));
    }
}
