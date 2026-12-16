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
import {
  Badge,
  Button,
  Table,
  TableCard,
  Typography,
} from '@openmetadata/ui-core-components';
import { useTranslation } from 'react-i18next';
import { MdmDecision } from '../../../interface/mdm.interface';
import {
  MDM_EVIDENCE_LABEL_KEY,
  MDM_STATUS_COLOR,
  MDM_STATUS_LABEL_KEY,
} from '../MdmGrading.constants';
import MdmEmptyState from './MdmEmptyState';

interface MdmLedgerTableProps {
  decisions: MdmDecision[];
  selectedIds: Set<string>;
  isLoading: boolean;
  onSelectionChange: (selection: Set<string> | 'all') => void;
  onOpenDecision: (decision: MdmDecision) => void;
}

const MdmLedgerTable = ({
  decisions,
  selectedIds,
  isLoading,
  onSelectionChange,
  onOpenDecision,
}: MdmLedgerTableProps) => {
  const { t } = useTranslation();

  if (isLoading) {
    return (
      <Typography
        className="tw:py-8 tw:text-center tw:text-tertiary"
        size="text-sm">
        {t('label.loading')}
      </Typography>
    );
  }

  if (decisions.length === 0) {
    return <MdmEmptyState data-testid="mdm-ledger-empty" />;
  }

  return (
    <TableCard.Root size="sm">
      <Table
        aria-label={t('label.ledger')}
        data-testid="mdm-ledger-table"
        selectedKeys={selectedIds}
        selectionMode="multiple"
        onSelectionChange={(keys) =>
          onSelectionChange(keys === 'all' ? 'all' : (keys as Set<string>))
        }>
        <Table.Header>
          <Table.Head
            isRowHeader
            id="columnName"
            label={t('label.column-name')}
          />
          <Table.Head id="comment" label={t('label.comment')} />
          <Table.Head
            id="suggestedElementName"
            label={t('label.suggested-element')}
          />
          <Table.Head id="category" label={t('label.category')} />
          <Table.Head id="suggestedLevel" label={t('label.suggested-level')} />
          <Table.Head id="evidence" label={t('label.evidence')} />
          <Table.Head id="columnCount" label={t('label.column-count')} />
          <Table.Head id="services" label={t('label.service-plural')} />
          <Table.Head id="status" label={t('label.status')} />
        </Table.Header>
        <Table.Body items={decisions}>
          {(decision: MdmDecision) => (
            <Table.Row id={decision.id} key={decision.id}>
              <Table.Cell>
                <Button
                  color="link-color"
                  data-testid={`mdm-open-${decision.id}`}
                  size="sm"
                  onClick={() => onOpenDecision(decision)}>
                  {decision.columnName}
                </Button>
              </Table.Cell>
              <Table.Cell>
                <Typography
                  className="tw:max-w-64"
                  ellipsis={{ tooltip: decision.comment }}
                  size="text-sm">
                  {decision.comment || '-'}
                </Typography>
              </Table.Cell>
              <Table.Cell>{decision.suggestedElementName ?? '-'}</Table.Cell>
              <Table.Cell>{decision.category ?? '-'}</Table.Cell>
              <Table.Cell>
                {decision.finalLevel &&
                decision.finalLevel !== decision.suggestedLevel
                  ? `${decision.suggestedLevel ?? '-'} → ${decision.finalLevel}`
                  : decision.suggestedLevel ?? '-'}
              </Table.Cell>
              <Table.Cell>
                {decision.evidence
                  ? t(MDM_EVIDENCE_LABEL_KEY[decision.evidence])
                  : '-'}
              </Table.Cell>
              <Table.Cell>{decision.columnCount}</Table.Cell>
              <Table.Cell>{decision.services.join(', ') || '-'}</Table.Cell>
              <Table.Cell>
                <Badge color={MDM_STATUS_COLOR[decision.status]} type="color">
                  {t(MDM_STATUS_LABEL_KEY[decision.status])}
                </Badge>
              </Table.Cell>
            </Table.Row>
          )}
        </Table.Body>
      </Table>
    </TableCard.Root>
  );
};

export default MdmLedgerTable;
