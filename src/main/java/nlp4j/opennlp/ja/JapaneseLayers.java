/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.opennlp.ja;

import opennlp.tools.depparse.DependencyTree;
import opennlp.tools.document.LayerKey;
import opennlp.tools.document.Layers;
import opennlp.tools.tokenize.lattice.Morpheme;

/** Additional typed OpenNLP document layers for the Japanese pipeline. */
public final class JapaneseLayers {
	private JapaneseLayers() {
	}

	public static final LayerKey<Morpheme> MORPHEMES = Layers.key("ja-morphemes", Morpheme.class);
	/** One tree per sentence, with indices local to that sentence. */
	public static final LayerKey<DependencyTree> DEPENDENCIES = Layers.key("ja-dependencies", DependencyTree.class);
}
