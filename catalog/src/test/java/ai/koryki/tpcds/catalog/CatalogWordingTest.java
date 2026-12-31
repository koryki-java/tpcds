/*
 * Copyright 2025-2026 Johannes Zemlin
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package ai.koryki.tpcds.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The wording of the catalog. Every language has one model with the same names, so that a query
 * means the same in all; they differ in labels, comments and descriptions, and none may leave one
 * out.
 */
class CatalogWordingTest {

    private static final Path DIR = Path.of("src/main/resources/ai/koryki/duckdb/databases/tpcds");
    private static final List<String> TRANSLATIONS = List.of("de", "es", "fr", "it", "pt");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void everyTranslationHasTheNamesOfEnglish() throws IOException {
        JsonNode en = read("model/en/model.json");
        for (String language : TRANSLATIONS) {
            JsonNode model = read("model/" + language + "/model.json");
            assertEquals(names(en), names(model), language);
            assertNotEquals(text(en, "description"), text(model, "description"), language);
            Map<String, String> translated = wording(model);
            wording(en)
                    .forEach(
                            (where, comment) ->
                                    assertNotEquals(
                                            comment,
                                            translated.get(where),
                                            language + ": " + where + " is not translated"));
        }
    }

    @Test
    void everyLabelIsThereAndTellsItsColumn() throws IOException {
        List<String> languages = new ArrayList<>(TRANSLATIONS);
        languages.add("en");
        for (String language : languages) {
            for (JsonNode entity : read("model/" + language + "/model.json").get("entities")) {
                Set<String> labels = new HashSet<>();
                for (JsonNode a : entity.get("attributes")) {
                    String label = text(a, "label");
                    assertTrue(
                            labels.add(label.toLowerCase(Locale.ROOT)),
                            language
                                    + ": two columns of "
                                    + text(entity, "name")
                                    + " are "
                                    + label);
                }
            }
        }
    }

    @Test
    void theSchemaSaysWhatTheEnglishModelSays() throws IOException {
        Map<String, JsonNode> tables = new HashMap<>();
        read("db.json").get("tables").forEach(t -> tables.put(text(t, "name"), t));
        for (JsonNode entity : read("model/en/model.json").get("entities")) {
            JsonNode table = tables.get(text(entity, "table"));
            assertEquals(text(entity, "label"), text(table, "label"));
            assertEquals(text(entity, "description"), text(table, "description"));
            Map<String, JsonNode> columns = new HashMap<>();
            table.get("columns").forEach(c -> columns.put(text(c, "name"), c.get("concept")));
            for (JsonNode a : entity.get("attributes")) {
                JsonNode concept = columns.get(text(a, "column"));
                assertEquals(text(a, "label"), text(concept, "label"));
                assertEquals(text(a, "comment"), text(concept, "comment"));
            }
        }
    }

    @Test
    void everyMeasureHasWordsInEveryLanguage() throws IOException {
        for (String language : TRANSLATIONS) {
            assertEquals(
                    measures("measures.json"),
                    measures("model/" + language + "/measures.json"),
                    language);
        }
    }

    private static Set<String> measures(String file) throws IOException {
        Set<String> names = new HashSet<>();
        for (Map.Entry<String, JsonNode> table : read(file).get("tables").properties()) {
            for (JsonNode m : table.getValue()) {
                text(m, "label");
                text(m, "description");
                names.add(table.getKey() + "." + text(m, "name"));
            }
        }
        return names;
    }

    private static Map<String, String> names(JsonNode model) {
        Map<String, String> names = new TreeMap<>();
        for (JsonNode entity : model.get("entities")) {
            names.put(text(entity, "name"), text(entity, "table"));
            for (JsonNode a : entity.get("attributes")) {
                names.put(text(entity, "name") + "." + text(a, "name"), text(a, "column"));
            }
        }
        model.get("links").forEach(l -> names.put(text(l, "name"), l.get("relations").toString()));
        return names;
    }

    private static Map<String, String> wording(JsonNode model) {
        Map<String, String> comments = new TreeMap<>();
        for (JsonNode entity : model.get("entities")) {
            text(entity, "label");
            text(entity, "description");
            comments.put(text(entity, "name"), text(entity, "comment"));
            for (JsonNode a : entity.get("attributes")) {
                comments.put(text(entity, "name") + "." + text(a, "name"), text(a, "comment"));
            }
        }
        for (JsonNode link : model.get("links")) {
            text(link, "label");
            text(link, "description");
            comments.put(text(link, "name"), text(link, "comment"));
        }
        return comments;
    }

    private static JsonNode read(String file) {
        return JSON.readTree(DIR.resolve(file).toFile());
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        assertTrue(
                value != null && !value.asString().isBlank(), () -> "no " + field + " in " + node);
        return value.asString();
    }
}
