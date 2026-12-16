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
import { AxiosError } from 'axios';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  MdmConflictBucket,
  MdmDecision,
  MdmDecisionListParams,
  MdmDecisionStatus,
  MdmEvidence,
  MdmReviewAction,
  MdmReviewRequest,
} from '../../../interface/mdm.interface';
import { getMdmDecisions, reviewMdmDecisions } from '../../../rest/mdmAPI';
import {
  showErrorToast,
  showSuccessToast,
  showWarningToast,
} from '../../../utils/ToastUtils';
import { MDM_PAGE_SIZE } from '../MdmGrading.constants';

export interface MdmLedgerFilters {
  status?: MdmDecisionStatus;
  level?: string;
  evidence?: MdmEvidence;
  bucket: MdmConflictBucket;
}

export type MdmReviewExtras = Pick<
  MdmReviewRequest,
  'finalElementId' | 'finalLevel' | 'reason'
>;

const DEFAULT_FILTERS: MdmLedgerFilters = { bucket: MdmConflictBucket.ALL };

export const useMdmGrading = (onReviewed?: () => void) => {
  const { t } = useTranslation();
  const [filters, setFilters] = useState<MdmLedgerFilters>(DEFAULT_FILTERS);
  const [page, setPage] = useState(1);
  const [decisions, setDecisions] = useState<MdmDecision[]>([]);
  const [total, setTotal] = useState(0);
  const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set());
  const [isLoading, setIsLoading] = useState(true);
  const [isReviewing, setIsReviewing] = useState(false);

  const params = useMemo<MdmDecisionListParams>(
    () => ({
      status: filters.status,
      level: filters.level,
      evidence: filters.evidence,
      bucket:
        filters.bucket === MdmConflictBucket.ALL ? undefined : filters.bucket,
      limit: MDM_PAGE_SIZE,
      offset: (page - 1) * MDM_PAGE_SIZE,
    }),
    [filters, page]
  );

  const fetchDecisions = useCallback(async () => {
    try {
      setIsLoading(true);
      const response = await getMdmDecisions(params);
      // Some deployments return the full list ignoring limit/offset.
      const isUnpaged = response.data.length > MDM_PAGE_SIZE;
      setDecisions(
        isUnpaged
          ? response.data.slice(
              (page - 1) * MDM_PAGE_SIZE,
              page * MDM_PAGE_SIZE
            )
          : response.data
      );
      setTotal(response.paging?.total ?? response.data.length);
    } catch (error) {
      showErrorToast(
        error as AxiosError,
        t('server.entity-fetch-error', { entity: t('label.ledger') })
      );
    } finally {
      setIsLoading(false);
    }
  }, [params, page, t]);

  const updateFilters = useCallback((patch: Partial<MdmLedgerFilters>) => {
    setFilters((previous) => ({ ...previous, ...patch }));
    setPage(1);
    setSelectedIds(new Set());
  }, []);

  const changePage = useCallback((nextPage: number) => {
    setPage(nextPage);
    setSelectedIds(new Set());
  }, []);

  const selectAllOnPage = useCallback(
    (selection: Set<string> | 'all') =>
      setSelectedIds(
        selection === 'all'
          ? new Set(decisions.map((decision) => decision.id))
          : selection
      ),
    [decisions]
  );

  const review = useCallback(
    async (action: MdmReviewAction, extras: MdmReviewExtras = {}) => {
      if (selectedIds.size === 0) {
        return false;
      }
      try {
        setIsReviewing(true);
        const results = await reviewMdmDecisions({
          ids: [...selectedIds],
          action,
          ...extras,
        });
        const failed = results.filter((result) => !result.success);
        if (failed.length > 0) {
          showWarningToast(
            t('message.mdm-review-partial-failure', {
              success: results.length - failed.length,
              failed: failed.length,
            })
          );
        } else {
          showSuccessToast(
            t('message.mdm-review-success', { count: results.length })
          );
        }
        setSelectedIds(new Set());
        await fetchDecisions();
        onReviewed?.();

        return failed.length === 0;
      } catch (error) {
        showErrorToast(error as AxiosError);

        return false;
      } finally {
        setIsReviewing(false);
      }
    },
    [selectedIds, fetchDecisions, onReviewed, t]
  );

  useEffect(() => {
    fetchDecisions();
  }, [fetchDecisions]);

  return {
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
    refresh: fetchDecisions,
  };
};
