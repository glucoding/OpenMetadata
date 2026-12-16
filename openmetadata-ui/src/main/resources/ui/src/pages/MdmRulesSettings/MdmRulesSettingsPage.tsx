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
import { Card, Toggle, Typography } from '@openmetadata/ui-core-components';
import { useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import TitleBreadcrumb from '../../components/common/TitleBreadcrumb/TitleBreadcrumb.component';
import PageLayoutV1 from '../../components/PageLayoutV1/PageLayoutV1';
import { GlobalSettingsMenuCategory } from '../../constants/GlobalSettings.constants';
import { useAuth } from '../../hooks/authHooks';
import { getSettingPageEntityBreadCrumb } from '../../utils/GlobalSettingsUtils';
import MdmEmptyState from '../MdmGrading/components/MdmEmptyState';
import MdmMatrixConfirmModal from './components/MdmMatrixConfirmModal';
import {
  MdmElementsTable,
  MdmMatrixTable,
  MdmPrototypesTable,
} from './components/MdmRulesTables';
import { useMdmRules } from './hooks/useMdmRules';

const MdmRulesSettingsPage = () => {
  const { t } = useTranslation();
  const { isAdminUser } = useAuth();
  const { rules, isLoading, isSaving, setMatrixConfirmed } = useMdmRules();
  const [pendingConfirmed, setPendingConfirmed] = useState<boolean>();

  const breadcrumbs = useMemo(
    () =>
      getSettingPageEntityBreadCrumb(
        GlobalSettingsMenuCategory.GOVERNANCE,
        t('label.mdm-rules')
      ),
    [t]
  );

  const matrixConfirmed = Boolean(
    rules?.matrixConfirmed ?? rules?.matrix?.confirmed
  );

  const handleConfirm = async (confirmed: boolean) => {
    if (await setMatrixConfirmed(confirmed)) {
      setPendingConfirmed(undefined);
    }
  };

  const renderRules = () => {
    if (isLoading) {
      return (
        <Typography
          className="tw:py-8 tw:text-center tw:text-tertiary"
          size="text-sm">
          {t('label.loading')}
        </Typography>
      );
    }
    if (!rules) {
      return <MdmEmptyState />;
    }

    return (
      <>
        <MdmElementsTable elements={rules.elements ?? []} />
        <MdmMatrixTable matrix={rules.matrix} />
        <MdmPrototypesTable prototypes={rules.prototypes} />
      </>
    );
  };

  return (
    <PageLayoutV1 pageTitle={t('label.mdm-rules')}>
      <div className="tw:flex tw:w-full tw:min-w-0 tw:flex-col tw:gap-4">
        <TitleBreadcrumb titleLinks={breadcrumbs} />
        <Card className="tw:flex tw:items-center tw:justify-between tw:gap-4 tw:p-6">
          <div className="tw:flex tw:flex-col tw:gap-1">
            <Typography as="h4" className="tw:font-semibold">
              {t('label.mdm-rules')}
            </Typography>
            <Typography
              as="p"
              className="tw:text-xs tw:font-normal tw:text-secondary">
              {t('message.mdm-rules-readonly-description')}
            </Typography>
          </div>
          <Toggle
            data-testid="mdm-matrix-confirmed-toggle"
            isDisabled={!isAdminUser || !rules || isSaving}
            isSelected={matrixConfirmed}
            label={t('label.matrix-confirmed')}
            onChange={setPendingConfirmed}
          />
        </Card>
        {renderRules()}
      </div>
      <MdmMatrixConfirmModal
        isSubmitting={isSaving}
        targetConfirmed={pendingConfirmed}
        onCancel={() => setPendingConfirmed(undefined)}
        onConfirm={handleConfirm}
      />
    </PageLayoutV1>
  );
};

export default MdmRulesSettingsPage;
