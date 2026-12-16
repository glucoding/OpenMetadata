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

import { localizeJsonSchema, localizeUiSchema } from './JSONSchemaI18nUtils';

describe('JSONSchemaI18nUtils', () => {
  it('keeps original titles when no matching translation exists', () => {
    const schema = {
      title: 'Unlikely Unique Schema Title Xyz',
      properties: {
        username: {
          title: 'Unlikely Unique Field Title Xyz',
          description: 'Unlikely unique description xyz',
        },
      },
    };

    expect(localizeJsonSchema(schema)).toEqual(schema);
  });

  it('does not rewrite hidden ui titles', () => {
    const uiSchema = {
      authenticationConfiguration: { 'ui:title': ' ' },
    };

    expect(localizeUiSchema(uiSchema)).toEqual(uiSchema);
  });
});
