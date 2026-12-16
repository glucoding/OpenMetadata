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

/** A persisted grading decision for one (column name, comment) signature. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MdmDecision {
  public enum Status {
    PENDING,
    APPROVED,
    REJECTED,
    NEEDS_REVIEW
  }

  private UUID id;
  private String signatureHash;
  private String columnName;
  private String comment;
  private String suggestedElementId;
  private String suggestedElementName;
  private String category;
  private String suggestedLevel;
  private String evidence;
  private boolean conflict;
  private int columnCount;
  @Builder.Default private List<String> services = new ArrayList<>();
  @Builder.Default private List<String> tables = new ArrayList<>();
  @Builder.Default private Status status = Status.PENDING;
  private String finalElementId;
  private String finalLevel;
  private String reviewedBy;
  private Long reviewedAt;
  private String reviewReason;
  private String ruleVersion;
  private Long createdAt;
  private Long updatedAt;
  private boolean stale;
}
