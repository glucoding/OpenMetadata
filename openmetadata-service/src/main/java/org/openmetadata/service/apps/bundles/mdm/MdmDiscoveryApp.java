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

package org.openmetadata.service.apps.bundles.mdm;

import static org.openmetadata.service.apps.scheduler.OmAppJobListener.APP_RUN_STATS;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.openmetadata.schema.entity.app.App;
import org.openmetadata.schema.entity.app.AppRunRecord;
import org.openmetadata.schema.entity.app.FailureContext;
import org.openmetadata.schema.system.EntityStats;
import org.openmetadata.schema.system.IndexingError;
import org.openmetadata.schema.system.Stats;
import org.openmetadata.schema.system.StepStats;
import org.openmetadata.schema.utils.JsonUtils;
import org.openmetadata.service.apps.AbstractNativeApplication;
import org.openmetadata.service.jdbi3.CollectionDAO;
import org.openmetadata.service.mdm.MdmDiscoveryService;
import org.openmetadata.service.mdm.model.MdmDiscoveryConfiguration;
import org.openmetadata.service.mdm.model.MdmDiscoveryStats;
import org.openmetadata.service.search.SearchRepository;
import org.quartz.JobExecutionContext;

/**
 * Scheduled MDM discovery. It only stores suggestions; nothing reaches the catalog until a
 * reviewer approves a decision and triggers write-back.
 */
public class MdmDiscoveryApp extends AbstractNativeApplication {
  private static final Logger LOG = LoggerFactory.getLogger(MdmDiscoveryApp.class);
  private MdmDiscoveryConfiguration configuration = new MdmDiscoveryConfiguration();
  private JobExecutionContext jobExecutionContext;
  private final Stats stats = new Stats();

  public MdmDiscoveryApp(CollectionDAO collectionDAO, SearchRepository searchRepository) {
    super(collectionDAO, searchRepository);
  }

  @Override
  public void init(App app) {
    super.init(app);
    MdmDiscoveryConfiguration parsed =
        JsonUtils.convertValue(app.getAppConfiguration(), MdmDiscoveryConfiguration.class);
    this.configuration = parsed != null ? parsed : new MdmDiscoveryConfiguration();
  }

  @Override
  public void startApp(JobExecutionContext jobExecutionContext) {
    this.jobExecutionContext = jobExecutionContext;
    IndexingError failure = null;
    AppRunRecord.Status status = AppRunRecord.Status.COMPLETED;
    try {
      jobExecutionContext.getJobDetail().getJobDataMap().put(APP_RUN_STATS, stats);
      MdmDiscoveryStats result = new MdmDiscoveryService().discover(configuration);
      recordStats(result);
    } catch (Exception ex) {
      LOG.error("MDM discovery job failed.", ex);
      status = AppRunRecord.Status.FAILED;
      failure =
          new IndexingError()
              .withErrorSource(IndexingError.ErrorSource.JOB)
              .withMessage(ex.getMessage())
              .withStackTrace(ExceptionUtils.getStackTrace(ex));
    }
    updateRecord(status, failure);
  }

  private void recordStats(MdmDiscoveryStats result) {
    stats.setJobStats(
        new StepStats()
            .withTotalRecords(result.getColumns())
            .withSuccessRecords(result.getColumns())
            .withFailedRecords(0));
    EntityStats entityStats = new EntityStats();
    entityStats.withAdditionalProperty("tables", counter(result.getTables()));
    entityStats.withAdditionalProperty("columns", counter(result.getColumns()));
    entityStats.withAdditionalProperty("decisions", counter(result.getDecisions()));
    entityStats.withAdditionalProperty("pending", counter(result.getPending()));
    stats.setEntityStats(entityStats);
  }

  private static StepStats counter(int value) {
    return new StepStats().withTotalRecords(value).withSuccessRecords(value).withFailedRecords(0);
  }

  private void updateRecord(AppRunRecord.Status status, IndexingError failure) {
    AppRunRecord appRecord = getJobRecord(jobExecutionContext);
    appRecord.setStatus(status);
    if (failure != null) {
      appRecord.setFailureContext(new FailureContext().withFailure(failure));
    }
    pushAppStatusUpdates(jobExecutionContext, appRecord, true);
  }
}
