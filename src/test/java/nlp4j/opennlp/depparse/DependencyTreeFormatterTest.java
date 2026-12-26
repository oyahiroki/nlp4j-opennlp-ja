// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.depparse;

import static org.junit.jupiter.api.Assertions.*;

import java.io.StringReader;
import java.util.HashSet;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import opennlp.tools.depparse.DependencySample;
import opennlp.tools.depparse.DependencyTree;

class DependencyTreeFormatterTest {
    private static DependencySample japanese() {
        return new DependencySample(
                new String[]{"自然言語処理", "で", "米騒動", "を", "調べる", "。"},
                new String[]{"NOUN", "ADP", "NOUN", "ADP", "VERB", "PUNCT"},
                DependencyTree.of(new int[]{4, 0, 4, 2, -1, 4},
                        new String[]{"obl", "case", "obj", "case", "root", "punct"}));
    }

    private static Element parse(String xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml))).getDocumentElement();
    }

    @Test void treeMatchesExpectedHierarchy() {
        assertEquals("""
                調べる [VERB] (root)
                ├── 自然言語処理 [NOUN] (obl)
                │   └── で [ADP] (case)
                ├── 米騒動 [NOUN] (obj)
                │   └── を [ADP] (case)
                └── 。 [PUNCT] (punct)
                """, DependencyTreeFormatter.toTree(japanese()));
    }

    @Test void xmlPreservesAllNativeDependenciesAndTokenIds() throws Exception {
        var sample = japanese();
        String text = "自然言語処理で米騒動を調べる。";
        var document = parse(DependencyTreeFormatter.toXml(sample, text));
        assertEquals("sentence", document.getTagName());
        assertEquals(text, document.getAttribute("text"));
        var tokens = document.getElementsByTagName("token");
        assertEquals(sample.getTree().size(), tokens.getLength());
        Set<Integer> ids = new HashSet<>();
        for (int i = 0; i < tokens.getLength(); i++) {
            Element e = (Element) tokens.item(i);
            int index = Integer.parseInt(e.getAttribute("id")) - 1;
            assertTrue(ids.add(index));
            assertEquals(sample.getTokens()[index], e.getAttribute("surface"));
            assertEquals(sample.getTags()[index], e.getAttribute("upos"));
            assertEquals(sample.getTree().relationOf(index), e.getAttribute("relation"));
            Element parent = (Element) e.getParentNode();
            int head = parent.getTagName().equals("sentence") ? -1
                    : Integer.parseInt(parent.getAttribute("id")) - 1;
            assertEquals(sample.getTree().headOf(index), head);
        }
    }

    @Test void singleTokenAndNoInferredText() throws Exception {
        var sample = new DependencySample(new String[]{"Hello"}, new String[]{"INTJ"},
                DependencyTree.of(new int[]{-1}, new String[]{"root"}));
        assertEquals("Hello [INTJ] (root)\n", DependencyTreeFormatter.toTree(sample));
        var root = parse(DependencyTreeFormatter.toXml(sample));
        assertFalse(root.hasAttribute("text"));
        assertEquals("1", ((Element) root.getElementsByTagName("token").item(0)).getAttribute("id"));
    }

    @Test void xmlAttributeEscapesRoundTrip() throws Exception {
        String special = "A&B<\"C\">'\t\r\n😀";
        var sample = new DependencySample(new String[]{special}, new String[]{"X&Y"},
                DependencyTree.of(new int[]{-1}, new String[]{"root"}));
        String xml = DependencyTreeFormatter.toXml(sample, special, new String[]{special});
        assertTrue(xml.contains("&amp;"));
        assertTrue(xml.contains("&quot;"));
        assertTrue(xml.contains("&#10;"));
        Element document = parse(xml);
        assertEquals(special, document.getAttribute("text"));
        Element token = (Element) document.getElementsByTagName("token").item(0);
        assertEquals(special, token.getAttribute("surface"));
        assertEquals(special, token.getAttribute("lemma"));
        assertThrows(IllegalArgumentException.class, () -> DependencyTreeFormatter.toXml(sample, special, new String[0]));
        assertEquals("X&Y", token.getAttribute("upos"));
        assertEquals(1, DependencyTreeFormatter.toTree(sample).lines().count());
    }

    @Test void illegalXmlCharacterFailsClearly() {
        var sample = new DependencySample(new String[]{"a\u0000b"}, new String[]{"X"},
                DependencyTree.of(new int[]{-1}, new String[]{"root"}));
        assertThrows(IllegalArgumentException.class, () -> DependencyTreeFormatter.toXml(sample));
    }

    @Test void nestedLastChildHasNoContinuationLine() {
        var sample = new DependencySample(new String[]{"a","b","c"}, new String[]{"NOUN","NOUN","VERB"},
                DependencyTree.of(new int[]{2,0,-1}, new String[]{"obj","case","root"}));
        assertEquals("""
                c [VERB] (root)
                └── a [NOUN] (obj)
                    └── b [NOUN] (case)
                """, DependencyTreeFormatter.toTree(sample));
    }
}
