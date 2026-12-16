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
import { EmptyPlaceholder } from '@openmetadata/ui-core-components';
import { useTranslation } from 'react-i18next';

interface MdmEmptyStateProps {
  title?: string;
  description?: string;
  'data-testid'?: string;
}

// EmptyPlaceholder is absolutely positioned, so it needs a relative host.
const MdmEmptyState = ({
  title,
  description,
  'data-testid': dataTestId,
}: MdmEmptyStateProps) => {
  const { t } = useTranslation();

  return (
    <div className="tw:relative tw:h-64 tw:w-full" data-testid={dataTestId}>
      <EmptyPlaceholder
        description={description ?? t('message.no-data-available')}
        title={title ?? t('label.no-data-found')}
      />
    </div>
  );
};

export default MdmEmptyState;
