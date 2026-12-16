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
import { Select, SelectItemType } from '@openmetadata/ui-core-components';
import { Key, useMemo } from 'react';
import { useTranslation } from 'react-i18next';
import { MDM_ALL_OPTION } from '../MdmGrading.constants';

interface MdmFilterSelectProps {
  label: string;
  options: SelectItemType[];
  value?: string;
  onChange: (value?: string) => void;
  'data-testid'?: string;
}

/** Single-select filter with a leading "All" entry that maps to `undefined`. */
const MdmFilterSelect = ({
  label,
  options,
  value,
  onChange,
  'data-testid': dataTestId,
}: MdmFilterSelectProps) => {
  const { t } = useTranslation();
  const items = useMemo(
    () => [{ id: MDM_ALL_OPTION, label: t('label.all') }, ...options],
    [options, t]
  );

  return (
    <div className="tw:w-48">
      <Select
        data-testid={dataTestId}
        items={items}
        label={label}
        size="sm"
        value={value ?? MDM_ALL_OPTION}
        onChange={(key: Key | null) =>
          onChange(!key || key === MDM_ALL_OPTION ? undefined : String(key))
        }>
        {(item) => <Select.Item {...item} />}
      </Select>
    </div>
  );
};

export default MdmFilterSelect;
