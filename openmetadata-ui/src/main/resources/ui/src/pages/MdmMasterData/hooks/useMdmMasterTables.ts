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
  MdmMasterStatus,
  MdmReviewAction,
  MdmTablePrototype,
  MdmTableResult,
} from '../../../interface/mdm.interface';
import {
  getMdmMasterTables,
  reviewMdmMasterTables,
} from '../../../rest/mdmAPI';
import {
  showErrorToast,
  showSuccessToast,
  showWarningToast,
} from '../../../utils/ToastUtils';
import { MDM_PAGE_SIZE } from '../../MdmGrading/MdmGrading.constants';

export interface MdmMasterFilters {
  prototype?: MdmTablePrototype;
  masterStatus?: MdmMasterStatus;
  theme?: string;
}

interface UseMdmMasterTablesOptions {
  initialFilters?: MdmMasterFilters;
  /** Keep only tables that carry or are referenced through a code column. */
  onlyCodeReferences?: boolean;
}

export const useMdmMasterTables = ({
  initialFilters = {},
  onlyCodeReferences = false,
}: UseMdmMasterTablesOptions = {}) => {
  const { t } = useTranslation();
  const [filters, setFilters] = useState<MdmMasterFilters>(initialFilters);
  const [allTables, setAllTables] = useState<MdmTableResult[]>([]);
  const [page, setPage] = useState(1);
  const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set());
  const [isLoading, setIsLoading] = useState(true);
  const [isReviewing, setIsReviewing] = useState(false);

  const { prototype, masterStatus } = filters;

  const fetchTables = useCallback(async () => {
    try {
      setIsLoading(true);
      const response = await getMdmMasterTables({ prototype, masterStatus });
      setAllTables(response.data);
    } catch (error) {
      showErrorToast(
        error as AxiosError,
        t('server.entity-fetch-error', { entity: t('label.table-plural') })
      );
    } finally {
      setIsLoading(false);
    }
  }, [prototype, masterStatus, t]);

  const filteredTables = useMemo(() => {
    const themeQuery = filters.theme?.trim().toLowerCase();

    return allTables.filter(
      (table) =>
        (!onlyCodeReferences || table.referencedBy > 0 || table.codeColumn) &&
        (!themeQuery || table.theme?.toLowerCase().includes(themeQuery))
    );
  }, [allTables, filters.theme, onlyCodeReferences]);

  const tables = useMemo(
    () =>
      filteredTables.slice((page - 1) * MDM_PAGE_SIZE, page * MDM_PAGE_SIZE),
    [filteredTables, page]
  );

  const updateFilters = useCallback((patch: Partial<MdmMasterFilters>) => {
    setFilters((previous) => ({ ...previous, ...patch }));
    setPage(1);
    setSelectedIds(new Set());
  }, []);

  const changePage = useCallback((nextPage: number) => {
    setPage(nextPage);
    setSelectedIds(new Set());
  }, []);

  const select = useCallback(
    (selection: Set<string> | 'all') =>
      setSelectedIds(
        selection === 'all'
          ? new Set(tables.map((table) => table.id))
          : selection
      ),
    [tables]
  );

  const review = useCallback(
    async (action: MdmReviewAction, theme?: string) => {
      if (selectedIds.size === 0) {
        return false;
      }
      try {
        setIsReviewing(true);
        const results = await reviewMdmMasterTables({
          ids: [...selectedIds],
          action,
          theme,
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
        await fetchTables();

        return failed.length === 0;
      } catch (error) {
        showErrorToast(error as AxiosError);

        return false;
      } finally {
        setIsReviewing(false);
      }
    },
    [selectedIds, fetchTables, t]
  );

  useEffect(() => {
    fetchTables();
  }, [fetchTables]);

  return {
    filters,
    updateFilters,
    tables,
    total: filteredTables.length,
    page,
    changePage,
    selectedIds,
    select,
    isLoading,
    isReviewing,
    review,
  };
};
