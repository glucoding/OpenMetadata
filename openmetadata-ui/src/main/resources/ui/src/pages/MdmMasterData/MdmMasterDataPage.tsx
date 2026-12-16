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
import { Tabs } from '@openmetadata/ui-core-components';
import { Key, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import MdmEmptyState from '../MdmGrading/components/MdmEmptyState';
import MdmPageShell from '../MdmGrading/components/MdmPageShell';
import MdmMasterTablesTab, {
  MdmMasterTablesVariant,
} from './components/MdmMasterTablesTab';

enum MdmMasterTab {
  CANDIDATES = 'candidates',
  CODES = 'codes',
  PROTOTYPES = 'prototypes',
  SAME_PRODUCT = 'same-product',
}

const MdmMasterDataPage = () => {
  const { t } = useTranslation();
  const [activeTab, setActiveTab] = useState<string>(MdmMasterTab.CANDIDATES);

  const tabs = useMemo(
    () => [
      {
        id: MdmMasterTab.CANDIDATES,
        label: t('label.master-data-candidate-plural'),
      },
      { id: MdmMasterTab.CODES, label: t('label.code-reference-plural') },
      {
        id: MdmMasterTab.PROTOTYPES,
        label: t('label.table-prototype-plural'),
      },
      {
        id: MdmMasterTab.SAME_PRODUCT,
        label: t('label.same-product-database-plural'),
      },
    ],
    [t]
  );

  return (
    <MdmPageShell
      subtitle={t('message.mdm-master-data-subtitle')}
      title={t('label.master-data-discovery')}>
      <Tabs
        selectedKey={activeTab}
        onSelectionChange={(key: Key) => setActiveTab(String(key))}>
        <Tabs.List items={tabs} type="underline" />
        <Tabs.Panel className="tw:pt-4" id={MdmMasterTab.CANDIDATES}>
          <MdmMasterTablesTab variant={MdmMasterTablesVariant.CANDIDATES} />
        </Tabs.Panel>
        <Tabs.Panel className="tw:pt-4" id={MdmMasterTab.CODES}>
          <MdmMasterTablesTab variant={MdmMasterTablesVariant.CODES} />
        </Tabs.Panel>
        <Tabs.Panel className="tw:pt-4" id={MdmMasterTab.PROTOTYPES}>
          <MdmMasterTablesTab variant={MdmMasterTablesVariant.PROTOTYPES} />
        </Tabs.Panel>
        <Tabs.Panel className="tw:pt-4" id={MdmMasterTab.SAME_PRODUCT}>
          <MdmEmptyState
            data-testid="mdm-same-product-empty"
            description={t('message.mdm-no-product-pairs')}
          />
        </Tabs.Panel>
      </Tabs>
    </MdmPageShell>
  );
};

export default MdmMasterDataPage;
