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

package org.openmetadata.service.resources.mdm;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.openmetadata.service.jdbi3.MdmRepository;
import org.openmetadata.service.mdm.MdmCatalogLoader;
import org.openmetadata.service.mdm.MdmDiscoveryService;
import org.openmetadata.service.mdm.model.MdmColumnResult;
import org.openmetadata.service.mdm.model.MdmDecision;
import org.openmetadata.service.mdm.model.MdmDiscoveryConfiguration;
import org.openmetadata.service.mdm.model.MdmDiscoveryStats;
import org.openmetadata.service.mdm.model.MdmPage;
import org.openmetadata.service.mdm.model.MdmReviewRequest;
import org.openmetadata.service.mdm.model.MdmReviewResult;
import org.openmetadata.service.mdm.model.MdmRulesView;
import org.openmetadata.service.mdm.model.MdmSummary;
import org.openmetadata.service.mdm.model.MdmTableResult;
import org.openmetadata.service.resources.Collection;
import org.openmetadata.service.security.Authorizer;
import org.openmetadata.service.security.SecurityUtil;

/** Review and write-back API for MDM data grading and master-data discovery. Admin only. */
@Path("/v1/mdm")
@Tag(name = "MDM", description = "APIs for data grading and master-data discovery.")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Collection(name = "mdm")
public class MdmResource {
  private final Authorizer authorizer;
  private final MdmRepository repository;

  public record MatrixConfirmedRequest(boolean confirmed) {}

  public MdmResource(Authorizer authorizer) {
    this.authorizer = authorizer;
    this.repository = new MdmRepository();
  }

  @GET
  @Path("/grading/summary")
  @Operation(operationId = "getMdmGradingSummary", summary = "Get MDM grading summary")
  public MdmSummary getSummary(@Context SecurityContext securityContext) {
    authorizer.authorizeAdmin(securityContext);
    return repository.getSummary();
  }

  @GET
  @Path("/grading/decisions")
  @Operation(operationId = "listMdmDecisions", summary = "List grading decisions")
  public MdmPage<MdmDecision> listDecisions(
      @Context SecurityContext securityContext,
      @QueryParam("status") String status,
      @QueryParam("level") String level,
      @QueryParam("evidence") String evidence,
      @QueryParam("conflict") Boolean conflict,
      @QueryParam("q") String query,
      @DefaultValue("50") @QueryParam("limit") int limit,
      @DefaultValue("0") @QueryParam("offset") int offset) {
    authorizer.authorizeAdmin(securityContext);
    return repository.listDecisions(status, level, evidence, conflict, query, limit, offset);
  }

  @GET
  @Path("/grading/decisions/{id}/columns")
  @Operation(operationId = "listMdmDecisionColumns", summary = "List the columns of a decision")
  public List<MdmColumnResult> listDecisionColumns(
      @Context SecurityContext securityContext, @PathParam("id") UUID id) {
    authorizer.authorizeAdmin(securityContext);
    try {
      return repository.listDecisionColumns(id);
    } catch (NoSuchElementException e) {
      throw new NotFoundException(e.getMessage());
    }
  }

  @POST
  @Path("/grading/decisions/review")
  @Operation(operationId = "reviewMdmDecisions", summary = "Approve, reject or override decisions")
  public List<MdmReviewResult> reviewDecisions(
      @Context SecurityContext securityContext, MdmReviewRequest request) {
    authorizer.authorizeAdmin(securityContext);
    return repository.reviewDecisions(request, SecurityUtil.getUserName(securityContext));
  }

  @POST
  @Path("/grading/writeback")
  @Operation(
      operationId = "writebackMdmGrading",
      summary = "Preview or write approved levels and categories to the catalog")
  public Object writeback(
      @Context SecurityContext securityContext,
      @DefaultValue("true") @QueryParam("dryRun") boolean dryRun) {
    authorizer.authorizeAdmin(securityContext);
    if (dryRun) {
      return repository.previewWriteback();
    }
    return repository.executeWriteback(SecurityUtil.getUserName(securityContext));
  }

  @GET
  @Path("/master/tables")
  @Operation(operationId = "listMdmMasterTables", summary = "List master-data table results")
  public MdmPage<MdmTableResult> listTables(
      @Context SecurityContext securityContext,
      @QueryParam("prototype") String prototype,
      @QueryParam("theme") String theme,
      @QueryParam("masterStatus") String masterStatus,
      @QueryParam("service") String service,
      @DefaultValue("50") @QueryParam("limit") int limit,
      @DefaultValue("0") @QueryParam("offset") int offset) {
    authorizer.authorizeAdmin(securityContext);
    return repository.listTables(prototype, theme, masterStatus, service, limit, offset);
  }

  @POST
  @Path("/master/tables/review")
  @Operation(operationId = "reviewMdmTables", summary = "Approve, reject or override master tables")
  public List<MdmReviewResult> reviewTables(
      @Context SecurityContext securityContext, MdmReviewRequest request) {
    authorizer.authorizeAdmin(securityContext);
    return repository.reviewTables(request, SecurityUtil.getUserName(securityContext));
  }

  @POST
  @Path("/master/tables/writeback")
  @Operation(
      operationId = "writebackMdmMasterTables",
      summary = "Preview or write approved master-data themes to the catalog")
  public Object writebackMaster(
      @Context SecurityContext securityContext,
      @DefaultValue("true") @QueryParam("dryRun") boolean dryRun) {
    authorizer.authorizeAdmin(securityContext);
    if (dryRun) {
      return repository.previewMasterWriteback();
    }
    return repository.executeMasterWriteback(SecurityUtil.getUserName(securityContext));
  }

  @GET
  @Path("/rules")
  @Operation(operationId = "getMdmRules", summary = "Get the MDM rules and matrix state")
  public MdmRulesView getRules(@Context SecurityContext securityContext) {
    authorizer.authorizeAdmin(securityContext);
    return repository.getRules();
  }

  @PUT
  @Path("/rules/matrixConfirmed")
  @Operation(operationId = "setMdmMatrixConfirmed", summary = "Confirm or unconfirm the matrix")
  public MdmRulesView setMatrixConfirmed(
      @Context SecurityContext securityContext, MatrixConfirmedRequest request) {
    authorizer.authorizeAdmin(securityContext);
    return repository.setMatrixConfirmed(
        request != null && request.confirmed(), SecurityUtil.getUserName(securityContext));
  }

  @POST
  @Path("/discover")
  @Operation(
      operationId = "runMdmDiscovery",
      summary = "Run discovery now, synchronously; large catalogs can take minutes")
  public MdmDiscoveryStats discover(
      @Context SecurityContext securityContext, MdmDiscoveryConfiguration configuration) {
    authorizer.authorizeAdmin(securityContext);
    MdmDiscoveryConfiguration effective =
        configuration != null ? configuration : new MdmDiscoveryConfiguration();
    return new MdmDiscoveryService(repository, new MdmCatalogLoader()).discover(effective);
  }
}
