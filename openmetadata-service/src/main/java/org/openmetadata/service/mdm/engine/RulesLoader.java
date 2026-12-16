/*
 *  Copyright 2021 Collate
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *  http://www.apache.org/licenses/LICENSE-2.0
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package org.openmetadata.service.mdm.engine;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

/** Loads the packaged MDM rule JSON from {@code json/data/mdm/} on the classpath. */
public final class RulesLoader {
  public static final String RULES_DIRECTORY = "json/data/mdm/";
  private static final String ELEMENTS = "elements.json";
  private static final String MATRIX = "matrix.json";
  private static final String PROTOTYPES = "prototypes.json";

  private static final ObjectMapper MAPPER =
      new ObjectMapper()
          .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
          .setDefaultSetterInfo(JsonSetter.Value.forValueNulls(Nulls.AS_EMPTY));

  private RulesLoader() {}

  public static RuleSet load() {
    return load(RULES_DIRECTORY);
  }

  public static RuleSet load(String resourceDirectory) {
    JsonNode elementsDoc = readTree(resourceDirectory + ELEMENTS);
    List<ElementRule> elements =
        convert(elementsDoc.get("elements"), new TypeReference<List<ElementRule>>() {});
    Matrix matrix = convert(readTree(resourceDirectory + MATRIX), new TypeReference<Matrix>() {});
    PrototypeRules prototypes =
        convert(readTree(resourceDirectory + PROTOTYPES), new TypeReference<PrototypeRules>() {});
    return RuleSet.builder()
        .version(elementsDoc.get("version").asText())
        .elements(elements)
        .matrix(matrix)
        .prototypes(prototypes)
        .build();
  }

  private static JsonNode readTree(String resource) {
    try (InputStream stream = RulesLoader.class.getClassLoader().getResourceAsStream(resource)) {
      if (stream == null) {
        throw new IllegalStateException("MDM rule file not found on classpath: " + resource);
      }
      return MAPPER.readTree(stream);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to read MDM rule file " + resource, e);
    }
  }

  private static <T> T convert(JsonNode node, TypeReference<T> type) {
    return MAPPER.convertValue(node, type);
  }
}
