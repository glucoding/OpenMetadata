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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.openmetadata.service.mdm.model.ColumnFinding;
import org.openmetadata.service.mdm.model.ColumnGrade;
import org.openmetadata.service.mdm.model.ColumnKey;
import org.openmetadata.service.mdm.model.ColumnSnapshot;
import org.openmetadata.service.mdm.model.ElementMatch;
import org.openmetadata.service.mdm.model.Ledger;
import org.openmetadata.service.mdm.model.LedgerRow;

/** Groups findings by (column name, comment) so one review decision covers every identical column. */
public final class LedgerBuilder {
  private static final Set<String> IMPORTANT = Set.of("重要", "核心");

  private record Signature(String name, String comment) {}

  private static final Comparator<Signature> SIGNATURE_ORDER =
      Comparator.comparing(Signature::name).thenComparing(Signature::comment);

  private LedgerBuilder() {}

  private static boolean isBlank(String value) {
    return value == null || value.isEmpty();
  }

  public static Ledger buildLedger(List<ColumnFinding> findings, List<ColumnGrade> grades) {
    Map<ColumnKey, ColumnGrade> gradeByKey = new HashMap<>();
    for (ColumnGrade grade : grades) {
      gradeByKey.put(grade.getColumn().key(), grade);
    }
    Map<Signature, List<ColumnFinding>> grouped = new TreeMap<>(SIGNATURE_ORDER);
    for (ColumnFinding finding : findings) {
      ColumnSnapshot column = finding.getColumn();
      String comment = column.getComment() == null ? "" : column.getComment();
      grouped
          .computeIfAbsent(new Signature(column.getName(), comment), key -> new ArrayList<>())
          .add(finding);
    }
    Ledger ledger = new Ledger();
    for (Map.Entry<Signature, List<ColumnFinding>> entry : grouped.entrySet()) {
      List<ColumnFinding> group = entry.getValue();
      Set<String> elementIds = new HashSet<>();
      boolean multiMatch = false;
      for (ColumnFinding finding : group) {
        multiMatch |= finding.getMatches().size() > 1;
        for (ElementMatch match : finding.getMatches()) {
          elementIds.add(match.getElementId());
        }
      }
      boolean conflict = multiMatch || elementIds.size() > 1;
      List<String> tables = new ArrayList<>(group.size());
      for (ColumnFinding finding : group) {
        tables.add(finding.getColumn().getTable());
      }
      ColumnGrade sample = gradeByKey.get(group.get(0).getColumn().key());
      LedgerRow row =
          LedgerRow.builder()
              .column(entry.getKey().name())
              .comment(entry.getKey().comment())
              .count(group.size())
              .tables(tables)
              .elementId(sample.getElementId())
              .evidence(sample.getEvidence())
              .level(sample.getLevel())
              .conflict(conflict)
              .build();
      if (isBlank(sample.getElementId()) && !conflict) {
        continue;
      }
      if (conflict || ElementMatch.EVIDENCE_NAME.equals(sample.getEvidence())) {
        String reason = conflict ? LedgerRow.REASON_CONFLICT : LedgerRow.REASON_NAME_ONLY;
        ledger.getExceptions().add(row.toBuilder().reason(reason).build());
      } else {
        ledger.getSummaries().add(row);
      }
      if (sample.getLevel() != null
          && IMPORTANT.contains(sample.getLevel())
          && !isBlank(sample.getElementId())
          && !conflict) {
        ledger.getImportantCandidates().add(row);
      }
    }
    return ledger;
  }
}
