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
import { BadgeColor } from '@openmetadata/ui-core-components';
import {
  MdmConflictBucket,
  MdmDecisionStatus,
  MdmEvidence,
  MdmMasterStatus,
  MdmWritebackStatus,
} from '../../interface/mdm.interface';

export const MDM_ALL_OPTION = 'all';

// Must stay in sync with `Levels.LEVELS` in the backend, lowest to highest.
export const MDM_LEVELS = ['一般1', '一般2', '一般3', '一般4', '重要', '核心'];

export const MDM_PAGE_SIZE = 25;

export enum MdmGradingTab {
  LEDGER = 'ledger',
  TABLES = 'tables',
  WRITEBACK = 'writeback',
  RUNS = 'runs',
}

export const MDM_STATUS_LABEL_KEY: Record<MdmDecisionStatus, string> = {
  [MdmDecisionStatus.PENDING]: 'label.pending-review',
  [MdmDecisionStatus.APPROVED]: 'label.approved',
  [MdmDecisionStatus.REJECTED]: 'label.rejected',
  [MdmDecisionStatus.NEEDS_REVIEW]: 'label.needs-review',
};

export const MDM_STATUS_COLOR: Record<
  MdmDecisionStatus,
  BadgeColor<'color'>
> = {
  [MdmDecisionStatus.PENDING]: 'gray',
  [MdmDecisionStatus.APPROVED]: 'success',
  [MdmDecisionStatus.REJECTED]: 'error',
  [MdmDecisionStatus.NEEDS_REVIEW]: 'warning',
};

export const MDM_MASTER_STATUS_LABEL_KEY: Record<MdmMasterStatus, string> = {
  [MdmMasterStatus.PENDING]: 'label.pending-review',
  [MdmMasterStatus.APPROVED]: 'label.approved',
  [MdmMasterStatus.REJECTED]: 'label.rejected',
};

export const MDM_MASTER_STATUS_COLOR: Record<
  MdmMasterStatus,
  BadgeColor<'color'>
> = {
  [MdmMasterStatus.PENDING]: 'gray',
  [MdmMasterStatus.APPROVED]: 'success',
  [MdmMasterStatus.REJECTED]: 'error',
};

export const MDM_EVIDENCE_LABEL_KEY: Record<MdmEvidence, string> = {
  [MdmEvidence.BOTH]: 'label.evidence-both',
  [MdmEvidence.COMMENT]: 'label.evidence-comment',
  [MdmEvidence.NAME]: 'label.evidence-name',
  [MdmEvidence.INHERITED]: 'label.evidence-inherited',
};

export const MDM_BUCKET_LABEL_KEY: Record<MdmConflictBucket, string> = {
  [MdmConflictBucket.ALL]: 'label.all',
  [MdmConflictBucket.SUMMARY]: 'label.mdm-bucket-summary',
  [MdmConflictBucket.EXCEPTIONS]: 'label.mdm-bucket-exceptions',
  [MdmConflictBucket.IMPORTANT]: 'label.mdm-bucket-important',
};

export const MDM_WRITEBACK_STATUS_COLOR: Record<
  MdmWritebackStatus,
  BadgeColor<'color'>
> = {
  [MdmWritebackStatus.PENDING]: 'gray',
  [MdmWritebackStatus.WRITTEN]: 'success',
  [MdmWritebackStatus.SKIPPED_MANUAL]: 'warning',
  [MdmWritebackStatus.FAILED]: 'error',
};
