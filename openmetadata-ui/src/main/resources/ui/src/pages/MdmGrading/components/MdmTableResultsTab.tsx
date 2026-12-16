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
import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { MdmTableResult } from '../../../interface/mdm.interface';
import { getMdmGradingTables } from '../../../rest/mdmAPI';
import { showErrorToast } from '../../../utils/ToastUtils';
import MdmTableResultsTable from './MdmTableResultsTable';

const MdmTableResultsTab = () => {
  const { t } = useTranslation();
  const [tables, setTables] = useState<MdmTableResult[]>([]);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    let isCancelled = false;
    getMdmGradingTables()
      .then((response) => !isCancelled && setTables(response.data))
      .catch((error: AxiosError) =>
        showErrorToast(
          error,
          t('server.entity-fetch-error', {
            entity: t('label.table-level-result-plural'),
          })
        )
      )
      .finally(() => !isCancelled && setIsLoading(false));

    return () => {
      isCancelled = true;
    };
  }, [t]);

  return (
    <MdmTableResultsTable
      ariaLabel={t('label.table-level-result-plural')}
      data-testid="mdm-table-results"
      isLoading={isLoading}
      tables={tables}
    />
  );
};

export default MdmTableResultsTab;
