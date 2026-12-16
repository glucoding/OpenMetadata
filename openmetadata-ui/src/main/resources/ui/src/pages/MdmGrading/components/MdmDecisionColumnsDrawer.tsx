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
  Divider,
  SlideoutMenu,
  Table,
  Typography,
} from '@openmetadata/ui-core-components';
import { AxiosError } from 'axios';
import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import { EntityType } from '../../../enums/entity.enum';
import { MdmColumnResult, MdmDecision } from '../../../interface/mdm.interface';
import { getMdmDecisionColumns } from '../../../rest/mdmAPI';
import { getEntityDetailsPath } from '../../../utils/RouterUtils';
import { showErrorToast } from '../../../utils/ToastUtils';
import { MDM_WRITEBACK_STATUS_COLOR } from '../MdmGrading.constants';
import MdmEmptyState from './MdmEmptyState';

interface MdmDecisionColumnsDrawerProps {
  decision?: MdmDecision;
  onClose: () => void;
}

const MdmDecisionColumnsDrawer = ({
  decision,
  onClose,
}: MdmDecisionColumnsDrawerProps) => {
  const { t } = useTranslation();
  const [columns, setColumns] = useState<MdmColumnResult[]>([]);
  const [isLoading, setIsLoading] = useState(false);

  useEffect(() => {
    if (!decision) {
      return;
    }
    let isCancelled = false;
    setColumns([]);
    setIsLoading(true);
    getMdmDecisionColumns(decision.id)
      .then((result) => !isCancelled && setColumns(result))
      .catch((error: AxiosError) =>
        showErrorToast(
          error,
          t('server.entity-fetch-error', { entity: t('label.column-plural') })
        )
      )
      .finally(() => !isCancelled && setIsLoading(false));

    return () => {
      isCancelled = true;
    };
  }, [decision, t]);

  const renderBody = () => {
    if (isLoading) {
      return (
        <Typography className="tw:text-tertiary" size="text-sm">
          {t('label.loading')}
        </Typography>
      );
    }
    if (columns.length === 0) {
      return <MdmEmptyState description={t('message.mdm-no-columns')} />;
    }

    return (
      <Table aria-label={t('label.column-plural')} size="sm">
        <Table.Header>
          <Table.Head isRowHeader id="table" label={t('label.table')} />
          <Table.Head id="column" label={t('label.column')} />
          <Table.Head id="level" label={t('label.level')} />
          <Table.Head id="writeback" label={t('label.writeback')} />
        </Table.Header>
        <Table.Body items={columns}>
          {(column: MdmColumnResult) => (
            <Table.Row id={column.id} key={column.id}>
              <Table.Cell>
                <Link
                  className="tw:text-brand-secondary"
                  data-testid={`mdm-table-link-${column.id}`}
                  to={getEntityDetailsPath(EntityType.TABLE, column.tableFqn)}>
                  {column.tableFqn}
                </Link>
              </Table.Cell>
              <Table.Cell>{column.columnName}</Table.Cell>
              <Table.Cell>{column.level ?? '-'}</Table.Cell>
              <Table.Cell>
                <Badge
                  color={MDM_WRITEBACK_STATUS_COLOR[column.writebackStatus]}
                  type="color">
                  {column.writebackStatus}
                </Badge>
              </Table.Cell>
            </Table.Row>
          )}
        </Table.Body>
      </Table>
    );
  };

  return (
    <SlideoutMenu
      data-testid="mdm-columns-drawer"
      isOpen={Boolean(decision)}
      width={720}
      onOpenChange={(open) => !open && onClose()}>
      {() => (
        <>
          <SlideoutMenu.Header onClose={onClose}>
            <Typography as="h4">
              {`${decision?.columnName ?? ''} · ${t('label.column-plural')}`}
            </Typography>
          </SlideoutMenu.Header>
          <Divider orientation="horizontal" />
          <SlideoutMenu.Content className="tw:flex-1 tw:min-h-0">
            {renderBody()}
          </SlideoutMenu.Content>
        </>
      )}
    </SlideoutMenu>
  );
};

export default MdmDecisionColumnsDrawer;
