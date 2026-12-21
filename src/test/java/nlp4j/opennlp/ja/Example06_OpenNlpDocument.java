// SPDX-License-Identifier: Apache-2.0
package nlp4j.opennlp.ja;

import java.io.IOException;
import opennlp.tools.document.Document;
import opennlp.tools.document.Layers;

/** Access native OpenNLP token annotations and the sentence dependency tree. */
public final class Example06_OpenNlpDocument {
    public static void main(String[] args) throws IOException {
        var analyzer = JapaneseAnalyzer.builder()
                .installIfMissing(!Boolean.getBoolean("unidic.offline"))
                .build();

        for (var result : analyzer.analyzeText("私は本を読みます。彼は音楽を聴きます。")) {
            Document document = result.toDocument();
            var tokens = document.get(Layers.TOKENS);
            var tags = document.get(Layers.POS_TAGS);
            var tree = result.dependencyTree();
            for (int i = 0; i < tokens.size(); i++) {
                System.out.printf("%s\t%s\t%d\t%s%n", tokens.get(i).value(),
                        tags.get(i).value(), tree.headOf(i), tree.relationOf(i));
            }
        }
    }
}
