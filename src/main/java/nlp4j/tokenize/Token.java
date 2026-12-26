/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.tokenize;

import java.util.Objects;

/**
 * An engine-independent token with a source surface, lexical form and POS tags.
 * Offsets are half-open, sentence-local Java UTF-16 offsets. An unavailable
 * lemma or engine-specific POS (XPOS) is represented by "_".
 */
public record Token(String surface, String lemma, String upos, String xpos, int start, int end) {
    public Token {
        Objects.requireNonNull(surface, "surface");
        Objects.requireNonNull(lemma, "lemma");
        Objects.requireNonNull(upos, "upos");
        Objects.requireNonNull(xpos, "xpos");
        if (start < 0 || end <= start || end - start != surface.length())
            throw new IllegalArgumentException("Invalid token offsets");
    }
}
