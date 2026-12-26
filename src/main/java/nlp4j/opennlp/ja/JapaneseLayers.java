/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.opennlp.ja;

import nlp4j.tokenize.Token;
import opennlp.tools.depparse.DependencyTree;
import opennlp.tools.document.LayerKey;
import opennlp.tools.document.Layers;
import opennlp.tools.tokenize.lattice.Morpheme;

/** Additional typed OpenNLP document layers for the Japanese pipeline. */
public final class JapaneseLayers {
	private JapaneseLayers() {
	}

	/** Original, unmodified lattice morphemes, which may have different boundaries. */
	public static final LayerKey<Morpheme> MORPHEMES = Layers.key("ja-morphemes", Morpheme.class);
	/** Analysis tokens aligned with standard TOKENS, POS_TAGS and the dependency tree. */
	public static final LayerKey<Token> ANALYSIS_TOKENS = Layers.key("ja-analysis-tokens", Token.class);
	/** One tree per sentence, with indices local to that sentence. */
	public static final LayerKey<DependencyTree> DEPENDENCIES = Layers.key("ja-dependencies", DependencyTree.class);
}
