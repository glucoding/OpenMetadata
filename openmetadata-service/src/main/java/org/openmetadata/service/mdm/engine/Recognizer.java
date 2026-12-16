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

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.openmetadata.service.mdm.model.BlockedMatch;
import org.openmetadata.service.mdm.model.ColumnFinding;
import org.openmetadata.service.mdm.model.ColumnSnapshot;
import org.openmetadata.service.mdm.model.ElementMatch;
import org.openmetadata.service.mdm.model.MatchOutcome;

/** Matches columns against element rules using comment keywords and name patterns. */
public final class Recognizer {
  private static final int PATTERN_CACHE_SIZE = 1000;
  private static final int FLAGS =
      Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
  private static final LoadingCache<String, Pattern> PATTERNS =
      Caffeine.newBuilder().maximumSize(PATTERN_CACHE_SIZE).build(regex -> Pattern.compile(regex, FLAGS));

  private Recognizer() {}

  private static boolean containsAny(String text, List<String> needles) {
    String folded = text.toLowerCase(Locale.ROOT);
    for (String needle : needles) {
      if (folded.contains(needle.toLowerCase(Locale.ROOT))) {
        return true;
      }
    }
    return false;
  }

  private static boolean nameHit(String name, List<String> patterns) {
    for (String pattern : patterns) {
      if (PATTERNS.get(pattern).matcher(name).find()) {
        return true;
      }
    }
    return false;
  }

  /**
   * Judges one column against one rule.
   *
   * @return an {@link ElementMatch}, a {@link BlockedMatch} when a near-miss was vetoed, or null
   */
  public static MatchOutcome judge(ColumnSnapshot column, ElementRule rule) {
    String comment = column.getComment() == null ? "" : column.getComment();
    String name = column.getName() == null ? "" : column.getName();
    boolean commentHit = containsAny(comment, rule.getCommentKeywords());
    boolean nameHit = nameHit(name, rule.getNamePatterns());
    if (commentHit && containsAny(comment, rule.getCommentExclusions())) {
      return new BlockedMatch(rule.getId(), BlockedMatch.REASON_EXCLUSION);
    }
    boolean nameExcluded = nameHit && containsAny(name, rule.getNameExclusions());
    if (nameExcluded) {
      nameHit = false;
    }
    if (!commentHit && !nameHit) {
      if (nameExcluded) {
        return new BlockedMatch(rule.getId(), BlockedMatch.REASON_EXCLUSION);
      }
      return null;
    }
    String family = TypeFamilies.typeFamily(column.getDataType());
    if (!rule.getTypeFamilies().isEmpty() && !rule.getTypeFamilies().contains(family)) {
      return new BlockedMatch(rule.getId(), BlockedMatch.REASON_TYPE);
    }
    String evidence;
    if (commentHit && nameHit) {
      evidence = ElementMatch.EVIDENCE_BOTH;
    } else if (commentHit) {
      evidence = ElementMatch.EVIDENCE_COMMENT;
    } else {
      evidence = ElementMatch.EVIDENCE_NAME;
    }
    return new ElementMatch(rule.getId(), rule.getName(), evidence);
  }

  public static List<ColumnFinding> recognize(List<ColumnSnapshot> columns, RuleSet rules) {
    List<ColumnFinding> findings = new ArrayList<>(columns.size());
    for (ColumnSnapshot column : columns) {
      List<ElementMatch> matches = new ArrayList<>();
      List<BlockedMatch> blocked = new ArrayList<>();
      for (ElementRule rule : rules.getElements()) {
        MatchOutcome outcome = judge(column, rule);
        if (outcome instanceof ElementMatch match) {
          matches.add(match);
        } else if (outcome instanceof BlockedMatch block) {
          blocked.add(block);
        }
      }
      findings.add(new ColumnFinding(column, matches, blocked));
    }
    return findings;
  }

  /** Uncommented columns reuse a reviewed decision for the same column name. */
  public static List<ColumnFinding> inheritSameName(
      List<ColumnFinding> findings, Map<String, String> reviewedByName, RuleSet rules) {
    List<ColumnFinding> inherited = new ArrayList<>(findings.size());
    for (ColumnFinding finding : findings) {
      String comment = finding.getColumn().getComment();
      if (!finding.getMatches().isEmpty() || (comment != null && !comment.strip().isEmpty())) {
        inherited.add(finding);
        continue;
      }
      String elementId = reviewedByName.get(finding.getColumn().getName());
      if (elementId == null || elementId.isEmpty()) {
        inherited.add(finding);
        continue;
      }
      ElementRule rule = rules.element(elementId);
      ElementMatch match = new ElementMatch(rule.getId(), rule.getName(), ElementMatch.EVIDENCE_INHERITED);
      inherited.add(new ColumnFinding(finding.getColumn(), List.of(match), finding.getBlocked()));
    }
    return inherited;
  }
}
