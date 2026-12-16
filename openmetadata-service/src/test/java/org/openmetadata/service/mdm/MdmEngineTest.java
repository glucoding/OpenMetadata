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

package org.openmetadata.service.mdm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.openmetadata.service.mdm.engine.MasterData;
import org.openmetadata.service.mdm.engine.Pipeline;
import org.openmetadata.service.mdm.engine.Recognizer;
import org.openmetadata.service.mdm.engine.RuleSet;
import org.openmetadata.service.mdm.engine.RulesLoader;
import org.openmetadata.service.mdm.engine.WritebackPlanner;
import org.openmetadata.service.mdm.model.CodeOwner;
import org.openmetadata.service.mdm.model.ColumnFinding;
import org.openmetadata.service.mdm.model.ColumnGrade;
import org.openmetadata.service.mdm.model.ColumnSnapshot;
import org.openmetadata.service.mdm.model.LedgerRow;
import org.openmetadata.service.mdm.model.RunResult;
import org.openmetadata.service.mdm.model.TableSnapshot;
import org.openmetadata.service.mdm.model.ThemeCandidate;
import org.openmetadata.service.mdm.model.WriteOp;

/** Mirrors openmetadata-mdm/tests/test_engine.py one to one. */
class MdmEngineTest {

  private static ColumnSnapshot col(
      String table, String name, String dataType, String comment, boolean primaryKey, boolean unique, String database) {
    return new ColumnSnapshot(table, database, name, dataType, comment, primaryKey, unique);
  }

  private static ColumnSnapshot col(String table, String name, String dataType, String comment) {
    return col(table, name, dataType, comment, false, false, "db");
  }

  private static ColumnSnapshot pkCol(String table, String name, String dataType, String comment) {
    return col(table, name, dataType, comment, true, false, "db");
  }

  private static TableSnapshot tbl(
      String name, List<ColumnSnapshot> columns, String database, String tableType, List<String> sources) {
    return new TableSnapshot(name, database, "", tableType, sources, columns);
  }

  private static TableSnapshot tbl(String name, List<ColumnSnapshot> columns) {
    return tbl(name, columns, "db", "table", List.of());
  }

  private static Map<String, ColumnGrade> gradesByName(RunResult result) {
    Map<String, ColumnGrade> graded = new HashMap<>();
    for (ColumnGrade item : result.getGrades()) {
      graded.put(item.getColumn().getName(), item);
    }
    return graded;
  }

  @Nested
  class RecognizeTests {
    private RuleSet rules;

    @BeforeEach
    void setUp() {
      rules = RulesLoader.load();
    }

    @Test
    void idCardUsesCommentAndBlocksLookalikes() {
      List<ColumnFinding> findings =
          Recognizer.recognize(
              List.of(
                  col("t.a", "id_card", "varchar(32)", "身份证号"),
                  col("t.a", "id_valid", "varchar(32)", "身份证有效期"),
                  col("t.a", "id_back", "varchar(32)", "身份证反面")),
              rules);
      assertEquals("DE-ID-CARD", findings.get(0).getMatches().get(0).getElementId());
      assertEquals("both", findings.get(0).getMatches().get(0).getEvidence());
      assertEquals(List.of(), findings.get(1).getMatches());
      assertEquals("exclusion", findings.get(1).getBlocked().get(0).getReason());
      assertEquals("exclusion", findings.get(2).getBlocked().get(0).getReason());
    }

    @Test
    void typeConstraintBlocksNonCharacterId() {
      List<ColumnFinding> findings =
          Recognizer.recognize(List.of(col("t.a", "id_card", "decimal(38,0)", "身份证号")), rules);
      assertEquals(List.of(), findings.get(0).getMatches());
      assertEquals("type", findings.get(0).getBlocked().get(0).getReason());
    }

    @Test
    void bankAccountExcludesLoginAccount() {
      List<ColumnFinding> findings =
          Recognizer.recognize(
              List.of(col("t.a", "bank_account", "varchar(32)", "银行账户登录账号")), rules);
      assertEquals(List.of(), findings.get(0).getMatches());
      assertEquals("DE-BANK-ACCOUNT", findings.get(0).getBlocked().get(0).getElementId());
    }

    @Test
    void plateNameAccidentIsExcluded() {
      List<ColumnFinding> findings =
          Recognizer.recognize(List.of(col("t.a", "template_id", "varchar(32)", "")), rules);
      assertEquals(List.of(), findings.get(0).getMatches());
      assertEquals("DE-PLATE", findings.get(0).getBlocked().get(0).getElementId());
    }

    @Test
    void sameNameInheritanceForUncommentedColumn() {
      ColumnSnapshot column = col("t.a", "cert_col", "varchar(32)", "");
      List<ColumnFinding> findings =
          Recognizer.inheritSameName(
              Recognizer.recognize(List.of(column), rules), Map.of("cert_col", "DE-ID-CARD"), rules);
      assertEquals("inherited", findings.get(0).getMatches().get(0).getEvidence());
      assertEquals("DE-ID-CARD", findings.get(0).getMatches().get(0).getElementId());
    }
  }

  @Nested
  class GradeTests {
    @Test
    void nameOnlyDropsOneLevelAndTableTakesMax() {
      RunResult result =
          Pipeline.run(
              List.of(
                  tbl(
                      "t.person",
                      List.of(
                          col("t.person", "id_card", "varchar(32)", ""),
                          col("t.person", "note", "varchar(32)", "备注")))));
      Map<String, ColumnGrade> graded = gradesByName(result);
      assertEquals("name", graded.get("id_card").getEvidence());
      assertEquals("一般4", graded.get("id_card").getLevel());
      assertNull(graded.get("note").getLevel());
      assertEquals("一般4", result.getTableLevels().get("t.person"));
    }

    @Test
    void commentKeepsSensitiveLevel() {
      RunResult result =
          Pipeline.run(
              List.of(tbl("t.person", List.of(col("t.person", "cert", "varchar(32)", "身份证号")))));
      assertEquals("重要", result.getGrades().get(0).getLevel());
      assertEquals("重要", result.getTableLevels().get("t.person"));
    }

    @Test
    void comboRaisesRealNameBundle() {
      List<ColumnSnapshot> columns =
          List.of(
              col("t.p", "real_name", "varchar(32)", "姓名"),
              col("t.p", "id_card", "varchar(32)", "身份证号"),
              col("t.p", "mobile", "varchar(32)", "手机号"));
      RunResult result = Pipeline.run(List.of(tbl("t.p", columns)));
      assertTrue(result.getGrades().stream().allMatch(item -> "核心".equals(item.getLevel())));
      assertEquals("核心", result.getTableLevels().get("t.p"));
    }

    @Test
    void viewLevelIsNotBelowSource() {
      TableSnapshot source =
          tbl("src.member", List.of(col("src.member", "id_card", "varchar(32)", "身份证号")));
      TableSnapshot view =
          tbl(
              "src.member_v",
              List.of(col("src.member_v", "id", "int", "")),
              "db",
              "view",
              List.of("src.member"));
      RunResult result = Pipeline.run(List.of(source, view));
      assertEquals("重要", result.getTableLevels().get("src.member_v"));
    }

    @Test
    void matrixIsStillADraft() {
      assertFalse(RulesLoader.load().getMatrix().isConfirmed());
    }
  }

  @Nested
  class LedgerTests {
    @Test
    void sameSignatureIsOneDecision() {
      RunResult result =
          Pipeline.run(
              List.of(
                  tbl("s.a", List.of(col("s.a", "id_card", "varchar(32)", "身份证号"))),
                  tbl("s.b", List.of(col("s.b", "id_card", "varchar(32)", "身份证号")))));
      assertEquals(1, result.getLedger().getSummaries().size());
      assertEquals(2, result.getLedger().getSummaries().get(0).getCount());
      assertEquals(List.of(), result.getLedger().getExceptions());
    }

    @Test
    void nameOnlyAndConflictsAreExceptions() {
      RunResult result =
          Pipeline.run(
              List.of(
                  tbl("s.a", List.of(col("s.a", "id_card", "varchar(32)", ""))),
                  tbl("s.b", List.of(col("s.b", "doc", "varchar(64)", "身份证驾驶证")))));
      Set<String> reasons = new HashSet<>();
      for (LedgerRow item : result.getLedger().getExceptions()) {
        reasons.add(item.getReason());
      }
      assertEquals(Set.of("name_only", "conflict"), reasons);
    }
  }

  @Nested
  class MasterTests {
    @Test
    void prototypeTraps() {
      RuleSet rules = RulesLoader.load();
      TableSnapshot bill =
          tbl(
              "basicdata_ynjt.basic_billtype",
              List.of(pkCol("basicdata_ynjt.basic_billtype", "billtype_code", "varchar(32)", "单据类型")));
      TableSnapshot company =
          tbl(
              "basicdata_ynjt.basic_company",
              List.of(
                  pkCol("basicdata_ynjt.basic_company", "company_code", "varchar(32)", "客商编码"),
                  col("basicdata_ynjt.basic_company", "company_name", "varchar(255)", "公司名称"),
                  col("basicdata_ynjt.basic_company", "credit_code", "varchar(32)", "统一社会信用代码"),
                  col("basicdata_ynjt.basic_company", "address", "varchar(255)", "地址"),
                  col("basicdata_ynjt.basic_company", "audit_status", "varchar(16)", "审核状态")));
      TableSnapshot invoice =
          tbl(
              "gyl.sale_invoice",
              List.of(
                  col("gyl.sale_invoice", "company_name", "varchar(255)", "公司名称"),
                  col("gyl.sale_invoice", "tax_no", "varchar(32)", "税号"),
                  col("gyl.sale_invoice", "address", "varchar(255)", "地址")));
      assertEquals("config", MasterData.classifyPrototype(bill, rules));
      assertEquals("entity", MasterData.classifyPrototype(company, rules));
      assertEquals("document", MasterData.classifyPrototype(invoice, rules));
    }

    @Test
    void referenceCountIgnoresViewsAndDocumentIsNotATheme() {
      List<ColumnSnapshot> orgCols =
          List.of(pkCol("basicdata_ynjt.basic_org", "org_code", "varchar(32)", "组织编码"));
      List<TableSnapshot> others = new ArrayList<>();
      others.add(tbl("basicdata_ynjt.basic_org", orgCols));
      others.add(tbl("app.order", List.of(col("app.order", "org_code", "varchar(32)", "组织"))));
      others.add(tbl("app.stock", List.of(col("app.stock", "org_code", "varchar(32)", "组织"))));
      others.add(
          tbl(
              "app.org_v",
              List.of(col("app.org_v", "org_code", "varchar(32)", "组织")),
              "db",
              "view",
              List.of()));
      others.add(
          tbl(
              "gyl.sale_invoice",
              List.of(
                  col("gyl.sale_invoice", "company_name", "varchar(255)", "公司名称"),
                  col("gyl.sale_invoice", "tax_no", "varchar(32)", "税号"),
                  col("gyl.sale_invoice", "address", "varchar(255)", "地址"))));
      others.add(
          tbl(
              "basicdata_ynjt.basic_company",
              List.of(
                  pkCol("basicdata_ynjt.basic_company", "company_code", "varchar(32)", "客商编码"),
                  col("basicdata_ynjt.basic_company", "company_name", "varchar(255)", "公司名称"),
                  col("basicdata_ynjt.basic_company", "credit_code", "varchar(32)", "统一社会信用代码"),
                  col("basicdata_ynjt.basic_company", "address", "varchar(255)", "地址"))));
      others.add(
          tbl(
              "wuliu.ts_driver",
              List.of(
                  pkCol("wuliu.ts_driver", "driver_id", "varchar(32)", "司机"),
                  col("wuliu.ts_driver", "real_name", "varchar(64)", "姓名"),
                  col("wuliu.ts_driver", "id_card", "varchar(32)", "身份证号"),
                  col("wuliu.ts_driver", "driver_license", "varchar(32)", "驾驶证"))));
      RunResult result = Pipeline.run(others);
      Map<String, CodeOwner> owners = new HashMap<>();
      for (CodeOwner item : result.getReferences()) {
        owners.put(item.getTable(), item);
      }
      assertEquals(2, owners.get("basicdata_ynjt.basic_org").getReferencedBy());
      Map<String, String> themes = new HashMap<>();
      for (ThemeCandidate item : result.getThemeCandidates()) {
        themes.put(item.getTable(), item.getTheme());
      }
      assertEquals("客商", themes.get("basicdata_ynjt.basic_company"));
      assertFalse(themes.containsKey("gyl.sale_invoice"));
      assertEquals("司机", themes.get("wuliu.ts_driver"));
    }

    @Test
    void sameProductOverlap() {
      List<TableSnapshot> tables = new ArrayList<>();
      for (int i = 0; i < 4; i++) {
        tables.add(overlapTable("ynjt_gdsdp", "t" + i));
      }
      tables.add(
          tbl(
              "ynjt_gdsdp.local_only",
              List.of(col("ynjt_gdsdp.local_only", "local_col", "int", "", false, false, "ynjt_gdsdp")),
              "ynjt_gdsdp",
              "table",
              List.of()));
      for (int i = 0; i < 4; i++) {
        tables.add(overlapTable("ynjt_sdpgcwz", "t" + i));
      }
      RunResult result = Pipeline.run(tables);
      assertEquals(1, result.getProductPairs().size());
      assertEquals(0.8, result.getProductPairs().get(0).getOverlap(), 1e-7);
    }

    private TableSnapshot overlapTable(String database, String table) {
      String full = database + "." + table;
      return tbl(
          full,
          List.of(
              col(full, "id", "bigint", "主键", true, false, database),
              col(full, "name", "varchar(64)", "名称", false, false, database)),
          database,
          "table",
          List.of());
    }
  }

  @Nested
  class WritebackTests {
    private Map<String, String> existing(String tag, String source, String reason) {
      Map<String, String> item = new HashMap<>();
      item.put("target", "t.person.cert");
      item.put("tag", tag);
      item.put("source", source);
      item.put("state", "Confirmed");
      item.put("reason", reason);
      return item;
    }

    @Test
    void confirmedWriteDoesNotReplaceManualTag() {
      RunResult result =
          Pipeline.run(
              List.of(tbl("t.person", List.of(col("t.person", "cert", "varchar(32)", "身份证号")))));
      String target = "t.person.cert";
      List<WriteOp> ops =
          WritebackPlanner.planWrites(
              result.getGrades(),
              Set.of(target),
              List.of(existing("一般1", "Manual", "人工")),
              result.getRuleVersion());
      assertEquals("manual", ops.get(0).getSkipped());

      List<WriteOp> fresh =
          WritebackPlanner.planWrites(result.getGrades(), Set.of(target), List.of(), result.getRuleVersion());
      assertEquals("Confirmed", fresh.get(0).getState());
      assertEquals("Automated", fresh.get(0).getSource());
      assertTrue(fresh.get(0).getReason().contains("DE-ID-CARD@draft-0"));
      List<WriteOp> again =
          WritebackPlanner.planWrites(
              result.getGrades(),
              Set.of(target),
              List.of(existing(fresh.get(0).getTag(), "Automated", fresh.get(0).getReason())),
              result.getRuleVersion());
      assertEquals(List.of(), again);
    }
  }

  @Test
  void rulesLoadFromClasspath() {
    RuleSet rules = RulesLoader.load();
    assertNotNull(rules.getMatrix());
    assertEquals("draft-0", rules.getVersion());
  }
}
