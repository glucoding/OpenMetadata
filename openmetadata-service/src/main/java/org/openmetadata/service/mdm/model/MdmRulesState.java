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

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Mutable rule state kept outside the packaged rule JSON; a single row named "default". */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MdmRulesState {
  public static final String DEFAULT_NAME = "default";
  public static final UUID DEFAULT_ID =
      UUID.nameUUIDFromBytes("mdm-rules-state-default".getBytes(StandardCharsets.UTF_8));

  @Builder.Default private UUID id = DEFAULT_ID;
  @Builder.Default private String name = DEFAULT_NAME;
  private boolean matrixConfirmed;
  @Builder.Default private Map<String, String> prototypeOverrides = new LinkedHashMap<>();
  private Long updatedAt;
  private String updatedBy;
  private Long lastRunAt;
}
