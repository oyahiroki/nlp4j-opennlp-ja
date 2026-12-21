/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.opennlp.ja;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import nlp4j.opennlp.depparse.DependencyTreeFormatter;
import opennlp.tools.depparse.DependencySample;
import opennlp.tools.depparse.DependencyTree;
import opennlp.tools.document.Annotation;
import opennlp.tools.document.Document;
import opennlp.tools.document.Layers;
import opennlp.tools.tokenize.lattice.Morpheme;
import opennlp.tools.util.Span;

/**
 * One sentence's immutable analysis. Spans and tree indices are sentence-local.
 * The startOffset gives its UTF-16 offset within the original input.
 * DependencyTree is null if parsing was disabled or no tokens were produced.
 */
public record JapaneseAnalysisResult(String text, int startOffset, List<Morpheme> morphemes, List<String> upos,
		DependencyTree dependencyTree) {
	public JapaneseAnalysisResult {
		Objects.requireNonNull(text);
		if (startOffset < 0)
			throw new IllegalArgumentException("Negative startOffset");
		morphemes = List.copyOf(morphemes);
		upos = List.copyOf(upos);
		if (upos.size() != morphemes.size() || (dependencyTree != null && dependencyTree.size() != upos.size()))
			throw new IllegalArgumentException("Mismatched token, tag or dependency count");
		int end = 0;
		for (Morpheme token : morphemes) {
			Span span = token.span();
			if (span.getStart() < end || span.getEnd() > text.length()
					|| !text.substring(span.getStart(), span.getEnd()).equals(token.surface()))
				throw new IllegalArgumentException("Invalid token span");
			end = span.getEnd();
		}
	}

	public String[] tokens() {
		return morphemes.stream().map(Morpheme::surface).toArray(String[]::new);
	}

	public String[] tags() {
		return upos.toArray(String[]::new);
	}

	/**
	 * UniDic lemma, including a user entry's canonical spelling. "_" means
	 * unavailable.
	 */
	public String lemma(int tokenIndex) {
		var features = morphemes.get(tokenIndex).features();
		if (features.size() <= 7)
			return "_";
		String lemma = features.get(7);
		return lemma.isBlank() || lemma.equals("*") ? "_" : lemma;
	}

	/**
	 * Lemmas in the same order as tokens(), without changing the original surfaces.
	 */
	public String[] lemmas() {
		String[] result = new String[morphemes.size()];
		for (int i = 0; i < result.length; i++)
			result[i] = lemma(i);
		return result;
	}

	public boolean hasDependencyTree() {
		return dependencyTree != null;
	}

	/**
	 * OpenNLP's native sample, present only when a dependency tree was produced.
	 */
	public Optional<DependencySample> dependencySample() {
		return dependencyTree == null ? Optional.empty()
				: Optional.of(new DependencySample(tokens(), tags(), dependencyTree));
	}

	/** Render the dependency tree. Requires a nonempty, parsed sentence. */
	public String toTree() {
		return DependencyTreeFormatter.toTree(requireDependencySample());
	}

	/** Render the dependency tree as XML, including the original sentence text. */
	public String toXml() {
		return DependencyTreeFormatter.toXml(requireDependencySample(), text);
	}

	private DependencySample requireDependencySample() {
		return dependencySample().orElseThrow(() -> new IllegalStateException(
				"No dependency tree: parse a nonempty sentence with dependency parsing enabled"));
	}

	/** Absolute UTF-16 span within the original text supplied to analyzeText. */
	public Span absoluteSpan(int tokenIndex) {
		Span span = morphemes.get(tokenIndex).span();
		return new Span(startOffset + span.getStart(), startOffset + span.getEnd());
	}

	/** A sentence-local OpenNLP Document with token, UPOS and Japanese layers. */
	public Document toDocument() {
		var words = new ArrayList<Annotation<String>>();
		var tags = new ArrayList<Annotation<String>>();
		var nativeTokens = new ArrayList<Annotation<Morpheme>>();
		for (int i = 0; i < morphemes.size(); i++) {
			Morpheme m = morphemes.get(i);
			words.add(new Annotation<>(m.span(), m.surface()));
			tags.add(new Annotation<>(m.span(), upos.get(i)));
			nativeTokens.add(new Annotation<>(m.span(), m));
		}
		Span span = new Span(0, text.length());
		Document doc = Document.of(text)
				.with(Layers.SENTENCES, morphemes.isEmpty() ? List.of() : List.of(new Annotation<>(span, text)))
				.with(Layers.TOKENS, words).with(Layers.POS_TAGS, tags).with(JapaneseLayers.MORPHEMES, nativeTokens);
		if (dependencyTree != null)
			doc = doc.with(JapaneseLayers.DEPENDENCIES, List.of(new Annotation<>(span, dependencyTree)));
		return doc;
	}

	/**
	 * CoNLL-U columns, with underscores for unavailable values and one-based head
	 * IDs.
	 */
	public String toConllu() {
		if (morphemes.isEmpty())
			return "";
		var out = new StringBuilder("# text = ").append(text.replace('\r', ' ').replace('\n', ' ').replace('\t', ' '))
				.append('\n');
		for (int i = 0; i < morphemes.size(); i++) {
			Morpheme m = morphemes.get(i);
			String head = dependencyTree == null ? "_" : Integer.toString(dependencyTree.headOf(i) + 1);
			String relation = dependencyTree == null ? "_" : dependencyTree.relationOf(i);
			String misc = i + 1 < morphemes.size() && m.span().getEnd() == morphemes.get(i + 1).span().getStart()
					? "SpaceAfter=No"
					: "_";
			String lemma = lemma(i);
			out.append(String.join("\t", Integer.toString(i + 1), m.surface(), field(lemma), field(upos.get(i)),
					field(nlp4j.dictionary.ja.unidic.UnidicUposMapper.posKey(m.features())), "_", head, field(relation),
					"_", misc)).append('\n');
		}
		return out.append('\n').toString();
	}

	private static String field(String value) {
		return value.isBlank() || value.equals("*") ? "_"
				: value.replace('\t', ' ').replace('\r', ' ').replace('\n', ' ');
	}

	@Override
	public String toString() {
		return toConllu();
	}
}
