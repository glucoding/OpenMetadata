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
  Card,
  Table,
  TableCard,
  Typography,
} from '@openmetadata/ui-core-components';
import { ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import {
  MdmElementRule,
  MdmMatrix,
  MdmPrototypeRules,
} from '../../../interface/mdm.interface';

const Section = ({
  title,
  testId,
  children,
}: {
  title: string;
  testId: string;
  children: ReactNode;
}) => (
  <Card className="tw:flex tw:flex-col tw:gap-3 tw:p-4" data-testid={testId}>
    <Typography as="h5" weight="semibold">
      {title}
    </Typography>
    {children}
  </Card>
);

const joinOrDash = (values?: string[]) => values?.join(', ') || '-';

export const MdmElementsTable = ({
  elements,
}: {
  elements: MdmElementRule[];
}) => {
  const { t } = useTranslation();

  return (
    <Section testId="mdm-rules-elements" title={t('label.element-plural')}>
      <TableCard.Root size="sm">
        <Table aria-label={t('label.element-plural')}>
          <Table.Header>
            <Table.Head isRowHeader id="id" label="ID" />
            <Table.Head id="name" label={t('label.name')} />
            <Table.Head id="category" label={t('label.category')} />
            <Table.Head id="level" label={t('label.level')} />
            <Table.Head id="pii" label="PII" />
            <Table.Head id="theme" label={t('label.theme')} />
            <Table.Head id="keywords" label={t('label.keyword-plural')} />
          </Table.Header>
          <Table.Body items={elements}>
            {(element: MdmElementRule) => (
              <Table.Row id={element.id} key={element.id}>
                <Table.Cell>{element.id}</Table.Cell>
                <Table.Cell>{element.name}</Table.Cell>
                <Table.Cell>{element.category ?? '-'}</Table.Cell>
                <Table.Cell>{element.default_level ?? '-'}</Table.Cell>
                <Table.Cell>{element.pii ?? '-'}</Table.Cell>
                <Table.Cell>{element.theme ?? '-'}</Table.Cell>
                <Table.Cell>{joinOrDash(element.comment_keywords)}</Table.Cell>
              </Table.Row>
            )}
          </Table.Body>
        </Table>
      </TableCard.Root>
    </Section>
  );
};

export const MdmMatrixTable = ({ matrix }: { matrix?: MdmMatrix }) => {
  const { t } = useTranslation();

  return (
    <Section testId="mdm-rules-matrix" title={t('label.matrix')}>
      <Typography className="tw:text-tertiary" size="text-sm">
        {`${t('label.version')}: ${matrix?.version ?? '-'} · ${t(
          'label.sensitive-floor'
        )}: ${matrix?.sensitive_floor ?? '-'}`}
      </Typography>
      <TableCard.Root size="sm">
        <Table aria-label={t('label.matrix')}>
          <Table.Header>
            <Table.Head isRowHeader id="id" label="ID" />
            <Table.Head id="elements" label={t('label.element-plural')} />
            <Table.Head id="level" label={t('label.level')} />
          </Table.Header>
          <Table.Body items={matrix?.combos ?? []}>
            {(combo) => (
              <Table.Row id={combo.id} key={combo.id}>
                <Table.Cell>{combo.id}</Table.Cell>
                <Table.Cell>{joinOrDash(combo.elements)}</Table.Cell>
                <Table.Cell>{combo.level}</Table.Cell>
              </Table.Row>
            )}
          </Table.Body>
        </Table>
      </TableCard.Root>
    </Section>
  );
};

export const MdmPrototypesTable = ({
  prototypes,
}: {
  prototypes?: MdmPrototypeRules;
}) => {
  const { t } = useTranslation();
  const patternRows = [
    ['technical_contains', prototypes?.technical_contains],
    ['log_suffixes', prototypes?.log_suffixes],
    ['config_contains', prototypes?.config_contains],
    ['config_suffixes', prototypes?.config_suffixes],
    ['detail_suffixes', prototypes?.detail_suffixes],
    ['document_prefixes', prototypes?.document_prefixes],
    ['entity_prefixes', prototypes?.entity_prefixes],
  ] as const;
  const fingerprints = (prototypes?.fingerprints ?? []).map((item) => ({
    ...item,
    id: item.theme,
  }));

  return (
    <Section testId="mdm-rules-prototypes" title={t('label.prototype-plural')}>
      <Typography className="tw:text-tertiary" size="text-sm">
        {`${t('label.version')}: ${prototypes?.version ?? '-'} · ${t(
          'label.similarity-threshold'
        )}: ${prototypes?.similarity_threshold ?? '-'}`}
      </Typography>
      <TableCard.Root size="sm">
        <Table aria-label={t('label.prototype-plural')}>
          <Table.Header>
            <Table.Head isRowHeader id="rule" label={t('label.rule')} />
            <Table.Head id="values" label={t('label.value-plural')} />
          </Table.Header>
          <Table.Body
            items={patternRows.map(([key, values]) => ({ id: key, values }))}>
            {(row) => (
              <Table.Row id={row.id} key={row.id}>
                <Table.Cell>{row.id}</Table.Cell>
                <Table.Cell>{joinOrDash(row.values)}</Table.Cell>
              </Table.Row>
            )}
          </Table.Body>
        </Table>
      </TableCard.Root>
      <TableCard.Root size="sm">
        <Table aria-label={t('label.fingerprint-plural')}>
          <Table.Header>
            <Table.Head isRowHeader id="theme" label={t('label.theme')} />
            <Table.Head id="all" label={t('label.mdm-fingerprint-all')} />
            <Table.Head id="any" label={t('label.mdm-fingerprint-any')} />
          </Table.Header>
          <Table.Body items={fingerprints}>
            {(fingerprint) => (
              <Table.Row id={fingerprint.id} key={fingerprint.id}>
                <Table.Cell>{fingerprint.theme}</Table.Cell>
                <Table.Cell>{joinOrDash(fingerprint.all)}</Table.Cell>
                <Table.Cell>{joinOrDash(fingerprint.any)}</Table.Cell>
              </Table.Row>
            )}
          </Table.Body>
        </Table>
      </TableCard.Root>
    </Section>
  );
};
