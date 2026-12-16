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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Table-prototype and master-data rules loaded from {@code prototypes.json}. */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class PrototypeRules {
  private String version;
  private double similarityThreshold;
  @Builder.Default private List<String> technicalContains = new ArrayList<>();
  @Builder.Default private List<String> logSuffixes = new ArrayList<>();
  @Builder.Default private List<String> configContains = new ArrayList<>();
  @Builder.Default private List<String> configSuffixes = new ArrayList<>();
  @Builder.Default private List<String> detailSuffixes = new ArrayList<>();
  @Builder.Default private List<String> documentPrefixes = new ArrayList<>();
  @Builder.Default private List<String> entityPrefixes = new ArrayList<>();
  @Builder.Default private List<String> auditColumns = new ArrayList<>();
  @Builder.Default private List<String> auditComments = new ArrayList<>();
  @Builder.Default private Map<String, String> overrides = new LinkedHashMap<>();
  @Builder.Default private List<Fingerprint> fingerprints = new ArrayList<>();
}
