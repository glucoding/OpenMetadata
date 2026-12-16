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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One decision signature, i.e. all columns sharing the same (name, comment). */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class LedgerRow {
  public static final String REASON_CONFLICT = "conflict";
  public static final String REASON_NAME_ONLY = "name_only";

  private String column;
  private String comment;
  private int count;
  @Builder.Default private List<String> tables = new ArrayList<>();
  private String elementId;
  private String evidence;
  private String level;
  private boolean conflict;

  /** Only set on exception rows. */
  private String reason;
}
