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

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A data-element recognition rule, loaded from {@code elements.json}. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ElementRule {
  public static final String PII_SENSITIVE = "sensitive";

  private String id;
  private String name;
  @Builder.Default private List<String> commentKeywords = new ArrayList<>();
  @Builder.Default private List<String> namePatterns = new ArrayList<>();
  @Builder.Default private List<String> nameExclusions = new ArrayList<>();
  @Builder.Default private List<String> commentExclusions = new ArrayList<>();
  @Builder.Default private List<String> typeFamilies = new ArrayList<>();
  private String category;
  private String defaultLevel;
  private String pii;
  private String theme;
  private String role;
}
