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

package org.openmetadata.service.mdm.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RunResult {
  @Builder.Default private List<ColumnFinding> findings = new ArrayList<>();
  @Builder.Default private List<ColumnGrade> grades = new ArrayList<>();

  /** Table name to table level; the level is null when no column was graded. */
  @Builder.Default private Map<String, String> tableLevels = new LinkedHashMap<>();

  @Builder.Default private Map<String, String> prototypes = new LinkedHashMap<>();
  @Builder.Default private List<CodeOwner> references = new ArrayList<>();
  @Builder.Default private List<ThemeCandidate> themeCandidates = new ArrayList<>();
  @Builder.Default private List<ProductPair> productPairs = new ArrayList<>();
  @Builder.Default private Ledger ledger = new Ledger();
  @Builder.Default private String ruleVersion = "";
}
