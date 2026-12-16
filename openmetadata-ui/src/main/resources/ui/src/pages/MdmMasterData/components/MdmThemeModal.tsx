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
  Input,
  Modal,
  ModalOverlay,
  Typography,
} from '@openmetadata/ui-core-components';
import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';

interface MdmThemeModalProps {
  isOpen: boolean;
  isSubmitting: boolean;
  onClose: () => void;
  onSubmit: (theme: string) => void;
}

const MdmThemeModal = ({
  isOpen,
  isSubmitting,
  onClose,
  onSubmit,
}: MdmThemeModalProps) => {
  const { t } = useTranslation();
  const [theme, setTheme] = useState('');

  useEffect(() => {
    if (isOpen) {
      setTheme('');
    }
  }, [isOpen]);

  return (
    <ModalOverlay
      isDismissable={!isSubmitting}
      isOpen={isOpen}
      onOpenChange={(open) => !open && onClose()}>
      <Modal>
        <Dialog data-testid="mdm-theme-modal" width={480}>
          <Dialog.Header>
            <Typography
              as="h3"
              className="tw:text-md tw:font-semibold tw:text-primary">
              {t('label.change-theme')}
            </Typography>
          </Dialog.Header>
          <Dialog.Content>
            <Typography className="tw:text-secondary" size="text-sm">
              {t('message.mdm-theme-description')}
            </Typography>
            <Input
              data-testid="mdm-theme-input"
              label={t('label.theme')}
              value={theme}
              onChange={setTheme}
            />
          </Dialog.Content>
          <Dialog.Footer>
            <Button color="secondary" size="md" onClick={onClose}>
              {t('label.cancel')}
            </Button>
            <Button
              color="primary"
              data-testid="mdm-theme-submit"
              isDisabled={theme.trim().length === 0}
              isLoading={isSubmitting}
              size="md"
              onClick={() => onSubmit(theme.trim())}>
              {t('label.confirm')}
            </Button>
          </Dialog.Footer>
        </Dialog>
      </Modal>
    </ModalOverlay>
  );
};

export default MdmThemeModal;
