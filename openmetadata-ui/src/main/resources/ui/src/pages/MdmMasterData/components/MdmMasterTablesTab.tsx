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
import {
  Button,
  Input,
  PaginationCardWithControls,
  SelectItemType,
} from '@openmetadata/ui-core-components';
import { useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  MdmMasterStatus,
  MdmReviewAction,
  MdmTablePrototype,
} from '../../../interface/mdm.interface';
import MdmFilterSelect from '../../MdmGrading/components/MdmFilterSelect';
import MdmTableResultsTable from '../../MdmGrading/components/MdmTableResultsTable';
import {
  MDM_MASTER_STATUS_LABEL_KEY,
  MDM_PAGE_SIZE,
} from '../../MdmGrading/MdmGrading.constants';
import { useMdmMasterTables } from '../hooks/useMdmMasterTables';
import MdmThemeModal from './MdmThemeModal';

export enum MdmMasterTablesVariant {
  CANDIDATES = 'candidates',
  CODES = 'codes',
  PROTOTYPES = 'prototypes',
}

interface MdmMasterTablesTabProps {
  variant: MdmMasterTablesVariant;
}

const MdmMasterTablesTab = ({ variant }: MdmMasterTablesTabProps) => {
  const { t } = useTranslation();
  const isCandidates = variant === MdmMasterTablesVariant.CANDIDATES;
  const {
    filters,
    updateFilters,
    tables,
    total,
    page,
    changePage,
    selectedIds,
    select,
    isLoading,
    isReviewing,
    review,
  } = useMdmMasterTables({
    initialFilters: isCandidates ? { prototype: MdmTablePrototype.ENTITY } : {},
    onlyCodeReferences: variant === MdmMasterTablesVariant.CODES,
  });
  const [isThemeModalOpen, setIsThemeModalOpen] = useState(false);

  const statusOptions = useMemo<SelectItemType[]>(
    () =>
      Object.values(MdmMasterStatus).map((status) => ({
        id: status,
        label: t(MDM_MASTER_STATUS_LABEL_KEY[status]),
      })),
    [t]
  );
  const prototypeOptions = useMemo<SelectItemType[]>(
    () =>
      Object.values(MdmTablePrototype).map((prototype) => ({
        id: prototype,
        label: t(`label.mdm-prototype-${prototype}`),
      })),
    [t]
  );

  const hasSelection = selectedIds.size > 0;

  const handleThemeSubmit = async (theme: string) => {
    if (await review(MdmReviewAction.OVERRIDE, theme)) {
      setIsThemeModalOpen(false);
    }
  };

  return (
    <div
      className="tw:flex tw:flex-col tw:gap-4"
      data-testid={`mdm-master-${variant}`}>
      <div className="tw:flex tw:flex-wrap tw:items-end tw:justify-between tw:gap-3">
        <div className="tw:flex tw:flex-wrap tw:items-end tw:gap-3">
          {variant === MdmMasterTablesVariant.PROTOTYPES && (
            <MdmFilterSelect
              data-testid="mdm-filter-prototype"
              label={t('label.prototype')}
              options={prototypeOptions}
              value={filters.prototype}
              onChange={(value) =>
                updateFilters({ prototype: value as MdmTablePrototype })
              }
            />
          )}
          <MdmFilterSelect
            data-testid="mdm-filter-master-status"
            label={t('label.master-status')}
            options={statusOptions}
            value={filters.masterStatus}
            onChange={(value) =>
              updateFilters({ masterStatus: value as MdmMasterStatus })
            }
          />
          <div className="tw:w-48">
            <Input
              data-testid="mdm-filter-theme"
              label={t('label.theme')}
              size="sm"
              value={filters.theme ?? ''}
              onChange={(value) => updateFilters({ theme: value })}
            />
          </div>
        </div>
        {isCandidates && (
          <div className="tw:flex tw:gap-2">
            <Button
              color="primary"
              data-testid="mdm-master-confirm"
              isDisabled={!hasSelection}
              isLoading={isReviewing}
              size="sm"
              onClick={() => review(MdmReviewAction.APPROVE)}>
              {t('label.confirm-as-master-data')}
            </Button>
            <Button
              color="secondary-destructive"
              data-testid="mdm-master-reject"
              isDisabled={!hasSelection || isReviewing}
              size="sm"
              onClick={() => review(MdmReviewAction.REJECT)}>
              {t('label.reject')}
            </Button>
            <Button
              color="secondary"
              data-testid="mdm-master-change-theme"
              isDisabled={!hasSelection || isReviewing}
              size="sm"
              onClick={() => setIsThemeModalOpen(true)}>
              {t('label.change-theme')}
            </Button>
          </div>
        )}
      </div>

      <MdmTableResultsTable
        ariaLabel={t(`label.mdm-tab-${variant}`)}
        data-testid={`mdm-master-table-${variant}`}
        isLoading={isLoading}
        selectedIds={isCandidates ? selectedIds : undefined}
        tables={tables}
        onSelectionChange={isCandidates ? select : undefined}
      />

      {total > MDM_PAGE_SIZE && (
        <PaginationCardWithControls
          page={page}
          pageSize={MDM_PAGE_SIZE}
          pageSizeOptions={[MDM_PAGE_SIZE]}
          total={Math.ceil(total / MDM_PAGE_SIZE)}
          onPageChange={changePage}
        />
      )}

      <MdmThemeModal
        isOpen={isThemeModalOpen}
        isSubmitting={isReviewing}
        onClose={() => setIsThemeModalOpen(false)}
        onSubmit={handleThemeSubmit}
      />
    </div>
  );
};

export default MdmMasterTablesTab;
