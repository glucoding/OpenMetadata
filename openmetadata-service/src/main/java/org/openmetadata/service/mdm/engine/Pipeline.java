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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openmetadata.service.mdm.model.ColumnFinding;
import org.openmetadata.service.mdm.model.ColumnGrade;
import org.openmetadata.service.mdm.model.ColumnSnapshot;
import org.openmetadata.service.mdm.model.RunResult;
import org.openmetadata.service.mdm.model.TableSnapshot;

/** Runs recognition, grading, master-data analysis and ledger building over table snapshots. */
public final class Pipeline {
  private Pipeline() {}

  public static List<ColumnSnapshot> columnsOf(List<TableSnapshot> tables) {
    List<ColumnSnapshot> columns = new ArrayList<>();
    for (TableSnapshot table : tables) {
      columns.addAll(table.getColumns());
    }
    return columns;
  }

  public static RunResult run(List<TableSnapshot> tables) {
    return run(tables, null, null);
  }

  /**
   * @param rules rule set to use; the packaged rules when null
   * @param reviewedByName element id per reviewed column name, used to grade uncommented columns
   */
  public static RunResult run(
      List<TableSnapshot> tables, RuleSet rules, Map<String, String> reviewedByName) {
    RuleSet active = rules != null ? rules : RulesLoader.load();
    List<ColumnFinding> findings = Recognizer.recognize(columnsOf(tables), active);
    if (reviewedByName != null && !reviewedByName.isEmpty()) {
      findings = Recognizer.inheritSameName(findings, reviewedByName, active);
    }
    List<ColumnGrade> grades =
        Grader.applyCombos(tables, Grader.gradeColumns(findings, active), findings, active);
    Map<String, String> prototypes = new LinkedHashMap<>();
    for (TableSnapshot table : tables) {
      prototypes.put(table.getName(), MasterData.classifyPrototype(table, active));
    }
    return RunResult.builder()
        .findings(findings)
        .grades(grades)
        .tableLevels(Grader.gradeTables(tables, grades))
        .prototypes(prototypes)
        .references(MasterData.implicitReferences(tables, prototypes))
        .themeCandidates(MasterData.themes(tables, findings, prototypes, active))
        .productPairs(
            MasterData.productOverlap(tables, active.getPrototypes().getSimilarityThreshold()))
        .ledger(LedgerBuilder.buildLedger(findings, grades))
        .ruleVersion(active.getVersion())
        .build();
  }
}
