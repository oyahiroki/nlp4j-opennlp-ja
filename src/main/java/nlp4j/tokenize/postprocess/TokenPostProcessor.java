/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.tokenize.postprocess;

import java.util.List;
import nlp4j.tokenize.Token;

/** A token-sequence transformation independent of the analysis engine. */
@FunctionalInterface
public interface TokenPostProcessor {
    /** Returns the transformed tokens in source order without modifying the input. */
    List<Token> process(List<Token> tokens);
}
