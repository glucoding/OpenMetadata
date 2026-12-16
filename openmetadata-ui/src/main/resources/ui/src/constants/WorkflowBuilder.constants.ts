/*
 *  Copyright 2025 Collate.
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

import { kebabCase } from 'lodash';
import { StatusType } from '../components/common/StatusBadge/StatusBadge.interface';
import { Event } from '../generated/api/governance/createWorkflowDefinition';
import { NodeSubType } from '../generated/governance/workflows/elements/nodeSubType';
import { NodeType } from '../generated/governance/workflows/elements/nodeType';
import { Type } from '../generated/governance/workflows/workflowDefinition';
import { WorkflowStatus } from '../generated/governance/workflows/workflowInstance';
import i18next from 'i18next';
import { t } from '../utils/i18next/LocalUtil';
import { WORKFLOW_DATA_ASSETS_LIST } from '../utils/WorkflowsUtils';

export const getWorkflowNodeLabel = (label: string): string => {
  const kebab = kebabCase(label);
  const workflowKey = `label.workflow-node-${kebab}`;

  if (i18next.exists(workflowKey)) {
    return t(workflowKey);
  }

  if (i18next.exists(`label.${kebab}`)) {
    return t(`label.${kebab}`);
  }

  return label;
};

export enum ConditionValue {
  TRUE = 'TRUE',
  FALSE = 'FALSE',
  APPROVE = 'approve',
  REJECT = 'reject',
}

export enum SchedularOptions {
  SCHEDULE = 'Scheduled',
  ON_DEMAND = 'OnDemand',
}

export enum WorkflowType {
  EVENT_BASED = 'Event Based',
  PERIODIC_BATCH = 'Periodic Batch',
}

export enum ScheduleConfig {
  SCHEDULE_TYPE = 'scheduleType',
  CRON_EXPRESSION = 'cronExpression',
}

export const CONNECTION_MODAL_RULES = {
  ALWAYS_SHOW_SOURCES: [
    NodeSubType.CheckEntityAttributesTask,
    NodeSubType.CheckChangeDescriptionTask,
    NodeSubType.UserApprovalTask,
    NodeSubType.DataCompletenessTask,
  ],
  NEVER_SHOW_SOURCES: [
    NodeSubType.SetEntityAttributeTask,
    NodeSubType.RollbackEntityTask,
  ],
} as const;

export const NODE_TYPE_MAPPINGS = {
  [NodeSubType.CheckEntityAttributesTask]: {
    type: NodeType.AutomatedTask,
    label: 'Check Condition',
    displayLabel: 'Check',
  },
  [NodeSubType.CheckChangeDescriptionTask]: {
    type: NodeType.AutomatedTask,
    label: 'Detect Field Change',
    displayLabel: 'Detect Field Change',
  },
  [NodeSubType.SetEntityAttributeTask]: {
    type: NodeType.AutomatedTask,
    label: 'Set Action',
    displayLabel: 'Action',
  },
  [NodeSubType.UserApprovalTask]: {
    type: NodeType.UserTask,
    label: 'Request Approval',
    displayLabel: 'User Approval',
  },
  [NodeSubType.DataCompletenessTask]: {
    type: NodeType.AutomatedTask,
    label: 'Data Completeness',
    displayLabel: 'Data Completeness',
  },
  [NodeSubType.RollbackEntityTask]: {
    type: NodeType.AutomatedTask,
    label: 'Revert Changes',
    displayLabel: 'Revert Changes',
  },
  [NodeSubType.PolicyAgentTask]: {
    type: NodeType.AutomatedTask,
    label: 'Policy Enforcement',
    displayLabel: 'Policy Enforcement',
  },
  [NodeSubType.SinkTask]: {
    type: NodeType.AutomatedTask,
    category: 'sink',
    label: 'Git Sink',
    displayLabel: 'Git Sink',
  },
  [NodeSubType.StartEvent]: {
    type: NodeType.StartEvent,
    label: 'Start',
    displayLabel: 'Start',
  },
  [NodeSubType.EndEvent]: {
    type: NodeType.EndEvent,
    label: 'End',
    displayLabel: 'End',
  },
} as const;

export const DEFAULT_QUALITY_BANDS = [
  { name: 'Gold', minimumScore: 90 },
  { name: 'Silver', minimumScore: 75 },
  { name: 'Bronze', minimumScore: 50 },
  { name: 'No Plate', minimumScore: 0 },
] as const;

export const ALL_DATA_ASSETS_OPTION_VALUE = '__ALL_DATA_ASSETS__';

export const AVAILABLE_OPTIONS = {
  DATA_ASSETS: WORKFLOW_DATA_ASSETS_LIST,
  get TRIGGER_TYPES() {
    return [
      { value: Type.PeriodicBatchEntity, label: t('label.schedule') },
      { value: Type.EventBasedEntity, label: t('label.event') },
    ];
  },
  EVENT_TYPES: [Event.Created, Event.Updated],
  get CONDITION_VALUES() {
    return [
      { value: ConditionValue.TRUE, label: t('label.true') },
      { value: ConditionValue.FALSE, label: t('label.false') },
    ];
  },
  get APPROVAL_CONDITION_VALUES() {
    return [
      { value: ConditionValue.APPROVE, label: t('label.approve') },
      { value: ConditionValue.REJECT, label: t('label.reject') },
    ];
  },
  FIELD_NAMES: ['dataAssets', 'eventType', 'excludeFields'],
};

export enum FieldOptions {
  TAGS = 'tags',
  DESCRIPTION = 'description',
  DISPLAY_NAME = 'displayName',
  NAME = 'name',
  GLOSSARY_TERMS = 'glossaryTerms',
  TIER = 'tier',
  STATUS = 'status',
  CERTIFICATION = 'certification',
}

export const getFieldOptionsDropdown = () => [
  { label: t('label.tag-plural'), value: FieldOptions.TAGS },
  { label: t('label.description'), value: FieldOptions.DESCRIPTION },
  { label: t('label.display-name'), value: FieldOptions.DISPLAY_NAME },
  { label: t('label.glossary-term-plural'), value: FieldOptions.GLOSSARY_TERMS },
  { label: t('label.tier'), value: FieldOptions.TIER },
  { label: t('label.status'), value: FieldOptions.STATUS },
  { label: t('label.certification'), value: FieldOptions.CERTIFICATION },
];

export const getStatusMapping = (
  t: (key: string) => string
): Record<
  | WorkflowStatus.Finished
  | WorkflowStatus.Running
  | WorkflowStatus.Failure
  | WorkflowStatus.Exception,
  { statusType: StatusType; displayLabel: string }
> => ({
  [WorkflowStatus.Finished]: {
    statusType: StatusType.Success,
    displayLabel: t('label.status-success'),
  },
  [WorkflowStatus.Running]: {
    statusType: StatusType.Running,
    displayLabel: t('label.status-running'),
  },
  [WorkflowStatus.Failure]: {
    statusType: StatusType.Failure,
    displayLabel: t('label.status-failed'),
  },
  [WorkflowStatus.Exception]: {
    statusType: StatusType.Failure,
    displayLabel: t('label.status-failed'),
  },
});

export type WorkflowBuilderTab = 'workflow-builder' | 'execution-history';

export const tabTestIds: Record<WorkflowBuilderTab, string> = {
  'execution-history': 'workflow-execution-history',
  'workflow-builder': 'workflow-builder-tab',
};

export const getWorkflowBuilderTabs = (
  t: (key: string) => string
): Array<{
  id: WorkflowBuilderTab;
  label: string;
  value: WorkflowBuilderTab;
}> => [
  {
    id: 'workflow-builder',
    label: t('label.workflow-builder-tab'),
    value: 'workflow-builder',
  },
  {
    id: 'execution-history',
    label: t('label.execution-history-tab'),
    value: 'execution-history',
  },
];
