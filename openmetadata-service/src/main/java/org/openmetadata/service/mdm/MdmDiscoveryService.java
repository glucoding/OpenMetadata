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

package org.openmetadata.service.mdm;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.openmetadata.service.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.openmetadata.service.jdbi3.MdmRepository;
import org.openmetadata.service.mdm.engine.Pipeline;
import org.openmetadata.service.mdm.engine.RuleSet;
import org.openmetadata.service.mdm.engine.RulesLoader;
import org.openmetadata.service.mdm.model.MdmDiscoveryConfiguration;
import org.openmetadata.service.mdm.model.MdmDiscoveryStats;
import org.openmetadata.service.mdm.model.RunResult;
import org.openmetadata.service.mdm.model.TableSnapshot;

/** One discovery run: load the catalog, run the engine, store the suggestions. */
public class MdmDiscoveryService {
  private static final Logger LOG = LoggerFactory.getLogger(MdmDiscoveryService.class);
  /** A run reads and rewrites every result row, so two concurrent runs would clobber each other. */
  private static final AtomicBoolean RUNNING = new AtomicBoolean(false);

  private final MdmRepository repository;
  private final MdmCatalogLoader catalogLoader;

  public MdmDiscoveryService() {
    this(new MdmRepository(), new MdmCatalogLoader());
  }

  public MdmDiscoveryService(MdmRepository repository, MdmCatalogLoader catalogLoader) {
    this.repository = repository;
    this.catalogLoader = catalogLoader;
  }

  public MdmDiscoveryStats discover(MdmDiscoveryConfiguration configuration) {
    if (!RUNNING.compareAndSet(false, true)) {
      throw BadRequestException.of("主数据发现任务正在运行，请稍后再试");
    }
    try {
      List<String> services = configuration.effectiveServices();
      RuleSet rules = RulesLoader.load();
      Map<String, String> reviewedByName = repository.approvedElementByName();
      List<TableSnapshot> tables = catalogLoader.load(services);
      LOG.info("MDM discovery: {} tables loaded from {}", tables.size(), services);
      RunResult run = Pipeline.run(tables, rules, reviewedByName);
      MdmDiscoveryStats stats =
          repository.applyRun(run, tables, services, rules, !configuration.isDryRun());
      LOG.info(
          "MDM discovery finished: tables={}, columns={}, decisions={}, pending={}, dryRun={}",
          stats.getTables(),
          stats.getColumns(),
          stats.getDecisions(),
          stats.getPending(),
          stats.isDryRun());
      return stats;
    } finally {
      RUNNING.set(false);
    }
  }
}
