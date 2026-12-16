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
  PaginationCardWithControls,
  Typography,
} from '@openmetadata/ui-core-components';
import { useCallback, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { MdmDecision, MdmReviewAction } from '../../../interface/mdm.interface';
import { useMdmGrading } from '../hooks/useMdmGrading';
import { MDM_PAGE_SIZE } from '../MdmGrading.constants';
import MdmDecisionColumnsDrawer from './MdmDecisionColumnsDrawer';
import MdmLedgerFilters from './MdmLedgerFilters';
import MdmLedgerTable from './MdmLedgerTable';
import MdmOverrideDrawer from './MdmOverrideDrawer';

interface MdmLedgerTabProps {
  onReviewed: () => void;
}

const MdmLedgerTab = ({ onReviewed }: MdmLedgerTabProps) => {
  const { t } = useTranslation();
  const {
    filters,
    updateFilters,
    page,
    changePage,
    decisions,
    total,
    selectedIds,
    selectAllOnPage,
    isLoading,
    isReviewing,
    review,
  } = useMdmGrading(onReviewed);
  const [activeDecision, setActiveDecision] = useState<MdmDecision>();
  const [isOverrideOpen, setIsOverrideOpen] = useState(false);

  const hasSelection = selectedIds.size > 0;

  const handleOverride = useCallback(
    async (extras: Parameters<typeof review>[1]) => {
      if (await review(MdmReviewAction.OVERRIDE, extras)) {
        setIsOverrideOpen(false);
      }
    },
    [review]
  );

  return (
    <div className="tw:flex tw:flex-col tw:gap-4" data-testid="mdm-ledger-tab">
      <div className="tw:flex tw:flex-wrap tw:items-end tw:justify-between tw:gap-3">
        <MdmLedgerFilters filters={filters} onChange={updateFilters} />
        <div className="tw:flex tw:items-center tw:gap-2">
          {hasSelection && (
            <Typography className="tw:text-tertiary" size="text-sm">
              {t('message.mdm-selected-count', { count: selectedIds.size })}
            </Typography>
          )}
          <Button
            color="primary"
            data-testid="mdm-approve"
            isDisabled={!hasSelection}
            isLoading={isReviewing}
            size="sm"
            onClick={() => review(MdmReviewAction.APPROVE)}>
            {t('label.approve')}
          </Button>
          <Button
            color="secondary-destructive"
            data-testid="mdm-reject"
            isDisabled={!hasSelection || isReviewing}
            size="sm"
            onClick={() => review(MdmReviewAction.REJECT)}>
            {t('label.reject')}
          </Button>
          <Button
            color="secondary"
            data-testid="mdm-override"
            isDisabled={!hasSelection || isReviewing}
            size="sm"
            onClick={() => setIsOverrideOpen(true)}>
            {t('label.override')}
          </Button>
        </div>
      </div>

      <MdmLedgerTable
        decisions={decisions}
        isLoading={isLoading}
        selectedIds={selectedIds}
        onOpenDecision={setActiveDecision}
        onSelectionChange={selectAllOnPage}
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

      <MdmOverrideDrawer
        isOpen={isOverrideOpen}
        isSubmitting={isReviewing}
        selectedCount={selectedIds.size}
        onClose={() => setIsOverrideOpen(false)}
        onSubmit={handleOverride}
      />
      <MdmDecisionColumnsDrawer
        decision={activeDecision}
        onClose={() => setActiveDecision(undefined)}
      />
    </div>
  );
};

export default MdmLedgerTab;
