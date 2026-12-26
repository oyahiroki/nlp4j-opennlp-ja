/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.tokenize.postprocess;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import nlp4j.tokenize.Token;

/**
 * Merges adjacent NUM tokens consisting solely of ASCII or fullwidth digits.
 * Neither spaces, punctuation, counters nor kanji numerals are merged.
 * Original surfaces and offsets are preserved; only the lemma of a merged
 * token is normalized to ASCII digits (including leading zeros).
 */
public final class NumericTokenMerger implements TokenPostProcessor {
    private static final Pattern DIGITS = Pattern.compile("[0-9０-９]+");

    @Override
    public List<Token> process(List<Token> tokens) {
        var result = new ArrayList<Token>();
        for (int i = 0; i < tokens.size();) {
            Token first = tokens.get(i);
            if (!isDigits(first)) {
                result.add(first);
                i++;
                continue;
            }
            int j = i + 1;
            int end = first.end();
            String xpos = first.xpos();
            var surface = new StringBuilder(first.surface());
            while (j < tokens.size()) {
                Token next = tokens.get(j);
                if (next.start() != end || !isDigits(next))
                    break;
                surface.append(next.surface());
                end = next.end();
                if (!xpos.equals(next.xpos()))
                    xpos = "_";
                j++;
            }
            if (j == i + 1) {
                result.add(first);
            } else {
                String merged = surface.toString();
                result.add(new Token(merged, asciiDigits(merged), "NUM", xpos, first.start(), end));
            }
            i = j;
        }
        return List.copyOf(result);
    }

    private static boolean isDigits(Token token) {
        return "NUM".equals(token.upos()) && DIGITS.matcher(token.surface()).matches();
    }

    private static String asciiDigits(String surface) {
        var result = new StringBuilder(surface.length());
        for (char c : surface.toCharArray())
            result.append(c >= '０' && c <= '９' ? (char) ('0' + c - '０') : c);
        return result.toString();
    }
}
