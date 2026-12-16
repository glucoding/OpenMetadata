import unittest

from mdm_engine.master import classify_prototype
from mdm_engine.models import ColumnSnapshot, TableSnapshot
from mdm_engine.pipeline import run
from mdm_engine.recognize import inherit_same_name, recognize
from mdm_engine.rules import load_rules
from mdm_engine.writeback import plan_writes


def col(table, name, data_type, comment="", primary_key=False, unique=False, database="db"):
    return ColumnSnapshot(table, database, name, data_type, comment, primary_key, unique)


def tbl(name, columns, database="db", table_type="table", sources=()):
    return TableSnapshot(name, database, "", table_type, tuple(sources), tuple(columns))


class RecognizeTests(unittest.TestCase):
    def setUp(self):
        self.rules = load_rules()

    def test_id_card_uses_comment_and_blocks_lookalikes(self):
        findings = recognize(
            [
                col("t.a", "id_card", "varchar(32)", "身份证号"),
                col("t.a", "id_valid", "varchar(32)", "身份证有效期"),
                col("t.a", "id_back", "varchar(32)", "身份证反面"),
            ],
            self.rules,
        )
        self.assertEqual(findings[0].matches[0].element_id, "DE-ID-CARD")
        self.assertEqual(findings[0].matches[0].evidence, "both")
        self.assertEqual(findings[1].matches, ())
        self.assertEqual(findings[1].blocked[0].reason, "exclusion")
        self.assertEqual(findings[2].blocked[0].reason, "exclusion")

    def test_type_constraint_blocks_non_character_id(self):
        findings = recognize(
            [col("t.a", "id_card", "decimal(38,0)", "身份证号")],
            self.rules,
        )
        self.assertEqual(findings[0].matches, ())
        self.assertEqual(findings[0].blocked[0].reason, "type")

    def test_bank_account_excludes_login_account(self):
        findings = recognize(
            [col("t.a", "bank_account", "varchar(32)", "银行账户登录账号")],
            self.rules,
        )
        self.assertEqual(findings[0].matches, ())
        self.assertEqual(findings[0].blocked[0].element_id, "DE-BANK-ACCOUNT")

    def test_plate_name_accident_is_excluded(self):
        findings = recognize(
            [col("t.a", "template_id", "varchar(32)", "")],
            self.rules,
        )
        self.assertEqual(findings[0].matches, ())
        self.assertEqual(findings[0].blocked[0].element_id, "DE-PLATE")

    def test_same_name_inheritance_for_uncommented_column(self):
        column = col("t.a", "cert_col", "varchar(32)", "")
        findings = inherit_same_name(
            recognize([column], self.rules),
            {"cert_col": "DE-ID-CARD"},
            self.rules,
        )
        self.assertEqual(findings[0].matches[0].evidence, "inherited")
        self.assertEqual(findings[0].matches[0].element_id, "DE-ID-CARD")


class GradeTests(unittest.TestCase):
    def test_name_only_drops_one_level_and_table_takes_max(self):
        result = run(
            [
                tbl(
                    "t.person",
                    [
                        col("t.person", "id_card", "varchar(32)", ""),
                        col("t.person", "note", "varchar(32)", "备注"),
                    ],
                )
            ]
        )
        graded = {item.column.name: item for item in result.grades}
        self.assertEqual(graded["id_card"].evidence, "name")
        self.assertEqual(graded["id_card"].level, "一般4")
        self.assertIsNone(graded["note"].level)
        self.assertEqual(result.table_levels["t.person"], "一般4")

    def test_comment_keeps_sensitive_level(self):
        result = run([tbl("t.person", [col("t.person", "cert", "varchar(32)", "身份证号")])])
        self.assertEqual(result.grades[0].level, "重要")
        self.assertEqual(result.table_levels["t.person"], "重要")

    def test_combo_raises_real_name_bundle(self):
        columns = [
            col("t.p", "real_name", "varchar(32)", "姓名"),
            col("t.p", "id_card", "varchar(32)", "身份证号"),
            col("t.p", "mobile", "varchar(32)", "手机号"),
        ]
        result = run([tbl("t.p", columns)])
        self.assertTrue(all(item.level == "核心" for item in result.grades))
        self.assertEqual(result.table_levels["t.p"], "核心")

    def test_view_level_is_not_below_source(self):
        source = tbl("src.member", [col("src.member", "id_card", "varchar(32)", "身份证号")])
        view = tbl("src.member_v", [col("src.member_v", "id", "int", "")], table_type="view", sources=("src.member",))
        result = run([source, view])
        self.assertEqual(result.table_levels["src.member_v"], "重要")

    def test_matrix_is_still_a_draft(self):
        self.assertFalse(load_rules().matrix.confirmed)


class LedgerTests(unittest.TestCase):
    def test_same_signature_is_one_decision(self):
        result = run(
            [
                tbl("s.a", [col("s.a", "id_card", "varchar(32)", "身份证号")]),
                tbl("s.b", [col("s.b", "id_card", "varchar(32)", "身份证号")]),
            ]
        )
        self.assertEqual(len(result.ledger.summaries), 1)
        self.assertEqual(result.ledger.summaries[0]["count"], 2)
        self.assertEqual(result.ledger.exceptions, [])

    def test_name_only_and_conflicts_are_exceptions(self):
        result = run(
            [
                tbl("s.a", [col("s.a", "id_card", "varchar(32)", "")]),
                tbl("s.b", [col("s.b", "doc", "varchar(64)", "身份证驾驶证")]),
            ]
        )
        reasons = {item["reason"] for item in result.ledger.exceptions}
        self.assertEqual(reasons, {"name_only", "conflict"})


class MasterTests(unittest.TestCase):
    def test_prototype_traps(self):
        rules = load_rules()
        bill = tbl(
            "basicdata_ynjt.basic_billtype",
            [col("basicdata_ynjt.basic_billtype", "billtype_code", "varchar(32)", "单据类型", primary_key=True)],
        )
        company = tbl(
            "basicdata_ynjt.basic_company",
            [
                col("basicdata_ynjt.basic_company", "company_code", "varchar(32)", "客商编码", primary_key=True),
                col("basicdata_ynjt.basic_company", "company_name", "varchar(255)", "公司名称"),
                col("basicdata_ynjt.basic_company", "credit_code", "varchar(32)", "统一社会信用代码"),
                col("basicdata_ynjt.basic_company", "address", "varchar(255)", "地址"),
                col("basicdata_ynjt.basic_company", "audit_status", "varchar(16)", "审核状态"),
            ],
        )
        invoice = tbl(
            "gyl.sale_invoice",
            [
                col("gyl.sale_invoice", "company_name", "varchar(255)", "公司名称"),
                col("gyl.sale_invoice", "tax_no", "varchar(32)", "税号"),
                col("gyl.sale_invoice", "address", "varchar(255)", "地址"),
            ],
        )
        self.assertEqual(classify_prototype(bill, rules), "config")
        self.assertEqual(classify_prototype(company, rules), "entity")
        self.assertEqual(classify_prototype(invoice, rules), "document")

    def test_reference_count_ignores_views_and_document_is_not_a_theme(self):
        org_cols = [col("basicdata_ynjt.basic_org", "org_code", "varchar(32)", "组织编码", primary_key=True)]
        others = [
            tbl("basicdata_ynjt.basic_org", org_cols),
            tbl("app.order", [col("app.order", "org_code", "varchar(32)", "组织")]),
            tbl("app.stock", [col("app.stock", "org_code", "varchar(32)", "组织")]),
            tbl("app.org_v", [col("app.org_v", "org_code", "varchar(32)", "组织")], table_type="view"),
            tbl(
                "gyl.sale_invoice",
                [
                    col("gyl.sale_invoice", "company_name", "varchar(255)", "公司名称"),
                    col("gyl.sale_invoice", "tax_no", "varchar(32)", "税号"),
                    col("gyl.sale_invoice", "address", "varchar(255)", "地址"),
                ],
            ),
            tbl(
                "basicdata_ynjt.basic_company",
                [
                    col("basicdata_ynjt.basic_company", "company_code", "varchar(32)", "客商编码", primary_key=True),
                    col("basicdata_ynjt.basic_company", "company_name", "varchar(255)", "公司名称"),
                    col("basicdata_ynjt.basic_company", "credit_code", "varchar(32)", "统一社会信用代码"),
                    col("basicdata_ynjt.basic_company", "address", "varchar(255)", "地址"),
                ],
            ),
            tbl(
                "wuliu.ts_driver",
                [
                    col("wuliu.ts_driver", "driver_id", "varchar(32)", "司机", primary_key=True),
                    col("wuliu.ts_driver", "real_name", "varchar(64)", "姓名"),
                    col("wuliu.ts_driver", "id_card", "varchar(32)", "身份证号"),
                    col("wuliu.ts_driver", "driver_license", "varchar(32)", "驾驶证"),
                ],
            ),
        ]
        result = run(others)
        owners = {item.table: item for item in result.references}
        self.assertEqual(owners["basicdata_ynjt.basic_org"].referenced_by, 2)
        themes = {item.table: item.theme for item in result.theme_candidates}
        self.assertEqual(themes.get("basicdata_ynjt.basic_company"), "客商")
        self.assertNotIn("gyl.sale_invoice", themes)
        self.assertEqual(themes.get("wuliu.ts_driver"), "司机")

    def test_same_product_overlap(self):
        def pair(database, table):
            columns = [
                col(f"{database}.{table}", "id", "bigint", "主键", primary_key=True, database=database),
                col(f"{database}.{table}", "name", "varchar(64)", "名称", database=database),
            ]
            return tbl(f"{database}.{table}", columns, database=database)

        tables = [pair("ynjt_gdsdp", f"t{i}") for i in range(4)]
        tables.append(
            tbl(
                "ynjt_gdsdp.local_only",
                [col("ynjt_gdsdp.local_only", "local_col", "int", "", database="ynjt_gdsdp")],
                database="ynjt_gdsdp",
            )
        )
        tables += [pair("ynjt_sdpgcwz", f"t{i}") for i in range(4)]
        result = run(tables)
        self.assertEqual(len(result.product_pairs), 1)
        self.assertAlmostEqual(result.product_pairs[0].overlap, 0.8)


class WritebackTests(unittest.TestCase):
    def test_confirmed_write_does_not_replace_manual_tag(self):
        result = run([tbl("t.person", [col("t.person", "cert", "varchar(32)", "身份证号")])])
        target = "t.person.cert"
        ops = plan_writes(
            result.grades,
            approved_targets={target},
            existing=[{"target": target, "tag": "一般1", "source": "Manual", "state": "Confirmed", "reason": "人工"}],
            rule_version=result.rule_version,
        )
        self.assertEqual(ops[0].skipped, "manual")

        fresh = plan_writes(result.grades, {target}, [], result.rule_version)
        self.assertEqual(fresh[0].state, "Confirmed")
        self.assertEqual(fresh[0].source, "Automated")
        self.assertIn("DE-ID-CARD@draft-0", fresh[0].reason)
        again = plan_writes(
            result.grades,
            {target},
            [{"target": target, "tag": fresh[0].tag, "source": "Automated", "state": "Confirmed", "reason": fresh[0].reason}],
            result.rule_version,
        )
        self.assertEqual(again, [])


if __name__ == "__main__":
    unittest.main()
