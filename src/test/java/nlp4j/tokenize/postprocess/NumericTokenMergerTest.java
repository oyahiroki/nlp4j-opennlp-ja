// SPDX-License-Identifier: Apache-2.0
package nlp4j.tokenize.postprocess;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import nlp4j.tokenize.Token;
import org.junit.jupiter.api.Test;

class NumericTokenMergerTest {
    private final NumericTokenMerger merger = new NumericTokenMerger();

    private static Token num(String surface, String lemma, int start) {
        return new Token(surface, lemma, "NUM", "名詞-数詞", start, start + surface.length());
    }

    @Test void mergesMultiDigitPiecesWithoutChangingInput() {
        var input = List.of(num("1", "一", 0), num("00", "ゼロ-zero", 1));
        var output = merger.process(input);
        assertEquals(List.of(num("100", "100", 0)), output);
        assertEquals(2, input.size());
        assertThrows(UnsupportedOperationException.class, () -> output.add(input.getFirst()));
        assertEquals(output, merger.process(output));
    }

    @Test void fullwidthAndMixedWidthKeepSourceAndLeadingZeros() {
        assertEquals(List.of(num("３０", "30", 0)),
                merger.process(List.of(num("３", "三", 0), num("０", "零", 1))));
        assertEquals(List.of(num("０0１", "001", 4)),
                merger.process(List.of(num("０", "零", 4), num("0", "零", 5), num("１", "一", 6))));
    }

    @Test void noMergeAcrossSpacePunctuationOrNonNumericTokens() {
        var input = List.of(num("3", "三", 0), num("0", "零", 2),
                new Token(".", ".", "PUNCT", "_", 3, 4), num("5", "五", 4),
                new Token("6", "six", "PROPN", "_", 5, 6), num("7", "七", 6),
                new Token("年", "年", "NOUN", "_", 7, 8), num("8", "八", 8),
                num("十", "十", 9), num("9", "九", 10));
        assertEquals(input, merger.process(input));
    }

    @Test void emptySingleAndAlreadyWholeNumbersAreUnchanged() {
        assertEquals(List.of(), merger.process(List.of()));
        var single = num("0", "零", 10);
        assertSame(single, merger.process(List.of(single)).getFirst());
        var whole = num("３０", "original", 0);
        assertSame(whole, merger.process(List.of(whole)).getFirst());
    }

    @Test void handlesMultipleRunsAndUnmatchedXpos() {
        var input = List.of(num("1", "一", 0), num("2", "二", 1),
                new Token("年", "年", "NOUN", "_", 2, 3),
                num("３", "三", 3), new Token("４", "四", "NUM", "OTHER", 4, 5));
        assertEquals(List.of(num("12", "12", 0), input.get(2),
                new Token("３４", "34", "NUM", "_", 3, 5)), merger.process(input));
    }
}
