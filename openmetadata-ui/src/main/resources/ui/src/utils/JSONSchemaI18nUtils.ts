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

import i18next from 'i18next';
import { kebabCase } from 'lodash';
import { t } from './i18next/LocalUtil';

const translateIfExists = (keys: string[], fallback: string): string => {
  for (const key of keys) {
    if (key && i18next.exists(key)) {
      return t(key);
    }
  }

  return fallback;
};

const translateFormString = (
  text: string,
  kind: 'title' | 'description',
  propertyKey?: string
): string => {
  if (!text || text === ' ') {
    return text;
  }

  const titleKebab = kebabCase(text);
  const propertyKebab = propertyKey ? kebabCase(propertyKey) : '';

  const keys = [
    propertyKebab ? `form.${kind}.${propertyKebab}` : '',
    `form.${kind}.${titleKebab}`,
    ...(kind === 'title'
      ? [propertyKebab ? `label.${propertyKebab}` : '', `label.${titleKebab}`]
      : []),
  ].filter(Boolean);

  return translateIfExists(keys, text);
};

export const localizeJsonSchema = <T>(schema: T, propertyKey?: string): T => {
  if (!schema || typeof schema !== 'object') {
    return schema;
  }

  if (Array.isArray(schema)) {
    return schema.map((item) => localizeJsonSchema(item)) as T;
  }

  const node = schema as Record<string, unknown>;
  const next: Record<string, unknown> = {};

  for (const [key, value] of Object.entries(node)) {
    if (key === 'title' && typeof value === 'string') {
      next[key] = translateFormString(value, 'title', propertyKey);
    } else if (key === 'description' && typeof value === 'string') {
      next[key] = translateFormString(value, 'description', propertyKey);
    } else if (key === 'enumNames' && Array.isArray(value)) {
      next[key] = value.map((item) =>
        typeof item === 'string' ? translateFormString(item, 'title') : item
      );
    } else if (key === 'properties' && value && typeof value === 'object') {
      next[key] = Object.fromEntries(
        Object.entries(value as Record<string, unknown>).map(
          ([propKey, propSchema]) => [
            propKey,
            localizeJsonSchema(propSchema, propKey),
          ]
        )
      );
    } else if (value && typeof value === 'object') {
      next[key] = localizeJsonSchema(value);
    } else {
      next[key] = value;
    }
  }

  return next as T;
};

const UI_TEXT_KEYS = new Set([
  'ui:title',
  'ui:placeholder',
  'ui:help',
  'ui:description',
]);

export const localizeUiSchema = <T>(uiSchema: T): T => {
  if (!uiSchema || typeof uiSchema !== 'object') {
    return uiSchema;
  }

  if (Array.isArray(uiSchema)) {
    return uiSchema.map((item) => localizeUiSchema(item)) as T;
  }

  const node = uiSchema as Record<string, unknown>;
  const next: Record<string, unknown> = {};

  for (const [key, value] of Object.entries(node)) {
    if (UI_TEXT_KEYS.has(key) && typeof value === 'string') {
      next[key] = translateFormString(value, 'title', key.replace('ui:', ''));
    } else if (value && typeof value === 'object') {
      next[key] = localizeUiSchema(value);
    } else {
      next[key] = value;
    }
  }

  return next as T;
};
