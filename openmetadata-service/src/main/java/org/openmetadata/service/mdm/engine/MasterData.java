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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.openmetadata.service.mdm.model.CodeOwner;
import org.openmetadata.service.mdm.model.ColumnFinding;
import org.openmetadata.service.mdm.model.ColumnKey;
import org.openmetadata.service.mdm.model.ColumnSnapshot;
import org.openmetadata.service.mdm.model.ProductPair;
import org.openmetadata.service.mdm.model.TableSnapshot;
import org.openmetadata.service.mdm.model.ThemeCandidate;

/** Table prototypes, implicit code references, master-data themes and cross-product overlap. */
public final class MasterData {
  public static final String ENTITY = "entity";
  public static final String DOCUMENT = "document";
  public static final String CONFIG = "config";
  public static final String DETAIL = "detail";
  public static final String LOG = "log";
  public static final String TECHNICAL = "technical";
  public static final String OTHER = "other";

  private static final List<String> CODE_SUFFIXES = List.of("_code", "_id", "_no", "_name");
  private static final List<String> TABLE_PREFIXES =
      List.of("basic_", "bs_", "ts_", "gd_", "xt_", "pr_");

  private MasterData() {}

  private static String bareTable(String name) {
    return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
  }

  private static String token(String value) {
    String text = value.toLowerCase(Locale.ROOT);
    for (String prefix : TABLE_PREFIXES) {
      if (text.startsWith(prefix)) {
        text = text.substring(prefix.length());
        break;
      }
    }
    for (String suffix : CODE_SUFFIXES) {
      if (text.endsWith(suffix) && text.length() > suffix.length()) {
        text = text.substring(0, text.length() - suffix.length());
        break;
      }
    }
    return text;
  }

  private static boolean containsAny(String text, List<String> pieces) {
    return pieces.stream().anyMatch(text::contains);
  }

  private static boolean endsWithAny(String text, List<String> suffixes) {
    return suffixes.stream().anyMatch(text::endsWith);
  }

  private static boolean startsWithAny(String text, List<String> prefixes) {
    return prefixes.stream().anyMatch(text::startsWith);
  }

  private static boolean hasAudit(TableSnapshot table, PrototypeRules rules) {
    for (ColumnSnapshot column : table.getColumns()) {
      if (rules.getAuditColumns().contains(column.getName().toLowerCase(Locale.ROOT))) {
        return true;
      }
      String comment = column.getComment() == null ? "" : column.getComment();
      if (containsAny(comment, rules.getAuditComments())) {
        return true;
      }
    }
    return false;
  }

  private static String override(PrototypeRules rules, String bare, String fullName) {
    String value = rules.getOverrides().get(bare);
    if (value == null || value.isEmpty()) {
      value = rules.getOverrides().get(fullName);
    }
    return value == null || value.isEmpty() ? null : value;
  }

  public static String classifyPrototype(TableSnapshot table, RuleSet rules) {
    PrototypeRules proto = rules.getPrototypes();
    String bare = bareTable(table.getName());
    String override = override(proto, bare, table.getName());
    if (override != null) {
      return override;
    }
    if (containsAny(bare, proto.getTechnicalContains())) {
      return TECHNICAL;
    }
    if (endsWithAny(bare, proto.getLogSuffixes())) {
      return LOG;
    }
    if (containsAny(bare, proto.getConfigContains()) || endsWithAny(bare, proto.getConfigSuffixes())) {
      return CONFIG;
    }
    if (endsWithAny(bare, proto.getDetailSuffixes())) {
      return DETAIL;
    }
    if (startsWithAny(bare, proto.getDocumentPrefixes())) {
      return DOCUMENT;
    }
    if (startsWithAny(bare, proto.getEntityPrefixes())) {
      return ENTITY;
    }
    if (hasAudit(table, proto)) {
      return DOCUMENT;
    }
    return OTHER;
  }

  /**
   * Finds code columns owned by entity tables (a key column whose name matches the table) and
   * counts how many other non-view tables carry a column of the same name.
   */
  public static List<CodeOwner> implicitReferences(
      List<TableSnapshot> tables, Map<String, String> prototypes) {
    List<String[]> owners = new ArrayList<>();
    for (TableSnapshot table : tables) {
      if (!ENTITY.equals(prototypes.get(table.getName()))) {
        continue;
      }
      String tableToken = token(bareTable(table.getName()));
      for (ColumnSnapshot column : table.getColumns()) {
        if (!(column.isPrimaryKey() || column.isUnique())) {
          continue;
        }
        if (!tableToken.isEmpty() && tableToken.equals(token(column.getName()))) {
          owners.add(new String[] {table.getName(), column.getName()});
        }
      }
    }
    List<CodeOwner> results = new ArrayList<>();
    for (String[] owner : owners) {
      int referenced = 0;
      for (TableSnapshot table : tables) {
        if (table.getName().equals(owner[0]) || table.isView()) {
          continue;
        }
        if (table.getColumns().stream().anyMatch(column -> owner[1].equals(column.getName()))) {
          referenced++;
        }
      }
      results.add(new CodeOwner(owner[0], owner[1], referenced));
    }
    return results;
  }

  private static Set<String> elementIds(TableSnapshot table, List<ColumnFinding> findings) {
    Set<String> found = new HashSet<>();
    Set<ColumnKey> keys = new HashSet<>();
    for (ColumnSnapshot column : table.getColumns()) {
      keys.add(column.key());
    }
    for (ColumnFinding finding : findings) {
      if (!keys.contains(finding.getColumn().key()) || finding.getMatches().size() != 1) {
        continue;
      }
      found.add(finding.getMatches().get(0).getElementId());
    }
    return found;
  }

  public static List<ThemeCandidate> themes(
      List<TableSnapshot> tables,
      List<ColumnFinding> findings,
      Map<String, String> prototypes,
      RuleSet rules) {
    List<ThemeCandidate> candidates = new ArrayList<>();
    for (TableSnapshot table : tables) {
      if (!ENTITY.equals(prototypes.get(table.getName()))) {
        continue;
      }
      Set<String> present = elementIds(table, findings);
      for (Fingerprint fingerprint : rules.getPrototypes().getFingerprints()) {
        if (!present.containsAll(fingerprint.getAll())) {
          continue;
        }
        if (!fingerprint.getAny().isEmpty()
            && fingerprint.getAny().stream().noneMatch(present::contains)) {
          continue;
        }
        candidates.add(
            new ThemeCandidate(
                fingerprint.getTheme(), table.getName(), new ArrayList<>(new TreeSet<>(present))));
      }
    }
    return candidates;
  }

  private static double jaccard(Set<String> left, Set<String> right) {
    if (left.isEmpty() && right.isEmpty()) {
      return 1.0;
    }
    Set<String> union = new HashSet<>(left);
    union.addAll(right);
    Set<String> intersection = new HashSet<>(left);
    intersection.retainAll(right);
    return (double) intersection.size() / union.size();
  }

  /** Share of each database's tables that have a near-identical table in another database. */
  public static List<ProductPair> productOverlap(List<TableSnapshot> tables, double threshold) {
    Map<String, List<Set<String>>> byDatabase = new TreeMap<>();
    for (TableSnapshot table : tables) {
      if (table.isView()) {
        continue;
      }
      Set<String> names = new HashSet<>();
      for (ColumnSnapshot column : table.getColumns()) {
        names.add(column.getName().toLowerCase(Locale.ROOT));
      }
      byDatabase.computeIfAbsent(table.getDatabase(), key -> new ArrayList<>()).add(names);
    }
    List<String> names = new ArrayList<>(byDatabase.keySet());
    List<ProductPair> pairs = new ArrayList<>();
    for (int index = 0; index < names.size(); index++) {
      for (int other = index + 1; other < names.size(); other++) {
        String left = names.get(index);
        String right = names.get(other);
        int matched = 0;
        for (Set<String> columns : byDatabase.get(left)) {
          if (byDatabase.get(right).stream().anyMatch(item -> jaccard(columns, item) >= threshold)) {
            matched++;
          }
        }
        int total = byDatabase.get(left).size();
        pairs.add(new ProductPair(left, right, total == 0 ? 0.0 : (double) matched / total));
      }
    }
    return pairs;
  }
}
