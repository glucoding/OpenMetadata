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

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A persisted per-column grading result linked to its decision. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MdmColumnResult {
  public enum WritebackStatus {
    PENDING,
    WRITTEN,
    SKIPPED_MANUAL,
    FAILED
  }

  private UUID id;
  private UUID decisionId;
  private String columnFqn;
  private String columnFqnHash;
  private String tableFqn;
  private String serviceName;
  private String columnName;
  private String comment;
  private String dataType;
  private String level;
  private String elementId;
  private String evidence;
  @Builder.Default private WritebackStatus writebackStatus = WritebackStatus.PENDING;
  private String writebackError;
  private boolean stale;
}
