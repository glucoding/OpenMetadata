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

package org.openmetadata.service.mdm.model;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Configuration of the MDM discovery app; mirrors {@code mdmDiscoveryConfiguration.json}. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MdmDiscoveryConfiguration {
  public static final List<String> DEFAULT_SERVICES =
      List.of("wuliu_mysql", "gongyinglian_mysql", "oa");

  /** Database services to scan; the default business services when empty. */
  @Builder.Default private List<String> serviceFilter = new ArrayList<>();

  /** Run the engine and report counts without persisting anything. */
  private boolean dryRun;

  public List<String> effectiveServices() {
    return serviceFilter == null || serviceFilter.isEmpty() ? DEFAULT_SERVICES : serviceFilter;
  }
}
