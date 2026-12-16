/*
 *  Copyright 2021 Collate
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

package org.openmetadata.service.mdm.engine;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Element-set signature of a master-data theme. A table matches when it holds every element of
 * {@code all} and, if {@code any} is non-empty, at least one element of {@code any}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Fingerprint {
  private String theme;
  @Builder.Default private List<String> all = new ArrayList<>();
  @Builder.Default private List<String> any = new ArrayList<>();
}
