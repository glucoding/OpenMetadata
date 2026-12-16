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

package org.openmetadata.service.jdbi3;

import static org.openmetadata.common.utils.CommonUtil.nullOrEmpty;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.openmetadata.schema.type.EntityReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.openmetadata.schema.type.Include;
import org.openmetadata.schema.type.TagLabel;
import org.openmetadata.schema.utils.JsonUtils;
import org.openmetadata.service.Entity;
import org.openmetadata.service.exception.BadRequestException;
import org.openmetadata.service.mdm.engine.ElementRule;
import org.openmetadata.service.mdm.engine.Pipeline;
import org.openmetadata.service.mdm.engine.RuleSet;
import org.openmetadata.service.mdm.engine.RulesLoader;
import org.openmetadata.service.mdm.engine.WritebackPlanner;
import org.openmetadata.service.mdm.model.CodeOwner;
import org.openmetadata.service.mdm.model.ColumnGrade;
import org.openmetadata.service.mdm.model.ColumnKey;
import org.openmetadata.service.mdm.model.ColumnSnapshot;
import org.openmetadata.service.mdm.model.LedgerRow;
import org.openmetadata.service.mdm.model.Levels;
import org.openmetadata.service.mdm.model.MdmColumnResult;
import org.openmetadata.service.mdm.model.MdmDecision;
import org.openmetadata.service.mdm.model.MdmDiscoveryStats;
import org.openmetadata.service.mdm.model.MdmPage;
import org.openmetadata.service.mdm.model.MdmReviewRequest;
import org.openmetadata.service.mdm.model.MdmReviewResult;
import org.openmetadata.service.mdm.model.MdmRulesState;
import org.openmetadata.service.mdm.model.MdmRulesView;
import org.openmetadata.service.mdm.model.MdmSummary;
import org.openmetadata.service.mdm.model.MdmTableResult;
import org.openmetadata.service.mdm.model.MdmWritebackPreview;
import org.openmetadata.service.mdm.model.MdmWritebackResult;
import org.openmetadata.service.mdm.model.RunResult;
import org.openmetadata.service.mdm.model.TableSnapshot;
import org.openmetadata.service.mdm.model.ThemeCandidate;
import org.openmetadata.service.mdm.model.WriteOp;
import org.openmetadata.service.resources.tags.TagLabelUtil;
import org.openmetadata.service.util.FullyQualifiedName;

/**
 * Persistence and catalog write-back for MDM grading results. Discovery only ever stores
 * suggestions; tags reach the catalog solely through {@link #executeWriteback} and {@link
 * #executeMasterWriteback}, and only for rows a reviewer approved.
 */
public class MdmRepository {
  private static final Logger LOG = LoggerFactory.getLogger(MdmRepository.class);
  public static final String GRADE_CLASSIFICATION = "数据分级";
  public static final String CATEGORY_CLASSIFICATION = "数据分类";
  public static final String MASTER_CLASSIFICATION = "主数据";

  private static final String GRADE_PREFIX = GRADE_CLASSIFICATION + ".";
  private static final String CATEGORY_PREFIX = CATEGORY_CLASSIFICATION + ".";
  private static final String MASTER_PREFIX = MASTER_CLASSIFICATION + ".";
  private static final int MAX_TABLES_PER_DECISION = 100;
  private static final int MAX_PAGE_SIZE = 500;
  private static final String NEEDS_REVIEW_STATUSES = "status IN ('PENDING','NEEDS_REVIEW')";

  private final CollectionDAO.MdmDecisionDAO decisionDao;
  private final CollectionDAO.MdmColumnResultDAO columnDao;
  private final CollectionDAO.MdmTableResultDAO tableDao;
  private final CollectionDAO.MdmRulesStateDAO stateDao;
  private final CollectionDAO.TagUsageDAO tagUsageDao;

  public MdmRepository() {
    this(Entity.getCollectionDAO());
  }

  public MdmRepository(CollectionDAO dao) {
    this.decisionDao = dao.mdmDecisionDAO();
    this.columnDao = dao.mdmColumnResultDAO();
    this.tableDao = dao.mdmTableResultDAO();
    this.stateDao = dao.mdmRulesStateDAO();
    this.tagUsageDao = dao.tagUsageDAO();
  }

  // ---------------------------------------------------------------------------------------------
  // Hashing
  // ---------------------------------------------------------------------------------------------

  public static String signatureHash(String columnName, String comment) {
    String text = columnName + "\0" + (comment == null ? "" : comment);
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
      StringBuilder hex = new StringBuilder(digest.length * 2);
      for (byte item : digest) {
        hex.append(String.format("%02x", item));
      }
      return hex.toString();
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is not available", e);
    }
  }

  private static String serviceOf(String tableFqn) {
    return FullyQualifiedName.split(tableFqn)[0];
  }

  private static String schemaOf(String tableFqn) {
    String[] parts = FullyQualifiedName.split(tableFqn);
    return parts.length > 2 ? parts[2] : "";
  }

  // ---------------------------------------------------------------------------------------------
  // JSON helpers
  // ---------------------------------------------------------------------------------------------

  private static <T> T parse(String json, Class<T> type) {
    return json == null ? null : JsonUtils.readValue(json, type);
  }

  private static <T> List<T> parseAll(List<String> jsons, Class<T> type) {
    List<T> items = new ArrayList<>(jsons.size());
    for (String json : jsons) {
      items.add(JsonUtils.readValue(json, type));
    }
    return items;
  }

  private static <T> T copyOf(T value, Class<T> type) {
    return JsonUtils.readValue(JsonUtils.pojoToJson(value), type);
  }

  // ---------------------------------------------------------------------------------------------
  // Rules state
  // ---------------------------------------------------------------------------------------------

  public MdmRulesState getRulesState() {
    MdmRulesState state = parse(stateDao.findById(MdmRulesState.DEFAULT_ID), MdmRulesState.class);
    return state != null ? state : MdmRulesState.builder().build();
  }

  private void saveRulesState(MdmRulesState state) {
    boolean exists = stateDao.findById(state.getId()) != null;
    String json = JsonUtils.pojoToJson(state);
    if (exists) {
      stateDao.update(state.getId(), json);
    } else {
      stateDao.insert(json);
    }
  }

  public MdmRulesView getRules() {
    MdmRulesState state = getRulesState();
    RuleSet rules = RulesLoader.load();
    rules.getMatrix().setConfirmed(state.isMatrixConfirmed());
    return MdmRulesView.builder()
        .rules(rules)
        .matrixConfirmed(state.isMatrixConfirmed())
        .updatedAt(state.getUpdatedAt())
        .updatedBy(state.getUpdatedBy())
        .build();
  }

  public MdmRulesView setMatrixConfirmed(boolean confirmed, String user) {
    MdmRulesState state = getRulesState();
    state.setMatrixConfirmed(confirmed);
    state.setUpdatedAt(System.currentTimeMillis());
    state.setUpdatedBy(user);
    saveRulesState(state);
    return getRules();
  }

  // ---------------------------------------------------------------------------------------------
  // Discovery persistence
  // ---------------------------------------------------------------------------------------------

  /** Column name to element id of every approved, still-present decision. */
  public Map<String, String> approvedElementByName() {
    Map<String, String> byName = new LinkedHashMap<>();
    List<MdmDecision> approved =
        parseAll(decisionDao.listByStatus(MdmDecision.Status.APPROVED.name()), MdmDecision.class);
    approved.sort(Comparator.comparing(MdmDecision::getSignatureHash));
    for (MdmDecision decision : approved) {
      if (!decision.isStale() && !nullOrEmpty(decision.getFinalElementId())) {
        byName.putIfAbsent(decision.getColumnName(), decision.getFinalElementId());
      }
    }
    return byName;
  }

  /**
   * Stores the suggestions of one engine run.
   *
   * <p>Reviewed decisions keep their review fields. A reviewed decision whose suggestion changed
   * goes back to {@code NEEDS_REVIEW}. Columns, decisions and tables that disappeared from the
   * scanned services are flagged {@code stale} instead of deleted.
   *
   * @param persist when false nothing is written and only the counts are computed
   */
  public MdmDiscoveryStats applyRun(
      RunResult run,
      List<TableSnapshot> tables,
      Collection<String> scannedServices,
      RuleSet rules,
      boolean persist) {
    long now = System.currentTimeMillis();
    Set<String> scanned = new HashSet<>(scannedServices);

    Map<ColumnKey, ColumnGrade> gradeByKey = new HashMap<>();
    for (ColumnGrade grade : run.getGrades()) {
      gradeByKey.put(grade.getColumn().key(), grade);
    }
    Map<String, List<ColumnSnapshot>> columnsBySignature = new HashMap<>();
    for (TableSnapshot table : tables) {
      for (ColumnSnapshot column : table.getColumns()) {
        columnsBySignature
            .computeIfAbsent(signatureHash(column.getName(), column.getComment()), key -> new ArrayList<>())
            .add(column);
      }
    }
    Map<String, LedgerRow> rowsBySignature = new LinkedHashMap<>();
    for (LedgerRow row : run.getLedger().getSummaries()) {
      rowsBySignature.put(signatureHash(row.getColumn(), row.getComment()), row);
    }
    for (LedgerRow row : run.getLedger().getExceptions()) {
      rowsBySignature.put(signatureHash(row.getColumn(), row.getComment()), row);
    }

    Map<UUID, MdmDecision> decisionOriginals = new HashMap<>();
    Map<String, MdmDecision> decisions =
        mergeDecisions(rowsBySignature, rules, run, now, decisionOriginals);
    Set<UUID> activeDecisionIds =
        mergeColumns(rowsBySignature, columnsBySignature, decisions, gradeByKey, scanned, persist);

    int pending = 0;
    int active = 0;
    for (MdmDecision decision : decisions.values()) {
      MdmDecision before = decisionOriginals.get(decision.getId());
      decision.setStale(!activeDecisionIds.contains(decision.getId()));
      if (!decision.isStale()) {
        active++;
        if (decision.getStatus() == MdmDecision.Status.PENDING
            || decision.getStatus() == MdmDecision.Status.NEEDS_REVIEW) {
          pending++;
        }
      }
      if (persist) {
        saveDecision(decision, before, now);
      }
    }

    mergeTables(tables, run, scanned, persist);
    if (persist) {
      MdmRulesState state = getRulesState();
      state.setLastRunAt(now);
      saveRulesState(state);
    }
    return MdmDiscoveryStats.builder()
        .tables(tables.size())
        .columns(Pipeline.columnsOf(tables).size())
        .decisions(active)
        .pending(pending)
        .dryRun(!persist)
        .ruleVersion(run.getRuleVersion())
        .finishedAt(now)
        .build();
  }

  private void saveDecision(MdmDecision decision, MdmDecision before, long now) {
    if (before == null) {
      decision.setUpdatedAt(now);
      decisionDao.insert(JsonUtils.pojoToJson(decision));
    } else if (!decision.equals(before)) {
      decision.setUpdatedAt(now);
      decisionDao.update(decision.getId(), JsonUtils.pojoToJson(decision));
    }
  }
  /** Builds the in-memory decision for every stored signature and every signature of this run. */
  private Map<String, MdmDecision> mergeDecisions(
      Map<String, LedgerRow> rowsBySignature,
      RuleSet rules,
      RunResult run,
      long now,
      Map<UUID, MdmDecision> originals) {
    Map<String, MdmDecision> merged = new LinkedHashMap<>();
    for (MdmDecision stored : parseAll(decisionDao.listAll(), MdmDecision.class)) {
      originals.put(stored.getId(), copyOf(stored, MdmDecision.class));
      merged.put(stored.getSignatureHash(), stored);
    }
    for (Map.Entry<String, LedgerRow> entry : rowsBySignature.entrySet()) {
      LedgerRow row = entry.getValue();
      MdmDecision decision = merged.get(entry.getKey());
      if (decision == null) {
        decision =
            MdmDecision.builder()
                .id(UUID.randomUUID())
                .signatureHash(entry.getKey())
                .columnName(row.getColumn())
                .comment(row.getComment() == null ? "" : row.getComment())
                .status(MdmDecision.Status.PENDING)
                .createdAt(now)
                .build();
        merged.put(entry.getKey(), decision);
      }
      boolean existed = originals.containsKey(decision.getId());
      String oldElement = decision.getSuggestedElementId();
      String oldLevel = decision.getSuggestedLevel();
      boolean oldConflict = decision.isConflict();
      applySuggestion(decision, row, rules, run.getRuleVersion());
      boolean suggestionChanged =
          !Objects.equals(oldElement, decision.getSuggestedElementId())
              || !Objects.equals(oldLevel, decision.getSuggestedLevel())
              || oldConflict != decision.isConflict();
      if (existed
          && suggestionChanged
          && (decision.getStatus() == MdmDecision.Status.APPROVED
              || decision.getStatus() == MdmDecision.Status.REJECTED)) {
        decision.setStatus(MdmDecision.Status.NEEDS_REVIEW);
      }
    }
    return merged;
  }

  private static void applySuggestion(
      MdmDecision decision, LedgerRow row, RuleSet rules, String ruleVersion) {
    decision.setSuggestedElementId(row.getElementId());
    decision.setSuggestedLevel(row.getLevel());
    decision.setEvidence(row.getEvidence());
    decision.setConflict(row.isConflict());
    decision.setColumnCount(row.getCount());
    decision.setRuleVersion(ruleVersion);
    decision.setSuggestedElementName(null);
    decision.setCategory(null);
    if (!nullOrEmpty(row.getElementId())) {
      try {
        ElementRule element = rules.element(row.getElementId());
        decision.setSuggestedElementName(element.getName());
        decision.setCategory(element.getCategory());
      } catch (NoSuchElementException e) {
        LOG.warn("MDM decision references unknown element {}", row.getElementId());
      }
    }
    Set<String> serviceNames = new TreeSet<>();
    Set<String> tableNames = new TreeSet<>();
    for (String table : row.getTables()) {
      serviceNames.add(serviceOf(table));
      if (tableNames.size() < MAX_TABLES_PER_DECISION) {
        tableNames.add(table);
      }
    }
    decision.setServices(new ArrayList<>(serviceNames));
    decision.setTables(new ArrayList<>(tableNames));
  }

  /** Upserts column results and returns the ids of decisions that still have a live column. */
  private Set<UUID> mergeColumns(
      Map<String, LedgerRow> rowsBySignature,
      Map<String, List<ColumnSnapshot>> columnsBySignature,
      Map<String, MdmDecision> decisions,
      Map<ColumnKey, ColumnGrade> gradeByKey,
      Set<String> scanned,
      boolean persist) {
    Map<String, MdmColumnResult> stored = new HashMap<>();
    for (MdmColumnResult item : parseAll(columnDao.listAll(), MdmColumnResult.class)) {
      stored.put(item.getColumnFqnHash(), item);
    }
    Set<String> seen = new HashSet<>();
    Set<UUID> active = new HashSet<>();
    for (String signature : rowsBySignature.keySet()) {
      MdmDecision decision = decisions.get(signature);
      for (ColumnSnapshot column : columnsBySignature.getOrDefault(signature, List.of())) {
        ColumnGrade grade = gradeByKey.get(column.key());
        String columnFqn = FullyQualifiedName.add(column.getTable(), column.getName());
        String hash = FullyQualifiedName.buildHash(columnFqn);
        seen.add(hash);
        active.add(decision.getId());
        MdmColumnResult existing = stored.get(hash);
        MdmColumnResult result =
            existing == null
                ? MdmColumnResult.builder().id(UUID.randomUUID()).build()
                : copyOf(existing, MdmColumnResult.class);
        String oldLevel = result.getLevel();
        String oldElement = result.getElementId();
        result.setDecisionId(decision.getId());
        result.setColumnFqn(columnFqn);
        result.setColumnFqnHash(hash);
        result.setTableFqn(column.getTable());
        result.setServiceName(serviceOf(column.getTable()));
        result.setColumnName(column.getName());
        result.setComment(column.getComment() == null ? "" : column.getComment());
        result.setDataType(column.getDataType());
        result.setLevel(grade == null ? null : grade.getLevel());
        result.setElementId(grade == null ? null : grade.getElementId());
        result.setEvidence(grade == null ? null : grade.getEvidence());
        result.setStale(false);
        if (existing != null
            && (!Objects.equals(oldLevel, result.getLevel())
                || !Objects.equals(oldElement, result.getElementId()))) {
          result.setWritebackStatus(MdmColumnResult.WritebackStatus.PENDING);
          result.setWritebackError(null);
        }
        if (persist && !result.equals(existing)) {
          saveColumn(result, existing != null);
        }
      }
    }
    for (MdmColumnResult item : stored.values()) {
      if (seen.contains(item.getColumnFqnHash())) {
        continue;
      }
      boolean covered = scanned.contains(item.getServiceName());
      if (covered && !item.isStale()) {
        item.setStale(true);
        if (persist) {
          saveColumn(item, true);
        }
      }
      if (!item.isStale()) {
        active.add(item.getDecisionId());
      }
    }
    return active;
  }

  private void saveColumn(MdmColumnResult result, boolean exists) {
    String json = JsonUtils.pojoToJson(result);
    if (exists) {
      columnDao.update(result.getId(), json);
    } else {
      columnDao.insert(json);
    }
  }

  private void mergeTables(
      List<TableSnapshot> tables, RunResult run, Set<String> scanned, boolean persist) {
    Map<String, MdmTableResult> stored = new HashMap<>();
    for (MdmTableResult item : parseAll(tableDao.listAll(), MdmTableResult.class)) {
      stored.put(item.getTableFqnHash(), item);
    }
    Map<String, List<ThemeCandidate>> themesByTable = new HashMap<>();
    for (ThemeCandidate candidate : run.getThemeCandidates()) {
      themesByTable.computeIfAbsent(candidate.getTable(), key -> new ArrayList<>()).add(candidate);
    }
    Map<String, CodeOwner> ownerByTable = new HashMap<>();
    for (CodeOwner owner : run.getReferences()) {
      ownerByTable.merge(
          owner.getTable(),
          owner,
          (left, right) -> left.getReferencedBy() >= right.getReferencedBy() ? left : right);
    }
    Set<String> seen = new HashSet<>();
    for (TableSnapshot table : tables) {
      String tableFqn = table.getName();
      String hash = FullyQualifiedName.buildHash(tableFqn);
      seen.add(hash);
      MdmTableResult existing = stored.get(hash);
      MdmTableResult result =
          existing == null
              ? MdmTableResult.builder().id(UUID.randomUUID()).build()
              : copyOf(existing, MdmTableResult.class);
      List<ThemeCandidate> candidates = themesByTable.getOrDefault(tableFqn, List.of());
      CodeOwner owner = ownerByTable.get(tableFqn);
      result.setTableFqn(tableFqn);
      result.setTableFqnHash(hash);
      result.setServiceName(serviceOf(tableFqn));
      result.setDatabaseName(schemaOf(tableFqn));
      result.setPrototype(run.getPrototypes().get(tableFqn));
      result.setElements(candidates.isEmpty() ? new ArrayList<>() : candidates.get(0).getElements());
      result.setReferencedBy(owner == null ? 0 : owner.getReferencedBy());
      result.setCodeColumn(owner == null ? null : owner.getColumn());
      result.setTableLevel(run.getTableLevels().get(tableFqn));
      if (existing == null || result.getMasterStatus() == MdmTableResult.MasterStatus.PENDING) {
        result.setTheme(candidates.isEmpty() ? null : candidates.get(0).getTheme());
      }
      result.setStale(false);
      if (persist && !result.equals(existing)) {
        saveTable(result, existing != null);
      }
    }
    for (MdmTableResult item : stored.values()) {
      if (!seen.contains(item.getTableFqnHash())
          && scanned.contains(item.getServiceName())
          && !item.isStale()) {
        item.setStale(true);
        if (persist) {
          saveTable(item, true);
        }
      }
    }
  }

  private void saveTable(MdmTableResult result, boolean exists) {
    String json = JsonUtils.pojoToJson(result);
    if (exists) {
      tableDao.update(result.getId(), json);
    } else {
      tableDao.insert(json);
    }
  }

  // ---------------------------------------------------------------------------------------------
  // Queries
  // ---------------------------------------------------------------------------------------------

  private static int clampLimit(int limit) {
    return limit <= 0 ? 50 : Math.min(limit, MAX_PAGE_SIZE);
  }

  public MdmPage<MdmDecision> listDecisions(
      String status,
      String level,
      String evidence,
      Boolean conflict,
      String query,
      int limit,
      int offset) {
    List<String> conditions = new ArrayList<>();
    Map<String, Object> params = new HashMap<>();
    conditions.add("stale = false");
    if (!nullOrEmpty(status)) {
      conditions.add("status = :status");
      params.put("status", status);
    }
    if (!nullOrEmpty(level)) {
      conditions.add("suggestedLevel = :level");
      params.put("level", level);
    }
    if (!nullOrEmpty(evidence)) {
      conditions.add("evidence = :evidence");
      params.put("evidence", evidence);
    }
    if (conflict != null) {
      conditions.add("conflict = :conflict");
      params.put("conflict", conflict);
    }
    if (!nullOrEmpty(query)) {
      conditions.add("columnName LIKE :query");
      params.put("query", "%" + query.trim() + "%");
    }
    String condition = "WHERE " + String.join(" AND ", conditions);
    int pageSize = clampLimit(limit);
    int start = Math.max(offset, 0);
    return MdmPage.<MdmDecision>builder()
        .data(parseAll(decisionDao.list(condition, params, pageSize, start), MdmDecision.class))
        .total(decisionDao.count(condition, params))
        .limit(pageSize)
        .offset(start)
        .build();
  }

  public List<MdmColumnResult> listDecisionColumns(UUID decisionId) {
    if (decisionDao.findById(decisionId) == null) {
      throw new NoSuchElementException("Decision not found: " + decisionId);
    }
    return parseAll(columnDao.listByDecisionId(decisionId.toString()), MdmColumnResult.class);
  }

  public MdmPage<MdmTableResult> listTables(
      String prototype, String theme, String masterStatus, String service, int limit, int offset) {
    List<String> conditions = new ArrayList<>();
    Map<String, Object> params = new HashMap<>();
    conditions.add("stale = false");
    if (!nullOrEmpty(prototype)) {
      conditions.add("prototype = :prototype");
      params.put("prototype", prototype);
    }
    if (!nullOrEmpty(theme)) {
      conditions.add("theme = :theme");
      params.put("theme", theme);
    }
    if (!nullOrEmpty(masterStatus)) {
      conditions.add("masterStatus = :masterStatus");
      params.put("masterStatus", masterStatus);
    }
    if (!nullOrEmpty(service)) {
      conditions.add("serviceName = :service");
      params.put("service", service);
    }
    String condition = "WHERE " + String.join(" AND ", conditions);
    int pageSize = clampLimit(limit);
    int start = Math.max(offset, 0);
    return MdmPage.<MdmTableResult>builder()
        .data(parseAll(tableDao.list(condition, params, pageSize, start), MdmTableResult.class))
        .total(tableDao.count(condition, params))
        .limit(pageSize)
        .offset(start)
        .build();
  }

  public MdmSummary getSummary() {
    Map<String, Object> none = Map.of();
    String live = "WHERE stale = false AND ";
    Map<String, Object> important = new HashMap<>();
    important.put("important", "重要");
    important.put("core", "核心");
    MdmRulesState state = getRulesState();
    return MdmSummary.builder()
        .pending(decisionDao.count(live + NEEDS_REVIEW_STATUSES, none))
        .approved(decisionDao.count(live + "status = 'APPROVED'", none))
        .exceptions(decisionDao.count(live + "(conflict = true OR evidence = 'name')", none))
        .importantCandidates(
            decisionDao.count(
                live + "suggestedLevel IN (:important, :core) AND conflict = false", important))
        .lastRunAt(state.getLastRunAt())
        .ruleVersion(RulesLoader.load().getVersion())
        .matrixConfirmed(state.isMatrixConfirmed())
        .build();
  }

  // ---------------------------------------------------------------------------------------------
  // Review
  // ---------------------------------------------------------------------------------------------

  private static String defaultLevelOf(ElementRule rule, RuleSet rules) {
    String level = rule.getDefaultLevel();
    if (ElementRule.PII_SENSITIVE.equals(rule.getPii())) {
      level = Levels.higher(level, rules.getMatrix().getSensitiveFloor());
    }
    return level;
  }

  private static void requireValidAction(MdmReviewRequest request) {
    if (request == null || request.getAction() == null) {
      throw BadRequestException.of("action is required");
    }
    if (nullOrEmpty(request.getIds())) {
      throw BadRequestException.of("ids must not be empty");
    }
  }

  public List<MdmReviewResult> reviewDecisions(MdmReviewRequest request, String user) {
    requireValidAction(request);
    RuleSet rules = RulesLoader.load();
    long now = System.currentTimeMillis();
    List<MdmReviewResult> results = new ArrayList<>();
    for (UUID id : request.getIds()) {
      try {
        MdmDecision decision = parse(decisionDao.findById(id), MdmDecision.class);
        if (decision == null) {
          results.add(MdmReviewResult.builder().id(id).success(false).error("复核项不存在").build());
          continue;
        }
        String error = applyDecisionReview(decision, request, rules);
        if (error != null) {
          results.add(MdmReviewResult.builder().id(id).success(false).error(error).build());
          continue;
        }
        decision.setReviewedBy(user);
        decision.setReviewedAt(now);
        decision.setReviewReason(request.getReason());
        decision.setUpdatedAt(now);
        decisionDao.update(id, JsonUtils.pojoToJson(decision));
        if (decision.getStatus() == MdmDecision.Status.APPROVED) {
          requeueColumns(decision.getId());
        }
        results.add(MdmReviewResult.builder().id(id).success(true).build());
      } catch (RuntimeException e) {
        LOG.warn("MDM decision review failed for {}", id, e);
        results.add(MdmReviewResult.builder().id(id).success(false).error(e.getMessage()).build());
      }
    }
    return results;
  }

  /** Returns an error message, or null after the decision was changed in memory. */
  private static String applyDecisionReview(
      MdmDecision decision, MdmReviewRequest request, RuleSet rules) {
    switch (request.getAction()) {
      case REJECT:
        decision.setStatus(MdmDecision.Status.REJECTED);
        return null;
      case APPROVE:
        if (nullOrEmpty(decision.getSuggestedElementId())) {
          return "没有唯一的建议要素，请使用 OVERRIDE 指定要素";
        }
        decision.setFinalElementId(decision.getSuggestedElementId());
        decision.setFinalLevel(null);
        decision.setStatus(MdmDecision.Status.APPROVED);
        return null;
      case OVERRIDE:
        return applyOverride(decision, request, rules);
      default:
        return "不支持的操作";
    }
  }

  private static String applyOverride(MdmDecision decision, MdmReviewRequest request, RuleSet rules) {
    String elementId =
        nullOrEmpty(request.getFinalElementId())
            ? decision.getSuggestedElementId()
            : request.getFinalElementId();
    if (nullOrEmpty(elementId)) {
      return "OVERRIDE 必须指定 finalElementId";
    }
    ElementRule rule;
    try {
      rule = rules.element(elementId);
    } catch (NoSuchElementException e) {
      return "未知的数据要素 " + elementId;
    }
    String level = request.getFinalLevel();
    if (nullOrEmpty(level)) {
      level =
          nullOrEmpty(request.getFinalElementId())
              ? decision.getSuggestedLevel()
              : defaultLevelOf(rule, rules);
    }
    if (nullOrEmpty(level) || !Levels.LEVELS.contains(level)) {
      return "未知的级别 " + level;
    }
    decision.setFinalElementId(elementId);
    decision.setFinalLevel(level);
    decision.setStatus(MdmDecision.Status.APPROVED);
    return null;
  }

  /** Approving again must re-run write-back, so every live column goes back to PENDING. */
  private void requeueColumns(UUID decisionId) {
    for (MdmColumnResult column :
        parseAll(columnDao.listByDecisionId(decisionId.toString()), MdmColumnResult.class)) {
      if (column.isStale()
          || column.getWritebackStatus() == MdmColumnResult.WritebackStatus.PENDING) {
        continue;
      }
      column.setWritebackStatus(MdmColumnResult.WritebackStatus.PENDING);
      column.setWritebackError(null);
      columnDao.update(column.getId(), JsonUtils.pojoToJson(column));
    }
  }

  public List<MdmReviewResult> reviewTables(MdmReviewRequest request, String user) {
    requireValidAction(request);
    RuleSet rules = RulesLoader.load();
    Set<String> themes = knownThemes(rules);
    long now = System.currentTimeMillis();
    List<MdmReviewResult> results = new ArrayList<>();
    for (UUID id : request.getIds()) {
      try {
        MdmTableResult table = parse(tableDao.findById(id), MdmTableResult.class);
        if (table == null) {
          results.add(MdmReviewResult.builder().id(id).success(false).error("表结果不存在").build());
          continue;
        }
        String error = applyTableReview(table, request, themes);
        if (error != null) {
          results.add(MdmReviewResult.builder().id(id).success(false).error(error).build());
          continue;
        }
        table.setReviewedBy(user);
        table.setReviewedAt(now);
        table.setReviewReason(request.getReason());
        tableDao.update(id, JsonUtils.pojoToJson(table));
        results.add(MdmReviewResult.builder().id(id).success(true).build());
      } catch (RuntimeException e) {
        LOG.warn("MDM table review failed for {}", id, e);
        results.add(MdmReviewResult.builder().id(id).success(false).error(e.getMessage()).build());
      }
    }
    return results;
  }

  private static Set<String> knownThemes(RuleSet rules) {
    Set<String> themes = new TreeSet<>();
    for (ElementRule element : rules.getElements()) {
      if (!nullOrEmpty(element.getTheme())) {
        themes.add(element.getTheme());
      }
    }
    rules.getPrototypes().getFingerprints().forEach(item -> themes.add(item.getTheme()));
    return themes;
  }

  private static String applyTableReview(
      MdmTableResult table, MdmReviewRequest request, Set<String> themes) {
    switch (request.getAction()) {
      case REJECT:
        table.setMasterStatus(MdmTableResult.MasterStatus.REJECTED);
        return null;
      case APPROVE:
        if (nullOrEmpty(table.getTheme())) {
          return "没有建议的主数据主题，请使用 OVERRIDE 指定主题";
        }
        table.setMasterStatus(MdmTableResult.MasterStatus.APPROVED);
        return null;
      case OVERRIDE:
        if (nullOrEmpty(request.getTheme()) || !themes.contains(request.getTheme())) {
          return "未知的主数据主题 " + request.getTheme();
        }
        table.setTheme(request.getTheme());
        table.setMasterStatus(MdmTableResult.MasterStatus.APPROVED);
        return null;
      default:
        return "不支持的操作";
    }
  }

  // ---------------------------------------------------------------------------------------------
  // Write-back
  // ---------------------------------------------------------------------------------------------

  private record Candidate(MdmColumnResult column, MdmDecision decision, ColumnGrade grade) {}

  private record ColumnPlan(
      Candidate candidate,
      List<TagLabel> existing,
      WriteOp levelOp,
      boolean manualSkip,
      String categoryFqn,
      String reason,
      boolean writeCategory,
      String error) {}

  private void requireMatrixConfirmed() {
    if (!getRulesState().isMatrixConfirmed()) {
      throw BadRequestException.of("分级矩阵尚未确认，不能回写数据分级标签");
    }
  }

  public MdmWritebackPreview previewWriteback() {
    RuleSet rules = RulesLoader.load();
    return toPreview(planColumns(rules), rules.getVersion());
  }

  public MdmWritebackResult executeWriteback(String user) {
    requireMatrixConfirmed();
    RuleSet rules = RulesLoader.load();
    List<ColumnPlan> plans = planColumns(rules);
    Map<String, List<ColumnPlan>> byTable = new LinkedHashMap<>();
    for (ColumnPlan plan : plans) {
      byTable
          .computeIfAbsent(plan.candidate().column().getTableFqn(), key -> new ArrayList<>())
          .add(plan);
    }
    MdmWritebackResult result = new MdmWritebackResult();
    TableRepository tableRepository = (TableRepository) Entity.getEntityRepository(Entity.TABLE);
    for (Map.Entry<String, List<ColumnPlan>> entry : byTable.entrySet()) {
      boolean changed = false;
      for (ColumnPlan plan : entry.getValue()) {
        MdmColumnResult column = plan.candidate().column();
        try {
          if (plan.error() != null) {
            throw new IllegalStateException(plan.error());
          }
          if (plan.manualSkip()) {
            column.setWritebackStatus(MdmColumnResult.WritebackStatus.SKIPPED_MANUAL);
            column.setWritebackError(null);
            result.setSkippedManual(result.getSkippedManual() + 1);
          } else {
            changed |= applyColumnPlan(tableRepository, plan, user);
            column.setWritebackStatus(MdmColumnResult.WritebackStatus.WRITTEN);
            column.setWritebackError(null);
            result.setWritten(result.getWritten() + 1);
          }
        } catch (RuntimeException e) {
          LOG.warn("MDM write-back failed for {}", column.getColumnFqn(), e);
          column.setWritebackStatus(MdmColumnResult.WritebackStatus.FAILED);
          column.setWritebackError(e.getMessage());
          result.setFailed(result.getFailed() + 1);
          result.getErrors().add(column.getColumnFqn() + ": " + e.getMessage());
        }
        columnDao.update(column.getId(), JsonUtils.pojoToJson(column));
      }
      if (changed) {
        refreshSearch(entry.getKey());
      }
    }
    return result;
  }

  private void refreshSearch(String tableFqn) {
    try {
      EntityReference reference =
          Entity.getEntityReferenceByName(Entity.TABLE, tableFqn, Include.NON_DELETED);
      Entity.getSearchRepository().updateEntity(reference);
    } catch (RuntimeException e) {
      LOG.warn("MDM could not refresh search index for {}", tableFqn, e);
    }
  }

  private List<Candidate> collectCandidates() {
    Map<UUID, MdmDecision> approved = new HashMap<>();
    for (MdmDecision decision :
        parseAll(decisionDao.listByStatus(MdmDecision.Status.APPROVED.name()), MdmDecision.class)) {
      if (!decision.isStale()) {
        approved.put(decision.getId(), decision);
      }
    }
    List<MdmColumnResult> pending = new ArrayList<>();
    pending.addAll(
        parseAll(
            columnDao.listByWritebackStatus(MdmColumnResult.WritebackStatus.PENDING.name()),
            MdmColumnResult.class));
    pending.addAll(
        parseAll(
            columnDao.listByWritebackStatus(MdmColumnResult.WritebackStatus.FAILED.name()),
            MdmColumnResult.class));
    List<Candidate> candidates = new ArrayList<>();
    for (MdmColumnResult column : pending) {
      MdmDecision decision = approved.get(column.getDecisionId());
      if (decision == null) {
        continue;
      }
      String elementId =
          nullOrEmpty(decision.getFinalElementId())
              ? column.getElementId()
              : decision.getFinalElementId();
      String level =
          nullOrEmpty(decision.getFinalLevel()) ? column.getLevel() : decision.getFinalLevel();
      ColumnSnapshot snapshot =
          ColumnSnapshot.builder().table(column.getTableFqn()).name(column.getColumnName()).build();
      candidates.add(
          new Candidate(
              column, decision, new ColumnGrade(snapshot, level, elementId, column.getEvidence(), false)));
    }
    return candidates;
  }

  private List<ColumnPlan> planColumns(RuleSet rules) {
    List<Candidate> candidates = collectCandidates();
    List<ColumnGrade> grades = new ArrayList<>();
    Set<String> targets = new HashSet<>();
    List<Map<String, String>> existingTargets = new ArrayList<>();
    Map<String, List<TagLabel>> existingByTarget = new HashMap<>();
    for (Candidate candidate : candidates) {
      String target = WritebackPlanner.targetOf(candidate.grade());
      List<TagLabel> existing = tagUsageDao.getTags(candidate.column().getColumnFqn());
      existingByTarget.put(target, existing);
      for (TagLabel label : existing) {
        if (label.getTagFQN().startsWith(GRADE_PREFIX)) {
          Map<String, String> item = new HashMap<>();
          item.put("target", target);
          item.put("tag", label.getTagFQN().substring(GRADE_PREFIX.length()));
          item.put("source", label.getLabelType().value());
          item.put("state", label.getState().value());
          item.put("reason", label.getReason() == null ? "" : label.getReason());
          existingTargets.add(item);
        }
      }
      if (candidate.grade().getLevel() != null && candidate.grade().getElementId() != null) {
        grades.add(candidate.grade());
        targets.add(target);
      }
    }
    Map<String, WriteOp> opsByTarget = new HashMap<>();
    for (WriteOp op : WritebackPlanner.planWrites(grades, targets, existingTargets, rules.getVersion())) {
      opsByTarget.put(op.getTarget(), op);
    }
    List<ColumnPlan> plans = new ArrayList<>();
    for (Candidate candidate : candidates) {
      plans.add(planColumn(candidate, rules, existingByTarget, opsByTarget));
    }
    return plans;
  }

  private ColumnPlan planColumn(
      Candidate candidate,
      RuleSet rules,
      Map<String, List<TagLabel>> existingByTarget,
      Map<String, WriteOp> opsByTarget) {
    ColumnGrade grade = candidate.grade();
    String target = WritebackPlanner.targetOf(grade);
    List<TagLabel> existing = existingByTarget.get(target);
    if (grade.getLevel() == null || grade.getElementId() == null) {
      return new ColumnPlan(candidate, existing, null, false, null, null, false, "缺少要素或级别，请先复核并指定");
    }
    String categoryFqn = null;
    try {
      String category = rules.element(grade.getElementId()).getCategory();
      categoryFqn = nullOrEmpty(category) ? null : CATEGORY_PREFIX + category;
    } catch (NoSuchElementException e) {
      return new ColumnPlan(candidate, existing, null, false, null, null, false, "未知的数据要素 " + grade.getElementId());
    }
    WriteOp levelOp = opsByTarget.get(target);
    boolean manualSkip = levelOp != null && WriteOp.SKIPPED_MANUAL.equals(levelOp.getSkipped());
    String reason = grade.getElementId() + "@" + rules.getVersion() + ";evidence=" + grade.getEvidence();
    boolean writeCategory = categoryFqn != null && needsTag(existing, categoryFqn, reason);
    return new ColumnPlan(candidate, existing, levelOp, manualSkip, categoryFqn, reason, writeCategory, null);
  }

  private static boolean needsTag(List<TagLabel> existing, String tagFqn, String reason) {
    String prefix = tagFqn.substring(0, tagFqn.indexOf('.') + 1);
    for (TagLabel label : existing) {
      if (!label.getTagFQN().startsWith(prefix)) {
        continue;
      }
      if (label.getLabelType() == TagLabel.LabelType.MANUAL) {
        return false;
      }
      if (label.getTagFQN().equals(tagFqn) && reason.equals(label.getReason())) {
        return false;
      }
    }
    return true;
  }

  private MdmWritebackPreview toPreview(List<ColumnPlan> plans, String ruleVersion) {
    MdmWritebackPreview preview = MdmWritebackPreview.builder().ruleVersion(ruleVersion).build();
    for (ColumnPlan plan : plans) {
      if (plan.error() != null) {
        continue;
      }
      String target = plan.candidate().column().getColumnFqn();
      if (plan.manualSkip()) {
        preview
            .getOperations()
            .add(copyWithTag(plan.levelOp(), target, GRADE_PREFIX + plan.levelOp().getTag()));
        preview.setSkippedManual(preview.getSkippedManual() + 1);
        continue;
      }
      if (plan.levelOp() != null) {
        preview
            .getOperations()
            .add(copyWithTag(plan.levelOp(), target, GRADE_PREFIX + plan.levelOp().getTag()));
        preview.setToWrite(preview.getToWrite() + 1);
      }
      if (plan.writeCategory()) {
        preview
            .getOperations()
            .add(
                new WriteOp(
                    target,
                    plan.categoryFqn(),
                    WritebackPlanner.AUTOMATED,
                    WritebackPlanner.CONFIRMED,
                    plan.reason(),
                    ""));
        preview.setToWrite(preview.getToWrite() + 1);
      }
    }
    return preview;
  }

  private static WriteOp copyWithTag(WriteOp op, String target, String tag) {
    return new WriteOp(target, tag, op.getSource(), op.getState(), op.getReason(), op.getSkipped());
  }

  /** Applies one column plan; returns true when a tag was changed. */
  private boolean applyColumnPlan(TableRepository repository, ColumnPlan plan, String user) {
    String columnFqn = plan.candidate().column().getColumnFqn();
    boolean changed = false;
    if (plan.levelOp() != null) {
      changed |=
          replaceAutomatedTag(
              repository,
              columnFqn,
              plan.existing(),
              GRADE_PREFIX + plan.levelOp().getTag(),
              plan.levelOp().getReason(),
              user);
    }
    if (plan.writeCategory()) {
      changed |=
          replaceAutomatedTag(
              repository, columnFqn, plan.existing(), plan.categoryFqn(), plan.reason(), user);
    }
    return changed;
  }

  /**
   * Replaces the automated tag of the classification that {@code tagFqn} belongs to. The
   * classifications are mutually exclusive, so the previous automated tag must go first.
   */
  private boolean replaceAutomatedTag(
      TableRepository repository,
      String targetFqn,
      List<TagLabel> existing,
      String tagFqn,
      String reason,
      String user) {
    TagLabelUtil.getTag(tagFqn);
    String prefix = tagFqn.substring(0, tagFqn.indexOf('.') + 1);
    List<TagLabel> stale = new ArrayList<>();
    for (TagLabel label : existing) {
      if (label.getTagFQN().startsWith(prefix) && label.getLabelType() == TagLabel.LabelType.AUTOMATED) {
        stale.add(label);
      }
    }
    repository.applyTagsDelete(stale, targetFqn);
    repository.applyTags(List.of(automatedLabel(tagFqn, reason, user)), targetFqn);
    return true;
  }

  private static TagLabel automatedLabel(String tagFqn, String reason, String user) {
    return new TagLabel()
        .withTagFQN(tagFqn)
        .withSource(TagLabel.TagSource.CLASSIFICATION)
        .withLabelType(TagLabel.LabelType.AUTOMATED)
        .withState(TagLabel.State.CONFIRMED)
        .withReason(reason)
        .withAppliedBy(user);
  }

  // ---------------------------------------------------------------------------------------------
  // Master-data write-back (table level; not gated by the grading matrix)
  // ---------------------------------------------------------------------------------------------

  private record TablePlan(MdmTableResult table, List<TagLabel> existing, String tagFqn, String reason, boolean manualSkip, boolean unchanged) {}

  private List<TablePlan> planTables() {
    String ruleVersion = RulesLoader.load().getVersion();
    List<TablePlan> plans = new ArrayList<>();
    for (MdmTableResult table :
        parseAll(
            tableDao.listByMasterStatus(MdmTableResult.MasterStatus.APPROVED.name()),
            MdmTableResult.class)) {
      if (table.isStale() || nullOrEmpty(table.getTheme())) {
        continue;
      }
      String tagFqn = MASTER_PREFIX + table.getTheme();
      String reason = "master@" + ruleVersion + ";prototype=" + table.getPrototype();
      List<TagLabel> existing = tagUsageDao.getTags(table.getTableFqn());
      boolean manual = false;
      boolean unchanged = false;
      for (TagLabel label : existing) {
        if (!label.getTagFQN().startsWith(MASTER_PREFIX)) {
          continue;
        }
        if (label.getLabelType() == TagLabel.LabelType.MANUAL) {
          manual = true;
        } else if (label.getTagFQN().equals(tagFqn) && reason.equals(label.getReason())) {
          unchanged = true;
        }
      }
      plans.add(new TablePlan(table, existing, tagFqn, reason, manual, unchanged));
    }
    return plans;
  }

  public MdmWritebackPreview previewMasterWriteback() {
    MdmWritebackPreview preview =
        MdmWritebackPreview.builder().ruleVersion(RulesLoader.load().getVersion()).build();
    for (TablePlan plan : planTables()) {
      if (plan.unchanged()) {
        continue;
      }
      String target = plan.table().getTableFqn();
      if (plan.manualSkip()) {
        preview
            .getOperations()
            .add(
                new WriteOp(
                    target,
                    plan.tagFqn(),
                    WritebackPlanner.AUTOMATED,
                    WritebackPlanner.CONFIRMED,
                    "",
                    WriteOp.SKIPPED_MANUAL));
        preview.setSkippedManual(preview.getSkippedManual() + 1);
      } else {
        preview
            .getOperations()
            .add(
                new WriteOp(
                    target,
                    plan.tagFqn(),
                    WritebackPlanner.AUTOMATED,
                    WritebackPlanner.CONFIRMED,
                    plan.reason(),
                    ""));
        preview.setToWrite(preview.getToWrite() + 1);
      }
    }
    return preview;
  }

  public MdmWritebackResult executeMasterWriteback(String user) {
    MdmWritebackResult result = new MdmWritebackResult();
    TableRepository tableRepository = (TableRepository) Entity.getEntityRepository(Entity.TABLE);
    for (TablePlan plan : planTables()) {
      if (plan.unchanged()) {
        continue;
      }
      String tableFqn = plan.table().getTableFqn();
      if (plan.manualSkip()) {
        result.setSkippedManual(result.getSkippedManual() + 1);
        continue;
      }
      try {
        replaceAutomatedTag(
            tableRepository, tableFqn, plan.existing(), plan.tagFqn(), plan.reason(), user);
        refreshSearch(tableFqn);
        result.setWritten(result.getWritten() + 1);
      } catch (RuntimeException e) {
        LOG.warn("MDM master-data write-back failed for {}", tableFqn, e);
        result.setFailed(result.getFailed() + 1);
        result.getErrors().add(tableFqn + ": " + e.getMessage());
      }
    }
    return result;
  }
}
