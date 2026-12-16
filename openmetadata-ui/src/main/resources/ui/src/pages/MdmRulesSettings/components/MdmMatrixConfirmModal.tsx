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
  Dialog,
  Modal,
  ModalOverlay,
  Typography,
} from '@openmetadata/ui-core-components';
import { useTranslation } from 'react-i18next';

interface MdmMatrixConfirmModalProps {
  /** Target value of the toggle; `undefined` keeps the modal closed. */
  targetConfirmed?: boolean;
  isSubmitting: boolean;
  onCancel: () => void;
  onConfirm: (confirmed: boolean) => void;
}

const MdmMatrixConfirmModal = ({
  targetConfirmed,
  isSubmitting,
  onCancel,
  onConfirm,
}: MdmMatrixConfirmModalProps) => {
  const { t } = useTranslation();
  const isOpen = targetConfirmed !== undefined;

  return (
    <ModalOverlay
      isDismissable={!isSubmitting}
      isOpen={isOpen}
      onOpenChange={(open) => !open && onCancel()}>
      <Modal>
        <Dialog data-testid="mdm-matrix-confirm-modal" width={520}>
          <Dialog.Header>
            <Typography
              as="h3"
              className="tw:text-md tw:font-semibold tw:text-primary">
              {t('label.mdm-confirm-matrix')}
            </Typography>
          </Dialog.Header>
          <Dialog.Content>
            <Typography className="tw:text-secondary" size="text-sm">
              {targetConfirmed
                ? t('message.mdm-confirm-matrix-description')
                : t('message.mdm-revoke-matrix-description')}
            </Typography>
          </Dialog.Content>
          <Dialog.Footer>
            <Button color="secondary" size="md" onClick={onCancel}>
              {t('label.cancel')}
            </Button>
            <Button
              color={targetConfirmed ? 'primary' : 'primary-destructive'}
              data-testid="mdm-matrix-confirm-submit"
              isLoading={isSubmitting}
              size="md"
              onClick={() => onConfirm(Boolean(targetConfirmed))}>
              {targetConfirmed
                ? t('label.confirm')
                : t('label.mdm-revoke-matrix')}
            </Button>
          </Dialog.Footer>
        </Dialog>
      </Modal>
    </ModalOverlay>
  );
};

export default MdmMatrixConfirmModal;
