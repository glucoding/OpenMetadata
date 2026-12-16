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
  Button,
  Table,
  TableCard,
  Typography,
} from '@openmetadata/ui-core-components';
import { AxiosError } from 'axios';
import { useCallback, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  MdmWriteOp,
  MdmWritebackPreview,
  MdmWritebackResult,
} from '../../../interface/mdm.interface';
import { executeMdmWriteback } from '../../../rest/mdmAPI';
import {
  showErrorToast,
  showSuccessToast,
  showWarningToast,
} from '../../../utils/ToastUtils';
import MdmEmptyState from './MdmEmptyState';

interface MdmWritebackTabProps {
  matrixConfirmed: boolean;
  onWritten: () => void;
}

const MdmWritebackTab = ({
  matrixConfirmed,
  onWritten,
}: MdmWritebackTabProps) => {
  const { t } = useTranslation();
  const [preview, setPreview] = useState<MdmWritebackPreview>();
  const [result, setResult] = useState<MdmWritebackResult>();
  const [isPreviewing, setIsPreviewing] = useState(false);
  const [isExecuting, setIsExecuting] = useState(false);

  const operations = useMemo(
    () =>
      (preview?.operations ?? []).map((operation, index) => ({
        ...operation,
        id: String(index),
      })),
    [preview]
  );

  const handlePreview = useCallback(async () => {
    try {
      setIsPreviewing(true);
      setResult(undefined);
      setPreview(await executeMdmWriteback<MdmWritebackPreview>(true));
    } catch (error) {
      showErrorToast(error as AxiosError);
    } finally {
      setIsPreviewing(false);
    }
  }, []);

  const handleExecute = useCallback(async () => {
    try {
      setIsExecuting(true);
      const response = await executeMdmWriteback<MdmWritebackResult>(false);
      setResult(response);
      setPreview(undefined);
      const message = t('message.mdm-writeback-result', {
        written: response.written,
        skipped: response.skippedManual,
        failed: response.failed,
      });
      if (response.failed > 0) {
        showWarningToast(message);
      } else {
        showSuccessToast(message);
      }
      onWritten();
    } catch (error) {
      showErrorToast(error as AxiosError);
    } finally {
      setIsExecuting(false);
    }
  }, [onWritten, t]);

  return (
    <div
      className="tw:flex tw:flex-col tw:gap-4"
      data-testid="mdm-writeback-tab">
      <div className="tw:flex tw:flex-wrap tw:items-center tw:justify-between tw:gap-3">
        <Typography className="tw:text-secondary" size="text-sm">
          {t('message.mdm-writeback-description')}
        </Typography>
        <div className="tw:flex tw:gap-2">
          <Button
            color="secondary"
            data-testid="mdm-writeback-preview"
            isLoading={isPreviewing}
            size="sm"
            onClick={handlePreview}>
            {t('label.preview-writeback')}
          </Button>
          <Button
            color="primary"
            data-testid="mdm-writeback-execute"
            isDisabled={!preview || preview.toWrite === 0 || !matrixConfirmed}
            isLoading={isExecuting}
            size="sm"
            onClick={handleExecute}>
            {t('label.execute-writeback')}
          </Button>
        </div>
      </div>

      {result && (
        <Typography data-testid="mdm-writeback-result" size="text-sm">
          {t('message.mdm-writeback-result', {
            written: result.written,
            skipped: result.skippedManual,
            failed: result.failed,
          })}
        </Typography>
      )}

      {preview && (
        <>
          <Typography
            data-testid="mdm-writeback-summary"
            size="text-sm"
            weight="medium">
            {t('message.mdm-writeback-preview-summary', {
              toWrite: preview.toWrite,
              skipped: preview.skippedManual,
            })}
          </Typography>
          {preview.operations.length === 0 ? (
            <MdmEmptyState />
          ) : (
            <TableCard.Root size="sm">
              <Table
                aria-label={t('label.writeback')}
                data-testid="mdm-writeback-table">
                <Table.Header>
                  <Table.Head
                    isRowHeader
                    id="target"
                    label={t('label.target')}
                  />
                  <Table.Head id="tag" label={t('label.tag')} />
                  <Table.Head id="source" label={t('label.source')} />
                  <Table.Head id="state" label={t('label.state')} />
                  <Table.Head id="reason" label={t('label.reason')} />
                  <Table.Head id="skipped" label={t('label.skipped')} />
                </Table.Header>
                <Table.Body items={operations}>
                  {(op: MdmWriteOp & { id: string }) => (
                    <Table.Row id={op.id} key={op.id}>
                      <Table.Cell>{op.target}</Table.Cell>
                      <Table.Cell>{op.tag}</Table.Cell>
                      <Table.Cell>{op.source ?? '-'}</Table.Cell>
                      <Table.Cell>{op.state ?? '-'}</Table.Cell>
                      <Table.Cell>{op.reason ?? '-'}</Table.Cell>
                      <Table.Cell>{op.skipped || '-'}</Table.Cell>
                    </Table.Row>
                  )}
                </Table.Body>
              </Table>
            </TableCard.Root>
          )}
        </>
      )}
    </div>
  );
};

export default MdmWritebackTab;
