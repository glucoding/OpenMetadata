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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.openmetadata.service.mdm.model.ColumnFinding;
import org.openmetadata.service.mdm.model.ColumnGrade;
import org.openmetadata.service.mdm.model.ColumnKey;
import org.openmetadata.service.mdm.model.ColumnSnapshot;
import org.openmetadata.service.mdm.model.ElementMatch;
import org.openmetadata.service.mdm.model.Levels;
import org.openmetadata.service.mdm.model.TableSnapshot;

/** Turns findings into column levels, applies combo raises and rolls levels up to tables. */
public final class Grader {
  private Grader() {}

  public static List<ColumnGrade> gradeColumns(List<ColumnFinding> findings, RuleSet rules) {
    List<ColumnGrade> grades = new ArrayList<>(findings.size());
    for (ColumnFinding finding : findings) {
      boolean conflict = finding.getMatches().size() > 1;
      if (finding.getMatches().size() != 1) {
        grades.add(new ColumnGrade(finding.getColumn(), null, null, null, conflict));
        continue;
      }
      ElementMatch chosen = finding.getMatches().get(0);
      ElementRule rule = rules.element(chosen.getElementId());
      String level = rule.getDefaultLevel();
      if (ElementRule.PII_SENSITIVE.equals(rule.getPii())) {
        level = Levels.higher(level, rules.getMatrix().getSensitiveFloor());
      }
      if (ElementMatch.EVIDENCE_NAME.equals(chosen.getEvidence())) {
        level = Levels.lowerOne(level);
      }
      grades.add(
          new ColumnGrade(finding.getColumn(), level, chosen.getElementId(), chosen.getEvidence(), false));
    }
    return grades;
  }

  public static List<ColumnGrade> applyCombos(
      List<TableSnapshot> tables,
      List<ColumnGrade> grades,
      List<ColumnFinding> findings,
      RuleSet rules) {
    Map<String, Set<String>> elementsByTable = new HashMap<>();
    for (ColumnFinding finding : findings) {
      if (finding.getMatches().size() != 1) {
        continue;
      }
      elementsByTable
          .computeIfAbsent(finding.getColumn().getTable(), key -> new HashSet<>())
          .add(finding.getMatches().get(0).getElementId());
    }
    Map<ColumnKey, ColumnGrade> raised = new LinkedHashMap<>();
    for (ColumnGrade grade : grades) {
      raised.put(grade.getColumn().key(), grade);
    }
    for (TableSnapshot table : tables) {
      Set<String> present = elementsByTable.getOrDefault(table.getName(), Set.of());
      for (ComboRule combo : rules.getMatrix().getCombos()) {
        if (!present.containsAll(combo.getElements())) {
          continue;
        }
        for (ColumnSnapshot column : table.getColumns()) {
          ColumnGrade grade = raised.get(column.key());
          if (grade == null
              || grade.getElementId() == null
              || !combo.getElements().contains(grade.getElementId())) {
            continue;
          }
          raised.put(
              column.key(),
              new ColumnGrade(
                  grade.getColumn(),
                  Levels.higher(grade.getLevel(), combo.getLevel()),
                  grade.getElementId(),
                  grade.getEvidence(),
                  grade.isConflict()));
        }
      }
    }
    List<ColumnGrade> result = new ArrayList<>(grades.size());
    for (ColumnGrade grade : grades) {
      result.add(raised.get(grade.getColumn().key()));
    }
    return result;
  }

  /** Table level is the max column level; a view is never below any of its sources. */
  public static Map<String, String> gradeTables(List<TableSnapshot> tables, List<ColumnGrade> grades) {
    Map<String, String> byTable = new LinkedHashMap<>();
    for (TableSnapshot table : tables) {
      byTable.put(table.getName(), null);
    }
    for (ColumnGrade grade : grades) {
      if (grade.getLevel() == null) {
        continue;
      }
      String tableName = grade.getColumn().getTable();
      byTable.put(tableName, Levels.higher(byTable.get(tableName), grade.getLevel()));
    }
    boolean changed = true;
    while (changed) {
      changed = false;
      for (TableSnapshot table : tables) {
        if (!table.isView()) {
          continue;
        }
        String current = byTable.get(table.getName());
        for (String source : table.getSources()) {
          String lifted = Levels.higher(current, byTable.get(source));
          if (!Objects.equals(lifted, current)) {
            current = lifted;
            changed = true;
          }
        }
        byTable.put(table.getName(), current);
      }
    }
    return byTable;
  }
}
