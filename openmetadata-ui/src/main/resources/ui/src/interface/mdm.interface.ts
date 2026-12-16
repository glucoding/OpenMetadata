/*
 *  Copyright 2026 Collate.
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

/**
 * Hand-written mirrors of `org.openmetadata.service.mdm.model.*`.
 * Field names follow the backend POJOs (camelCase) except the rule definitions,
 * which the backend serializes as snake_case (`@JsonNaming`).
 */

export enum MdmDecisionStatus {
  PENDING = 'PENDING',
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
  NEEDS_REVIEW = 'NEEDS_REVIEW',
}

export enum MdmReviewAction {
  APPROVE = 'APPROVE',
  REJECT = 'REJECT',
  OVERRIDE = 'OVERRIDE',
}

export enum MdmEvidence {
  BOTH = 'both',
  COMMENT = 'comment',
  NAME = 'name',
  INHERITED = 'inherited',
}

export enum MdmConflictBucket {
  ALL = 'all',
  SUMMARY = 'summary',
  EXCEPTIONS = 'exceptions',
  IMPORTANT = 'important',
}

export enum MdmMasterStatus {
  PENDING = 'PENDING',
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
}

export enum MdmWritebackStatus {
  PENDING = 'PENDING',
  WRITTEN = 'WRITTEN',
  SKIPPED_MANUAL = 'SKIPPED_MANUAL',
  FAILED = 'FAILED',
}

export enum MdmTablePrototype {
  ENTITY = 'entity',
  DOCUMENT = 'document',
  CONFIG = 'config',
  DETAIL = 'detail',
  LOG = 'log',
  TECHNICAL = 'technical',
  OTHER = 'other',
}

export interface MdmSummary {
  pending: number;
  approved: number;
  exceptions: number;
  importantCandidates: number;
  lastRunAt?: number;
  ruleVersion?: string;
  matrixConfirmed: boolean;
}

export interface MdmDecision {
  id: string;
  signatureHash?: string;
  columnName: string;
  comment?: string;
  suggestedElementId?: string;
  suggestedElementName?: string;
  category?: string;
  suggestedLevel?: string;
  evidence?: MdmEvidence;
  conflict: boolean;
  columnCount: number;
  services: string[];
  tables: string[];
  status: MdmDecisionStatus;
  finalElementId?: string;
  finalLevel?: string;
  reviewedBy?: string;
  reviewedAt?: number;
  reviewReason?: string;
  ruleVersion?: string;
  createdAt?: number;
  updatedAt?: number;
  stale: boolean;
}

export interface MdmColumnResult {
  id: string;
  decisionId: string;
  columnFqn: string;
  tableFqn: string;
  serviceName?: string;
  columnName: string;
  comment?: string;
  dataType?: string;
  level?: string;
  elementId?: string;
  evidence?: MdmEvidence;
  writebackStatus: MdmWritebackStatus;
  writebackError?: string;
  stale: boolean;
}

export interface MdmTableResult {
  id: string;
  tableFqn: string;
  serviceName?: string;
  databaseName?: string;
  prototype?: MdmTablePrototype;
  theme?: string;
  elements: string[];
  referencedBy: number;
  tableLevel?: string;
  masterStatus: MdmMasterStatus;
  reviewedBy?: string;
  reviewedAt?: number;
  reviewReason?: string;
  codeColumn?: string;
}

export interface MdmReviewRequest {
  ids: string[];
  action: MdmReviewAction;
  finalElementId?: string;
  finalLevel?: string;
  theme?: string;
  reason?: string;
}

export interface MdmReviewResult {
  id: string;
  success: boolean;
  error?: string;
}

export interface MdmWriteOp {
  target: string;
  tag: string;
  source?: string;
  state?: string;
  reason?: string;
  skipped?: string;
}

export interface MdmWritebackPreview {
  operations: MdmWriteOp[];
  toWrite: number;
  skippedManual: number;
  ruleVersion?: string;
}

export interface MdmWritebackResult {
  written: number;
  skippedManual: number;
  failed: number;
  errors: string[];
}

export interface MdmListResponse<T> {
  data: T[];
  paging?: { total: number };
}

export interface MdmDecisionListParams {
  status?: MdmDecisionStatus;
  level?: string;
  evidence?: MdmEvidence;
  bucket?: MdmConflictBucket;
  limit?: number;
  offset?: number;
}

export interface MdmMasterTableListParams {
  prototype?: MdmTablePrototype;
  masterStatus?: MdmMasterStatus;
  limit?: number;
  offset?: number;
}

export interface MdmElementRule {
  id: string;
  name: string;
  comment_keywords?: string[];
  name_patterns?: string[];
  category?: string;
  default_level?: string;
  pii?: string;
  theme?: string;
  role?: string;
}

export interface MdmComboRule {
  id: string;
  elements: string[];
  level: string;
}

export interface MdmMatrix {
  version?: string;
  confirmed: boolean;
  sensitive_floor?: string;
  combos: MdmComboRule[];
}

export interface MdmFingerprint {
  theme: string;
  all: string[];
  any: string[];
}

export interface MdmPrototypeRules {
  version?: string;
  similarity_threshold?: number;
  technical_contains?: string[];
  log_suffixes?: string[];
  config_contains?: string[];
  config_suffixes?: string[];
  detail_suffixes?: string[];
  document_prefixes?: string[];
  entity_prefixes?: string[];
  overrides?: Record<string, string>;
  fingerprints?: MdmFingerprint[];
}

export interface MdmRules {
  version?: string;
  elements: MdmElementRule[];
  matrix?: MdmMatrix;
  prototypes?: MdmPrototypeRules;
  matrixConfirmed?: boolean;
}
