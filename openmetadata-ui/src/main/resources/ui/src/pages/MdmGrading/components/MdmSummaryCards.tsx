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
import { Alert, Card, Typography } from '@openmetadata/ui-core-components';
import { useTranslation } from 'react-i18next';
import { MdmSummary } from '../../../interface/mdm.interface';
import { formatDateTime } from '../../../utils/date-time/DateTimeUtils';

interface MdmSummaryCardsProps {
  summary?: MdmSummary;
}

const MdmSummaryCards = ({ summary }: MdmSummaryCardsProps) => {
  const { t } = useTranslation();

  const cards = [
    {
      key: 'pending',
      label: t('label.pending-review'),
      value: summary?.pending,
    },
    { key: 'approved', label: t('label.approved'), value: summary?.approved },
    {
      key: 'exceptions',
      label: t('label.exception-plural'),
      value: summary?.exceptions,
    },
    {
      key: 'important',
      label: t('label.important-candidate-plural'),
      value: summary?.importantCandidates,
    },
  ];

  return (
    <div className="tw:flex tw:flex-col tw:gap-3" data-testid="mdm-summary">
      {summary && !summary.matrixConfirmed && (
        <Alert
          data-testid="mdm-matrix-draft-alert"
          title={t('label.matrix-draft-warning')}
          variant="warning">
          {t('message.mdm-matrix-draft-description')}
        </Alert>
      )}
      <div className="tw:grid tw:grid-cols-2 tw:gap-4 tw:lg:grid-cols-4">
        {cards.map((card) => (
          <Card
            className="tw:flex tw:flex-col tw:gap-1 tw:p-4"
            data-testid={`mdm-summary-${card.key}`}
            key={card.key}>
            <Typography className="tw:text-tertiary" size="text-sm">
              {card.label}
            </Typography>
            <Typography as="span" size="display-xs" weight="semibold">
              {card.value ?? '-'}
            </Typography>
          </Card>
        ))}
      </div>
      <Typography
        className="tw:text-tertiary"
        data-testid="mdm-run-meta"
        size="text-xs">
        {`${t('label.rule-version')}: ${summary?.ruleVersion ?? '-'} · ${t(
          'label.last-run-at'
        )}: ${summary?.lastRunAt ? formatDateTime(summary.lastRunAt) : '-'}`}
      </Typography>
    </div>
  );
};

export default MdmSummaryCards;
