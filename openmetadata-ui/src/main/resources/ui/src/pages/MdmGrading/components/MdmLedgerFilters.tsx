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
import { SelectItemType } from '@openmetadata/ui-core-components';
import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';
import {
  MdmConflictBucket,
  MdmDecisionStatus,
  MdmEvidence,
} from '../../../interface/mdm.interface';
import {
  MDM_BUCKET_LABEL_KEY,
  MDM_EVIDENCE_LABEL_KEY,
  MDM_LEVELS,
  MDM_STATUS_LABEL_KEY,
} from '../MdmGrading.constants';
import { MdmLedgerFilters as Filters } from '../hooks/useMdmGrading';
import MdmFilterSelect from './MdmFilterSelect';

interface MdmLedgerFiltersProps {
  filters: Filters;
  onChange: (patch: Partial<Filters>) => void;
}

const MdmLedgerFilters = ({ filters, onChange }: MdmLedgerFiltersProps) => {
  const { t } = useTranslation();

  const statusOptions = useMemo<SelectItemType[]>(
    () =>
      Object.values(MdmDecisionStatus).map((status) => ({
        id: status,
        label: t(MDM_STATUS_LABEL_KEY[status]),
      })),
    [t]
  );
  const levelOptions = useMemo<SelectItemType[]>(
    () => MDM_LEVELS.map((level) => ({ id: level, label: level })),
    []
  );
  const evidenceOptions = useMemo<SelectItemType[]>(
    () =>
      Object.values(MdmEvidence).map((evidence) => ({
        id: evidence,
        label: t(MDM_EVIDENCE_LABEL_KEY[evidence]),
      })),
    [t]
  );
  const bucketOptions = useMemo<SelectItemType[]>(
    () =>
      Object.values(MdmConflictBucket)
        .filter((bucket) => bucket !== MdmConflictBucket.ALL)
        .map((bucket) => ({
          id: bucket,
          label: t(MDM_BUCKET_LABEL_KEY[bucket]),
        })),
    [t]
  );

  return (
    <div className="tw:flex tw:flex-wrap tw:gap-3" data-testid="mdm-filters">
      <MdmFilterSelect
        data-testid="mdm-filter-status"
        label={t('label.status')}
        options={statusOptions}
        value={filters.status}
        onChange={(value) =>
          onChange({ status: value as MdmDecisionStatus | undefined })
        }
      />
      <MdmFilterSelect
        data-testid="mdm-filter-level"
        label={t('label.level')}
        options={levelOptions}
        value={filters.level}
        onChange={(value) => onChange({ level: value })}
      />
      <MdmFilterSelect
        data-testid="mdm-filter-evidence"
        label={t('label.evidence')}
        options={evidenceOptions}
        value={filters.evidence}
        onChange={(value) =>
          onChange({ evidence: value as MdmEvidence | undefined })
        }
      />
      <MdmFilterSelect
        data-testid="mdm-filter-bucket"
        label={t('label.conflict-bucket')}
        options={bucketOptions}
        value={
          filters.bucket === MdmConflictBucket.ALL ? undefined : filters.bucket
        }
        onChange={(value) =>
          onChange({
            bucket: (value as MdmConflictBucket) ?? MdmConflictBucket.ALL,
          })
        }
      />
    </div>
  );
};

export default MdmLedgerFilters;
