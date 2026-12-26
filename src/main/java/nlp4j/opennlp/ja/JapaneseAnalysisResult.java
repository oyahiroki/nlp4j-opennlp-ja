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

import nlp4j.dictionary.ja.unidic.UnidicUposMapper;
import nlp4j.opennlp.depparse.DependencyTreeFormatter;
import nlp4j.tokenize.Token;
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
 *
 * The original morphemes and rawTokens are never modified by post-processing.
 * analysisTokens is the sequence used by the dependency parser and all aligned
 * token, UPOS, lemma, span and dependency accessors.
 */
public record JapaneseAnalysisResult(String text, int startOffset, List<Morpheme> morphemes,
        List<Token> rawTokens, List<Token> analysisTokens, DependencyTree dependencyTree) {

    public JapaneseAnalysisResult {
        Objects.requireNonNull(text);
        if (startOffset < 0)
            throw new IllegalArgumentException("Negative startOffset");
        morphemes = List.copyOf(morphemes);
        rawTokens = List.copyOf(rawTokens);
        analysisTokens = List.copyOf(analysisTokens);
        if (morphemes.size() != rawTokens.size()
                || (dependencyTree != null && dependencyTree.size() != analysisTokens.size()))
            throw new IllegalArgumentException("Mismatched token, tag or dependency count");

        validateSpans(text, rawTokens);
        validateSpans(text, analysisTokens);
        for (int i = 0; i < morphemes.size(); i++) {
            Morpheme m = morphemes.get(i);
            Token t = rawTokens.get(i);
            if (!m.surface().equals(t.surface()) || m.span().getStart() != t.start()
                    || m.span().getEnd() != t.end())
                throw new IllegalArgumentException("Raw token does not match morpheme");
        }
        validateAlignment(rawTokens, analysisTokens);
    }

    /** Original constructor for analyses without token post-processing. */
    public JapaneseAnalysisResult(String text, int startOffset, List<Morpheme> morphemes,
            List<String> upos, DependencyTree dependencyTree) {
        this(text, startOffset, morphemes, dependencyTree, toTokens(morphemes, upos));
    }

    private JapaneseAnalysisResult(String text, int startOffset, List<Morpheme> morphemes,
            DependencyTree dependencyTree, List<Token> tokens) {
        this(text, startOffset, morphemes, tokens, tokens, dependencyTree);
    }

    static List<Token> toTokens(List<Morpheme> morphemes, List<String> upos) {
        if (morphemes.size() != upos.size())
            throw new IllegalArgumentException("Mismatched token and tag count");
        var result = new ArrayList<Token>(morphemes.size());
        for (int i = 0; i < morphemes.size(); i++) {
            Morpheme m = morphemes.get(i);
            var features = m.features();
            // Preserve lexical values as-is (escape only in the output format).
            String lemma = features.size() <= 7 ? "_" : features.get(7);
            if (lemma.isBlank() || lemma.equals("*"))
                lemma = "_";
            String xpos = UnidicUposMapper.posKey(features);
            result.add(new Token(m.surface(), lemma, upos.get(i),
                    xpos.isBlank() || xpos.equals("*") ? "_" : xpos,
                    m.span().getStart(), m.span().getEnd()));
        }
        return List.copyOf(result);
    }

    private static void validateSpans(String text, List<Token> tokens) {
        int end = 0;
        for (Token token : tokens) {
            if (token.start() < end || token.end() > text.length()
                    || !text.substring(token.start(), token.end()).equals(token.surface()))
                throw new IllegalArgumentException("Invalid token span");
            end = token.end();
        }
    }

    /** Each processed token must cover one complete, contiguous run of raw tokens. */
    private static void validateAlignment(List<Token> raw, List<Token> processed) {
        int i = 0;
        for (Token token : processed) {
            int end = token.start();
            do {
                if (i == raw.size() || raw.get(i).start() != end || raw.get(i).end() > token.end())
                    throw new IllegalArgumentException("Post-processed token does not align with raw tokens");
                end = raw.get(i++).end();
            } while (end < token.end());
        }
        if (i != raw.size())
            throw new IllegalArgumentException("Post-processing omitted raw tokens");
    }

    /** Explicit alias for the original, unmodified native UniDic morphemes. */
    public List<Morpheme> rawMorphemes() {
        return morphemes;
    }

    /** Surfaces of the post-processed analysis tokens, in tree index order. */
    public String[] tokens() {
        return analysisTokens.stream().map(Token::surface).toArray(String[]::new);
    }

    public List<String> upos() {
        return analysisTokens.stream().map(Token::upos).toList();
    }

    public String[] tags() {
        return analysisTokens.stream().map(Token::upos).toArray(String[]::new);
    }

    /**
     * Lexical form of an analysis token, including a user entry's canonical
     * spelling or the normalized digits of a merged number. "_" means unavailable.
     */
    public String lemma(int tokenIndex) {
        return analysisTokens.get(tokenIndex).lemma();
    }

    /** Lemmas in the same order as tokens(), preserving the original surfaces. */
    public String[] lemmas() {
        return analysisTokens.stream().map(Token::lemma).toArray(String[]::new);
    }

    public boolean hasDependencyTree() {
        return dependencyTree != null;
    }

    /** OpenNLP's native sample, present only when a dependency tree was produced. */
    public Optional<DependencySample> dependencySample() {
        return dependencyTree == null ? Optional.empty()
                : Optional.of(new DependencySample(tokens(), tags(), dependencyTree));
    }

    /** Render the dependency tree. Requires a nonempty, parsed sentence. */
    public String toTree() {
        return DependencyTreeFormatter.toTree(requireDependencySample());
    }

    /** Render the dependency tree as XML, including original text and lemmas. */
    public String toXml() {
        return DependencyTreeFormatter.toXml(requireDependencySample(), text, lemmas());
    }

    private DependencySample requireDependencySample() {
        return dependencySample().orElseThrow(() -> new IllegalStateException(
                "No dependency tree: parse a nonempty sentence with dependency parsing enabled"));
    }

    /** Absolute UTF-16 span of an analysis token in the original input. */
    public Span absoluteSpan(int tokenIndex) {
        Token token = analysisTokens.get(tokenIndex);
        return new Span(startOffset + token.start(), startOffset + token.end());
    }

    /** A sentence-local OpenNLP Document with token, UPOS and Japanese layers. */
    public Document toDocument() {
        var words = new ArrayList<Annotation<String>>();
        var tags = new ArrayList<Annotation<String>>();
        var nativeTokens = new ArrayList<Annotation<Morpheme>>();
        var processedTokens = new ArrayList<Annotation<Token>>();
        for (Morpheme m : morphemes)
            nativeTokens.add(new Annotation<>(m.span(), m));
        for (Token token : analysisTokens) {
            Span span = new Span(token.start(), token.end());
            words.add(new Annotation<>(span, token.surface()));
            tags.add(new Annotation<>(span, token.upos()));
            processedTokens.add(new Annotation<>(span, token));
        }
        Span span = new Span(0, text.length());
        Document doc = Document.of(text)
                .with(Layers.SENTENCES, analysisTokens.isEmpty() ? List.of() : List.of(new Annotation<>(span, text)))
                .with(Layers.TOKENS, words).with(Layers.POS_TAGS, tags)
                .with(JapaneseLayers.MORPHEMES, nativeTokens)
                .with(JapaneseLayers.ANALYSIS_TOKENS, processedTokens);
        if (dependencyTree != null)
            doc = doc.with(JapaneseLayers.DEPENDENCIES, List.of(new Annotation<>(span, dependencyTree)));
        return doc;
    }

    /** CoNLL-U columns, with underscores for unavailable values and one-based head IDs. */
    public String toConllu() {
        if (analysisTokens.isEmpty())
            return "";
        var out = new StringBuilder("# text = ").append(text.replace('\r', ' ').replace('\n', ' ').replace('\t', ' '))
                .append('\n');
        for (int i = 0; i < analysisTokens.size(); i++) {
            Token token = analysisTokens.get(i);
            String head = dependencyTree == null ? "_" : Integer.toString(dependencyTree.headOf(i) + 1);
            String relation = dependencyTree == null ? "_" : dependencyTree.relationOf(i);
            String misc = i + 1 < analysisTokens.size() && token.end() == analysisTokens.get(i + 1).start()
                    ? "SpaceAfter=No" : "_";
            out.append(String.join("\t", Integer.toString(i + 1), token.surface(), field(token.lemma()),
                    field(token.upos()), field(token.xpos()), "_", head, field(relation), "_", misc)).append('\n');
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
