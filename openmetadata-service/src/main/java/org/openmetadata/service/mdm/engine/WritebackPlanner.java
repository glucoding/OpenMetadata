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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.openmetadata.service.mdm.model.ColumnGrade;
import org.openmetadata.service.mdm.model.WriteOp;

/** Plans catalog tag writes without calling the platform. */
public final class WritebackPlanner {
  public static final String MANUAL = "Manual";
  public static final String AUTOMATED = "Automated";
  public static final String CONFIRMED = "Confirmed";

  private record ExistingTag(String target, String tag, String state, String reason) {}

  private WritebackPlanner() {}

  public static String targetOf(ColumnGrade grade) {
    return grade.getColumn().getTable() + "." + grade.getColumn().getName();
  }

  /**
   * @param approvedTargets {@code table.column} targets whose decision was approved
   * @param existingTargets tags already on the catalog, each a map with {@code target}, {@code
   *     tag}, {@code source}, {@code state} and {@code reason}
   * @return one operation per approved graded column; manual tags yield a skipped operation and
   *     identical automated tags yield none
   */
  public static List<WriteOp> planWrites(
      List<ColumnGrade> grades,
      Set<String> approvedTargets,
      List<Map<String, String>> existingTargets,
      String ruleVersion) {
    Set<String> manualTargets = new HashSet<>();
    Set<ExistingTag> existingAuto = new HashSet<>();
    for (Map<String, String> item : existingTargets) {
      if (MANUAL.equals(item.get("source"))) {
        manualTargets.add(item.get("target"));
      } else {
        existingAuto.add(
            new ExistingTag(
                item.get("target"), item.get("tag"), item.get("state"), item.get("reason")));
      }
    }
    List<WriteOp> operations = new ArrayList<>();
    for (ColumnGrade grade : grades) {
      if (grade.getLevel() == null || grade.getElementId() == null) {
        continue;
      }
      String target = targetOf(grade);
      if (!approvedTargets.contains(target)) {
        continue;
      }
      if (manualTargets.contains(target)) {
        operations.add(
            new WriteOp(target, grade.getLevel(), AUTOMATED, CONFIRMED, "", WriteOp.SKIPPED_MANUAL));
        continue;
      }
      String reason =
          grade.getElementId() + "@" + ruleVersion + ";evidence=" + grade.getEvidence();
      if (existingAuto.contains(new ExistingTag(target, grade.getLevel(), CONFIRMED, reason))) {
        continue;
      }
      operations.add(new WriteOp(target, grade.getLevel(), AUTOMATED, CONFIRMED, reason, ""));
    }
    return operations;
  }
}
