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
  Divider,
  Select,
  SelectItemType,
  SlideoutMenu,
  TextArea,
  Typography,
} from '@openmetadata/ui-core-components';
import { Key, useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useMdmRules } from '../../MdmRulesSettings/hooks/useMdmRules';
import { MdmReviewExtras } from '../hooks/useMdmGrading';
import { MDM_LEVELS } from '../MdmGrading.constants';

interface MdmOverrideDrawerProps {
  isOpen: boolean;
  isSubmitting: boolean;
  selectedCount: number;
  onClose: () => void;
  onSubmit: (extras: MdmReviewExtras) => void;
}

const MdmOverrideDrawer = ({
  isOpen,
  isSubmitting,
  selectedCount,
  onClose,
  onSubmit,
}: MdmOverrideDrawerProps) => {
  const { t } = useTranslation();
  const { rules } = useMdmRules(isOpen);
  const [elementId, setElementId] = useState<string>();
  const [level, setLevel] = useState<string>();
  const [reason, setReason] = useState('');

  useEffect(() => {
    if (isOpen) {
      setElementId(undefined);
      setLevel(undefined);
      setReason('');
    }
  }, [isOpen]);

  const elementOptions = useMemo<SelectItemType[]>(
    () =>
      (rules?.elements ?? []).map((element) => ({
        id: element.id,
        label: element.name,
        supportingText: element.id,
      })),
    [rules]
  );
  const levelOptions = useMemo<SelectItemType[]>(
    () => MDM_LEVELS.map((item) => ({ id: item, label: item })),
    []
  );

  const isValid = Boolean(elementId || level) && reason.trim().length > 0;

  return (
    <SlideoutMenu
      data-testid="mdm-override-drawer"
      dialogClassName="tw:overflow-hidden!"
      isOpen={isOpen}
      width={460}
      onOpenChange={(open) => !open && onClose()}>
      {() => (
        <>
          <SlideoutMenu.Header onClose={onClose}>
            <Typography as="h4">{t('label.override')}</Typography>
          </SlideoutMenu.Header>
          <Divider orientation="horizontal" />
          <SlideoutMenu.Content className="tw:flex-1 tw:min-h-0">
            <div className="tw:flex tw:flex-col tw:gap-6">
              <Typography className="tw:text-secondary" size="text-sm">
                {t('message.mdm-override-description')}
              </Typography>
              <Typography className="tw:text-tertiary" size="text-xs">
                {t('message.mdm-selected-count', { count: selectedCount })}
              </Typography>
              <Select
                data-testid="mdm-override-element"
                items={elementOptions}
                label={t('label.final-element')}
                placeholder={t('label.select-field', {
                  field: t('label.element'),
                })}
                value={elementId ?? null}
                onChange={(key: Key | null) =>
                  setElementId(key ? String(key) : undefined)
                }>
                {(item) => <Select.Item {...item} />}
              </Select>
              <Select
                data-testid="mdm-override-level"
                items={levelOptions}
                label={t('label.final-level')}
                placeholder={t('label.select-field', {
                  field: t('label.level'),
                })}
                value={level ?? null}
                onChange={(key: Key | null) =>
                  setLevel(key ? String(key) : undefined)
                }>
                {(item) => <Select.Item {...item} />}
              </Select>
              <TextArea
                data-testid="mdm-override-reason"
                label={t('label.reason')}
                rows={3}
                value={reason}
                onChange={setReason}
              />
            </div>
          </SlideoutMenu.Content>
          <SlideoutMenu.Footer>
            <div className="tw:flex tw:w-full tw:justify-end tw:gap-2">
              <Button color="secondary" size="sm" onClick={onClose}>
                {t('label.cancel')}
              </Button>
              <Button
                color="primary"
                data-testid="mdm-override-submit"
                isDisabled={!isValid}
                isLoading={isSubmitting}
                size="sm"
                onClick={() =>
                  onSubmit({
                    finalElementId: elementId,
                    finalLevel: level,
                    reason: reason.trim(),
                  })
                }>
                {t('label.override')}
              </Button>
            </div>
          </SlideoutMenu.Footer>
        </>
      )}
    </SlideoutMenu>
  );
};

export default MdmOverrideDrawer;
