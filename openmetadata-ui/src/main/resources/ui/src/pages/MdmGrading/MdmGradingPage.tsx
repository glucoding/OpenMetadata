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
import { Button, Tabs } from '@openmetadata/ui-core-components';
import { RefreshCcw01 } from '@untitledui/icons';
import { Key, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import MdmLedgerTab from './components/MdmLedgerTab';
import MdmPageShell from './components/MdmPageShell';
import MdmRunHistoryTab from './components/MdmRunHistoryTab';
import MdmSummaryCards from './components/MdmSummaryCards';
import MdmTableResultsTab from './components/MdmTableResultsTab';
import MdmWritebackTab from './components/MdmWritebackTab';
import { useMdmSummary } from './hooks/useMdmSummary';
import { MdmGradingTab } from './MdmGrading.constants';

const MdmGradingPage = () => {
  const { t } = useTranslation();
  const { summary, isDiscovering, fetchSummary, discover } = useMdmSummary();
  const [activeTab, setActiveTab] = useState<string>(MdmGradingTab.LEDGER);

  const tabs = useMemo(
    () => [
      { id: MdmGradingTab.LEDGER, label: t('label.ledger') },
      {
        id: MdmGradingTab.TABLES,
        label: t('label.table-level-result-plural'),
      },
      { id: MdmGradingTab.WRITEBACK, label: t('label.writeback') },
      { id: MdmGradingTab.RUNS, label: t('label.run-history') },
    ],
    [t]
  );

  return (
    <MdmPageShell
      actions={
        <Button
          color="primary"
          data-testid="mdm-rediscover"
          iconLeading={RefreshCcw01}
          isLoading={isDiscovering}
          size="sm"
          onClick={discover}>
          {t('label.rediscover')}
        </Button>
      }
      subtitle={t('message.mdm-grading-subtitle')}
      title={t('label.classification-grading')}>
      <MdmSummaryCards summary={summary} />
      <Tabs
        selectedKey={activeTab}
        onSelectionChange={(key: Key) => setActiveTab(String(key))}>
        <Tabs.List items={tabs} type="underline" />
        <Tabs.Panel className="tw:pt-4" id={MdmGradingTab.LEDGER}>
          <MdmLedgerTab onReviewed={fetchSummary} />
        </Tabs.Panel>
        <Tabs.Panel className="tw:pt-4" id={MdmGradingTab.TABLES}>
          <MdmTableResultsTab />
        </Tabs.Panel>
        <Tabs.Panel className="tw:pt-4" id={MdmGradingTab.WRITEBACK}>
          <MdmWritebackTab
            matrixConfirmed={Boolean(summary?.matrixConfirmed)}
            onWritten={fetchSummary}
          />
        </Tabs.Panel>
        <Tabs.Panel className="tw:pt-4" id={MdmGradingTab.RUNS}>
          <MdmRunHistoryTab summary={summary} />
        </Tabs.Panel>
      </Tabs>
    </MdmPageShell>
  );
};

export default MdmGradingPage;
