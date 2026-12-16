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
  Table,
  TableCard,
  Typography,
} from '@openmetadata/ui-core-components';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import { EntityType } from '../../../enums/entity.enum';
import { MdmTableResult } from '../../../interface/mdm.interface';
import { getEntityDetailsPath } from '../../../utils/RouterUtils';
import {
  MDM_MASTER_STATUS_COLOR,
  MDM_MASTER_STATUS_LABEL_KEY,
} from '../MdmGrading.constants';
import MdmEmptyState from './MdmEmptyState';

interface MdmTableResultsTableProps {
  tables: MdmTableResult[];
  isLoading: boolean;
  ariaLabel: string;
  /** When provided the table becomes multi-selectable. */
  selectedIds?: Set<string>;
  onSelectionChange?: (selection: Set<string> | 'all') => void;
  'data-testid'?: string;
}

const MdmTableResultsTable = ({
  tables,
  isLoading,
  ariaLabel,
  selectedIds,
  onSelectionChange,
  'data-testid': dataTestId,
}: MdmTableResultsTableProps) => {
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

  if (tables.length === 0) {
    return <MdmEmptyState data-testid={`${dataTestId}-empty`} />;
  }

  const isSelectable = Boolean(selectedIds && onSelectionChange);

  return (
    <TableCard.Root size="sm">
      <Table
        aria-label={ariaLabel}
        data-testid={dataTestId}
        selectedKeys={selectedIds}
        selectionMode={isSelectable ? 'multiple' : 'none'}
        onSelectionChange={(keys) =>
          onSelectionChange?.(keys === 'all' ? 'all' : (keys as Set<string>))
        }>
        <Table.Header>
          <Table.Head isRowHeader id="table" label={t('label.table')} />
          <Table.Head id="service" label={t('label.service')} />
          <Table.Head id="prototype" label={t('label.prototype')} />
          <Table.Head id="theme" label={t('label.theme')} />
          <Table.Head id="elements" label={t('label.element-plural')} />
          <Table.Head id="referencedBy" label={t('label.referenced-by')} />
          <Table.Head id="tableLevel" label={t('label.table-level')} />
          <Table.Head id="codeColumn" label={t('label.code-column')} />
          <Table.Head id="status" label={t('label.master-status')} />
        </Table.Header>
        <Table.Body items={tables}>
          {(table: MdmTableResult) => (
            <Table.Row id={table.id} key={table.id}>
              <Table.Cell>
                <Link
                  className="tw:text-brand-secondary"
                  to={getEntityDetailsPath(EntityType.TABLE, table.tableFqn)}>
                  {table.tableFqn}
                </Link>
              </Table.Cell>
              <Table.Cell>{table.serviceName ?? '-'}</Table.Cell>
              <Table.Cell>
                {table.prototype
                  ? t(`label.mdm-prototype-${table.prototype}`)
                  : '-'}
              </Table.Cell>
              <Table.Cell>{table.theme ?? '-'}</Table.Cell>
              <Table.Cell>
                <Typography
                  className="tw:max-w-64"
                  ellipsis={{ tooltip: table.elements.join(', ') }}
                  size="text-sm">
                  {table.elements.join(', ') || '-'}
                </Typography>
              </Table.Cell>
              <Table.Cell>{table.referencedBy}</Table.Cell>
              <Table.Cell>{table.tableLevel ?? '-'}</Table.Cell>
              <Table.Cell>{table.codeColumn ?? '-'}</Table.Cell>
              <Table.Cell>
                <Badge
                  color={MDM_MASTER_STATUS_COLOR[table.masterStatus]}
                  type="color">
                  {t(MDM_MASTER_STATUS_LABEL_KEY[table.masterStatus])}
                </Badge>
              </Table.Cell>
            </Table.Row>
          )}
        </Table.Body>
      </Table>
    </TableCard.Root>
  );
};

export default MdmTableResultsTable;
