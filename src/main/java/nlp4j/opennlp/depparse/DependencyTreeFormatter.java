/*
 * Copyright (C) 2026 Hiroki OYA
 *
 * Licensed under the Apache License, Version 2.0
 */
package nlp4j.opennlp.depparse;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import opennlp.tools.depparse.DependencySample;
import opennlp.tools.depparse.DependencyTree;

/**
 * Human-readable and XML views of an OpenNLP dependency sample. Siblings are
 * displayed in original token order. No parser or dictionary is loaded.
 */
public final class DependencyTreeFormatter {
	private DependencyTreeFormatter() {
	}

	/** Print the root and its descendants with Unicode tree connectors. */
	public static String toTree(DependencySample sample) {
		var data = new TreeData(sample);
		var out = new StringBuilder();
		var stack = new ArrayDeque<TreeFrame>();
		stack.push(new TreeFrame(data.tree.root(), "", true, true));

		while (!stack.isEmpty()) {
			var frame = stack.pop();
			int index = frame.index();
			if (!frame.root()) {
				out.append(frame.prefix()).append(frame.last() ? "└── " : "├── ");
			}
			out.append(display(data.tokens[index])).append(" [").append(display(data.tags[index])).append("] (")
					.append(display(data.tree.relationOf(index))).append(")\n");

			String prefix = frame.root() ? "" : frame.prefix() + (frame.last() ? "    " : "│   ");
			List<Integer> children = data.children.get(index);
			for (int i = children.size() - 1; i >= 0; i--) {
				stack.push(new TreeFrame(children.get(i), prefix, i == children.size() - 1, false));
			}
		}
		return out.toString();
	}

	/**
	 * Export a nested XML tree. The sample's tags are written as UPOS. No sentence
	 * text is inferred, because a dependency sample does not preserve whitespace.
	 */
	public static String toXml(DependencySample sample) {
		return toXml(sample, null);
	}

	/**
	 * Export a nested XML tree, optionally including the original sentence text.
	 * Token IDs are one-based and preserve original order independently of nesting.
	 * Each nested token depends on its parent. Invalid XML 1.0 characters are
	 * rejected.
	 *
	 * @param sample       an OpenNLP dependency sample with UPOS tags
	 * @param originalText original sentence text, or null to omit the text
	 *                     attribute
	 * @return an indented XML fragment with a sentence root element
	 */
	public static String toXml(DependencySample sample, String originalText) {
		return toXml(sample, originalText, null);
	}

	/**
	 * Export XML with optional lemmas in the original token order.
	 * Pass null for lemmas when lexical forms are unavailable.
	 */
	public static String toXml(DependencySample sample, String originalText, String[] lemmas) {
		var data = new TreeData(sample);
		if (lemmas != null && lemmas.length != data.tokens.length)
			throw new IllegalArgumentException("Mismatched lemma count");
		var out = new StringBuilder("<sentence");
		if (originalText != null)
			attribute(out, "text", originalText);
		out.append(">\n");
		var stack = new ArrayDeque<XmlFrame>();
		stack.push(new XmlFrame(data.tree.root(), 1, false));

		while (!stack.isEmpty()) {
			var frame = stack.pop();
			int index = frame.index();
			out.append("  ".repeat(frame.depth()));
			if (frame.closing()) {
				out.append("</token>\n");
				continue;
			}
			out.append("<token");
			attribute(out, "id", Integer.toString(index + 1));
			attribute(out, "surface", data.tokens[index]);
			if (lemmas != null)
				attribute(out, "lemma", Objects.requireNonNull(lemmas[index], "lemma"));
			attribute(out, "upos", data.tags[index]);
			attribute(out, "relation", data.tree.relationOf(index));

			List<Integer> children = data.children.get(index);
			if (children.isEmpty()) {
				out.append("/>\n");
			} else {
				out.append(">\n");
				stack.push(new XmlFrame(index, frame.depth(), true));
				for (int i = children.size() - 1; i >= 0; i--)
					stack.push(new XmlFrame(children.get(i), frame.depth() + 1, false));
			}
		}
		return out.append("</sentence>\n").toString();
	}

	/**
	 * Escape attribute values, including whitespace preserved as character
	 * references.
	 */
	private static void attribute(StringBuilder out, String name, String value) {
		out.append(' ').append(name).append("=\"");
		value.codePoints().forEach(cp -> {
			switch (cp) {
			case '&' -> out.append("&amp;");
			case '<' -> out.append("&lt;");
			case '>' -> out.append("&gt;");
			case '"' -> out.append("&quot;");
			case '\'' -> out.append("&apos;");
			case '\t' -> out.append("&#9;");
			case '\n' -> out.append("&#10;");
			case '\r' -> out.append("&#13;");
			default -> {
				if (cp >= 0x20 && cp <= 0xD7FF || cp >= 0xE000 && cp <= 0xFFFD || cp >= 0x10000 && cp <= 0x10FFFF)
					out.appendCodePoint(cp);
				else
					throw new IllegalArgumentException("Not an XML 1.0 character: U+" + Integer.toHexString(cp));
			}
			}
		});
		out.append('"');
	}

	/** Keep each token on one console line, including control characters. */
	private static String display(String value) {
		var out = new StringBuilder();
		value.codePoints().forEach(cp -> {
			switch (cp) {
			case '\\' -> out.append("\\\\");
			case '\r' -> out.append("\\r");
			case '\n' -> out.append("\\n");
			case '\t' -> out.append("\\t");
			default -> {
				if (Character.isISOControl(cp))
					out.append(String.format("\\u%04x", cp));
				else
					out.appendCodePoint(cp);
			}
			}
		});
		return out.toString();
	}

	private record TreeFrame(int index, String prefix, boolean last, boolean root) {
	}

	private record XmlFrame(int index, int depth, boolean closing) {
	}

	/** Index children once, using the validated native tree. */
	private static final class TreeData {
		final String[] tokens;
		final String[] tags;
		final DependencyTree tree;
		final List<List<Integer>> children = new ArrayList<>();

		TreeData(DependencySample sample) {
			Objects.requireNonNull(sample, "sample");
			tokens = sample.getTokens();
			tags = sample.getTags();
			tree = sample.getTree();
			for (int i = 0; i < tokens.length; i++)
				children.add(new ArrayList<>());
			for (int i = 0; i < tokens.length; i++) {
				int head = tree.headOf(i);
				if (head >= 0)
					children.get(head).add(i);
			}
		}
	}
}
