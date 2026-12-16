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
import { Card, Typography } from '@openmetadata/ui-core-components';
import { useTranslation } from 'react-i18next';
import { MdmSummary } from '../../../interface/mdm.interface';
import { formatDateTime } from '../../../utils/date-time/DateTimeUtils';

interface MdmRunHistoryTabProps {
  summary?: MdmSummary;
}

// Only the latest run is exposed through the summary; per-run records are not wired yet.
const MdmRunHistoryTab = ({ summary }: MdmRunHistoryTabProps) => {
  const { t } = useTranslation();
  const rows = [
    {
      label: t('label.last-run-at'),
      value: summary?.lastRunAt ? formatDateTime(summary.lastRunAt) : '-',
    },
    { label: t('label.rule-version'), value: summary?.ruleVersion ?? '-' },
  ];

  return (
    <Card
      className="tw:flex tw:flex-col tw:gap-3 tw:p-4"
      data-testid="mdm-run-history">
      <Typography className="tw:text-secondary" size="text-sm">
        {t('message.mdm-run-history-description')}
      </Typography>
      {rows.map((row) => (
        <div className="tw:flex tw:gap-4" key={row.label}>
          <Typography className="tw:w-40 tw:text-tertiary" size="text-sm">
            {row.label}
          </Typography>
          <Typography size="text-sm" weight="medium">
            {row.value}
          </Typography>
        </div>
      ))}
    </Card>
  );
};

export default MdmRunHistoryTab;
