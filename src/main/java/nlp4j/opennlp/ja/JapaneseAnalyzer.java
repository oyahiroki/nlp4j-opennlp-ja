/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.opennlp.ja;

import java.io.IOException;
import java.nio.file.Path;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import nlp4j.dictionary.Dictionary;
import nlp4j.dictionary.DictionaryEntry;
import nlp4j.dictionary.ja.unidic.SahenPolicy;
import nlp4j.dictionary.ja.unidic.Unidic;
import nlp4j.dictionary.ja.unidic.UnidicUposMapper;
import nlp4j.dictionary.ja.unidic.UnidicUserDictionary;
import nlp4j.model.ja.dependency.gsd.JapaneseGsdModel;
import nlp4j.tokenize.Token;
import nlp4j.tokenize.postprocess.NumericTokenMerger;
import opennlp.tools.depparse.DependencyParser;
import opennlp.tools.depparse.DependencyTree;
import opennlp.tools.tokenize.lattice.LatticeTokenizer;
import opennlp.tools.tokenize.lattice.MecabDictionary;
import opennlp.tools.tokenize.lattice.Morpheme;
import opennlp.tools.util.ResourceLimits;

/** Reusable Japanese analysis pipeline. Reuse an instance across sentences. */
public final class JapaneseAnalyzer {
	private final LatticeTokenizer tokenizer;
	private final UnidicUposMapper mapper;
	private final DependencyParser parser;
	private final boolean mergeNumericTokens;

	private JapaneseAnalyzer(LatticeTokenizer tokenizer, UnidicUposMapper mapper, DependencyParser parser,
			boolean mergeNumericTokens) {
		this.tokenizer = tokenizer;
		this.mapper = mapper;
		this.parser = parser;
		this.mergeNumericTokens = mergeNumericTokens;
	}

	public static Builder builder() {
		return new Builder();
	}

	/** Analyzes one sentence, optionally merging adjacent numeric tokens before parsing. */
	public synchronized JapaneseAnalysisResult analyze(String sentence) {
		return analyzeSentence(Objects.requireNonNull(sentence), 0);
	}

	/**
	 * Uses the JDK Japanese sentence BreakIterator. Each result has sentence-local
	 * token indices and spans, plus its UTF-16 start offset in the supplied text.
	 * Blank sentences are omitted. For precise domain-specific boundaries, call
	 * analyze().
	 */
	public synchronized List<JapaneseAnalysisResult> analyzeText(String text) {
		Objects.requireNonNull(text);
		BreakIterator iterator = BreakIterator.getSentenceInstance(Locale.JAPANESE);
		iterator.setText(text);
		var results = new ArrayList<JapaneseAnalysisResult>();
		for (int start = iterator.first(),
				end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
			String sentence = text.substring(start, end);
			if (!sentence.isBlank())
				results.add(analyzeSentence(sentence, start));
		}
		return List.copyOf(results);
	}

	private JapaneseAnalysisResult analyzeSentence(String sentence, int startOffset) {
		List<Morpheme> morphemes = tokenizer.analyze(sentence);
		String[] tags = mapper.map(morphemes, Morpheme::features);
		List<Token> rawTokens = JapaneseAnalysisResult.toTokens(morphemes, List.of(tags));
		List<Token> tokens = mergeNumericTokens ? new NumericTokenMerger().process(rawTokens) : rawTokens;
		DependencyTree tree = null;
		if (parser != null && !tokens.isEmpty()) {
			String[] words = tokens.stream().map(Token::surface).toArray(String[]::new);
			String[] parserTags = tokens.stream().map(Token::upos).toArray(String[]::new);
			tree = parser.parse(words, parserTags);
		}
		return new JapaneseAnalysisResult(sentence, startOffset, morphemes, rawTokens, tokens, tree);
	}

	/** Instances are configured before loading the dictionary and model. */
	public static final class Builder {
		private boolean dependencyParsing = true;
		private boolean mergeNumericTokens;
		private boolean installIfMissing;
		private SahenPolicy sahenPolicy = SahenPolicy.AUTO;
		private UnidicUserDictionary users;
		private UnidicUserDictionary.Builder userBuilder;
		private LatticeTokenizer tokenizer;
		private DependencyParser parser;

		private Builder() {
		}

		public Builder dependencyParsing(boolean enabled) {
			dependencyParsing = enabled;
			return this;
		}

		/**
		 * Merge contiguous ASCII/fullwidth digit tokens tagged NUM before dependency
		 * parsing. Also applies in morphology-only mode. Disabled by default.
		 */
		public Builder mergeNumericTokens(boolean enabled) {
			mergeNumericTokens = enabled;
			return this;
		}

		/** Opt in to the one-time dictionary download. Defaults to offline loading. */
		public Builder installIfMissing(boolean enabled) {
			installIfMissing = enabled;
			return this;
		}

		public Builder sahenPolicy(SahenPolicy policy) {
			sahenPolicy = Objects.requireNonNull(policy);
			return this;
		}

		/** Use a prebuilt dictionary, including any CSV, JSONL or stream sources. */
		public Builder userDictionary(UnidicUserDictionary dictionary) {
			if (userBuilder != null)
				throw new IllegalStateException("Use either userDictionary or add methods");
			users = Objects.requireNonNull(dictionary);
			return this;
		}

		private UnidicUserDictionary.Builder additions() {
			if (users != null)
				throw new IllegalStateException("Use either userDictionary or add methods");
			if (userBuilder == null)
				userBuilder = UnidicUserDictionary.builder();
			return userBuilder;
		}

		public Builder addWord(String surface) {
			additions().add(surface);
			return this;
		}

		public Builder addWord(String surface, String reading) {
			additions().add(surface, reading);
			return this;
		}

		/** Add an engine-independent NLP4J dictionary to the user lexicon. */
		public Builder addDictionary(Dictionary dictionary) {
			additions().addAll(Objects.requireNonNull(dictionary));
			return this;
		}

		/**
		 * Add an engine-independent entry with metadata such as UPOS, reading and
		 * aliases.
		 */
		public Builder addEntry(DictionaryEntry entry) {
			additions().add(Objects.requireNonNull(entry));
			return this;
		}

		/**
		 * Register a noun and its alternate spellings with the same canonical lemma.
		 * Like addWord, this uses the UniDic adapter's default noun settings. This also
		 * enables alias expansion for the entire user lexicon. A subsequent
		 * expandAliases(false) disables that expansion.
		 */
		public Builder addWordWithAliases(String canonical, String... aliases) {
			var entry = DictionaryEntry.builder().surface(canonical).lemma(canonical);
			for (String alias : Objects.requireNonNull(aliases)) {
				entry.alias(alias);
			}
			return addEntry(entry.build()).expandAliases(true);
		}

		/**
		 * Expand the aliases of registered entries into individual UniDic rows.
		 * Disabled by default, unless addWordWithAliases is used. For a prebuilt user
		 * dictionary, configure expansion before passing it to this builder.
		 */
		public Builder expandAliases(boolean enabled) {
			additions().expandAliases(enabled);
			return this;
		}

		public Builder addCsv(Path file) throws IOException {
			additions().addCsv(file);
			return this;
		}

		public Builder addJsonl(Path file) throws IOException {
			additions().addJsonl(file);
			return this;
		}

		/**
		 * Use an already loaded tokenizer (the caller is responsible for
		 * UniDic-compatible features).
		 */
		public Builder tokenizer(LatticeTokenizer value) {
			tokenizer = Objects.requireNonNull(value);
			return this;
		}

		/**
		 * Override the bundled UD Japanese-GSD feedforward parser with a compatible
		 * parser.
		 */
		public Builder dependencyParser(DependencyParser value) {
			parser = Objects.requireNonNull(value);
			return this;
		}

		/** Prepare the additional lexicon without loading the large base dictionary. */
		UnidicUserDictionary buildUserDictionary() {
			return userBuilder == null ? users : userBuilder.build();
		}

		public JapaneseAnalyzer build() throws IOException {
			if (tokenizer != null && (users != null || userBuilder != null))
				throw new IllegalStateException("Apply user dictionaries before supplying a tokenizer");
			if (!dependencyParsing && parser != null)
				throw new IllegalStateException("A custom parser requires dependencyParsing(true)");
			LatticeTokenizer loaded = tokenizer;
			if (loaded == null) {
				UnidicUserDictionary user = buildUserDictionary();
				if (ResourceLimits.MAX_MATRIX_CELLS < 240452888)
					throw new IllegalStateException("Start Java with -Dopennlp.max.matrix.cells=240452888");
				if (installIfMissing && !Unidic.isAvailable())
					Unidic.install();
				MecabDictionary dictionary = user == null ? Unidic.load(MecabDictionary::load)
						: Unidic.load(MecabDictionary::load, user);
				loaded = new LatticeTokenizer(dictionary);
			}
			DependencyParser selected = dependencyParsing ? (parser == null ? JapaneseGsdModel.createParser() : parser)
					: null;
			return new JapaneseAnalyzer(loaded, UnidicUposMapper.builder().sahenPolicy(sahenPolicy).build(), selected,
					mergeNumericTokens);
		}
	}
}
