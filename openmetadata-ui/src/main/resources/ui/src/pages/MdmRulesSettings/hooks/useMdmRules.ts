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
import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { MdmRules } from '../../../interface/mdm.interface';
import { getMdmRules, updateMdmMatrixConfirmed } from '../../../rest/mdmAPI';
import { showErrorToast, showSuccessToast } from '../../../utils/ToastUtils';

export const useMdmRules = (enabled = true) => {
  const { t } = useTranslation();
  const [rules, setRules] = useState<MdmRules>();
  const [isLoading, setIsLoading] = useState(enabled);
  const [isSaving, setIsSaving] = useState(false);
  const hasRequested = useRef(false);

  const fetchRules = useCallback(async () => {
    try {
      setIsLoading(true);
      setRules(await getMdmRules());
    } catch (error) {
      showErrorToast(
        error as AxiosError,
        t('server.entity-fetch-error', { entity: t('label.mdm-rules') })
      );
    } finally {
      setIsLoading(false);
    }
  }, [t]);

  const setMatrixConfirmed = useCallback(
    async (confirmed: boolean) => {
      try {
        setIsSaving(true);
        await updateMdmMatrixConfirmed(confirmed);
        showSuccessToast(
          t('server.update-entity-success', { entity: t('label.matrix') })
        );
        await fetchRules();

        return true;
      } catch (error) {
        showErrorToast(
          error as AxiosError,
          t('server.update-entity-error', { entity: t('label.matrix') })
        );

        return false;
      } finally {
        setIsSaving(false);
      }
    },
    [fetchRules, t]
  );

  useEffect(() => {
    if (enabled && !hasRequested.current) {
      hasRequested.current = true;
      fetchRules();
    }
  }, [enabled, fetchRules]);

  return {
    rules,
    isLoading,
    isSaving,
    setMatrixConfirmed,
    refresh: fetchRules,
  };
};
