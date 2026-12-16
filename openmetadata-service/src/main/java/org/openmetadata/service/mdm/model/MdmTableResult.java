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
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A persisted per-table result: prototype, master-data theme and table level. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MdmTableResult {
  public enum MasterStatus {
    PENDING,
    APPROVED,
    REJECTED
  }

  private UUID id;
  private String tableFqn;
  private String tableFqnHash;
  private String serviceName;
  private String databaseName;
  private String prototype;
  private String theme;
  @Builder.Default private List<String> elements = new ArrayList<>();
  private int referencedBy;
  private String tableLevel;
  @Builder.Default private MasterStatus masterStatus = MasterStatus.PENDING;
  private String reviewedBy;
  private Long reviewedAt;
  private String reviewReason;
  private String codeColumn;
  private boolean stale;
}
