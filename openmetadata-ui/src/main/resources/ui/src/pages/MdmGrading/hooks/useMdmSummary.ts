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
import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { MdmSummary } from '../../../interface/mdm.interface';
import { getMdmSummary, triggerMdmDiscover } from '../../../rest/mdmAPI';
import { showErrorToast, showSuccessToast } from '../../../utils/ToastUtils';

export const useMdmSummary = () => {
  const { t } = useTranslation();
  const [summary, setSummary] = useState<MdmSummary>();
  const [isLoading, setIsLoading] = useState(true);
  const [isDiscovering, setIsDiscovering] = useState(false);

  const fetchSummary = useCallback(async () => {
    try {
      setIsLoading(true);
      setSummary(await getMdmSummary());
    } catch (error) {
      showErrorToast(
        error as AxiosError,
        t('server.entity-fetch-error', { entity: t('label.summary') })
      );
    } finally {
      setIsLoading(false);
    }
  }, [t]);

  const discover = useCallback(async () => {
    try {
      setIsDiscovering(true);
      await triggerMdmDiscover();
      showSuccessToast(t('message.mdm-discover-started'));
      await fetchSummary();
    } catch (error) {
      showErrorToast(error as AxiosError);
    } finally {
      setIsDiscovering(false);
    }
  }, [fetchSummary, t]);

  useEffect(() => {
    fetchSummary();
  }, [fetchSummary]);

  return { summary, isLoading, isDiscovering, fetchSummary, discover };
};
