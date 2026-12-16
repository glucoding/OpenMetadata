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
  MdmColumnResult,
  MdmDecision,
  MdmDecisionListParams,
  MdmListResponse,
  MdmMasterTableListParams,
  MdmReviewRequest,
  MdmReviewResult,
  MdmRules,
  MdmSummary,
  MdmTableResult,
  MdmWritebackPreview,
  MdmWritebackResult,
} from '../interface/mdm.interface';
import APIClient from './index';

const BASE_URL = '/mdm';

// Backend returns MdmPage { data, total, limit, offset }, or a bare array.
const toListResponse = <T>(
  payload:
    | T[]
    | MdmListResponse<T>
    | { data?: T[]; total?: number; limit?: number; offset?: number }
): MdmListResponse<T> => {
  if (Array.isArray(payload)) {
    return { data: payload, paging: { total: payload.length } };
  }

  const data = payload.data ?? [];
  const total =
    'paging' in payload && payload.paging?.total != null
      ? payload.paging.total
      : 'total' in payload && typeof payload.total === 'number'
      ? payload.total
      : data.length;

  return { data, paging: { total } };
};

export const getMdmSummary = async (): Promise<MdmSummary> => {
  const response = await APIClient.get<MdmSummary>(
    `${BASE_URL}/grading/summary`
  );

  return response.data;
};

export const triggerMdmDiscover = async (): Promise<void> => {
  await APIClient.post(`${BASE_URL}/discover`);
};

export const getMdmDecisions = async (
  params?: MdmDecisionListParams
): Promise<MdmListResponse<MdmDecision>> => {
  const response = await APIClient.get<
    MdmDecision[] | MdmListResponse<MdmDecision>
  >(`${BASE_URL}/grading/decisions`, { params });

  return toListResponse(response.data);
};

export const getMdmDecisionColumns = async (
  decisionId: string
): Promise<MdmColumnResult[]> => {
  const response = await APIClient.get<
    MdmColumnResult[] | MdmListResponse<MdmColumnResult>
  >(`${BASE_URL}/grading/decisions/${decisionId}/columns`);

  return toListResponse(response.data).data;
};

export const reviewMdmDecisions = async (
  request: MdmReviewRequest
): Promise<MdmReviewResult[]> => {
  const response = await APIClient.post<MdmReviewResult[]>(
    `${BASE_URL}/grading/decisions/review`,
    request
  );

  return response.data;
};

export const getMdmGradingTables = async (
  params?: Pick<MdmMasterTableListParams, 'limit' | 'offset'>
): Promise<MdmListResponse<MdmTableResult>> => {
  // Table-level grading results live on the same master/tables endpoint.
  const response = await APIClient.get<
    MdmTableResult[] | MdmListResponse<MdmTableResult>
  >(`${BASE_URL}/master/tables`, { params });

  return toListResponse(response.data);
};

export const executeMdmWriteback = async <
  T extends MdmWritebackPreview | MdmWritebackResult
>(
  dryRun: boolean
): Promise<T> => {
  const response = await APIClient.post<T>(
    `${BASE_URL}/grading/writeback`,
    undefined,
    {
      params: { dryRun },
    }
  );

  return response.data;
};

export const getMdmMasterTables = async (
  params?: MdmMasterTableListParams
): Promise<MdmListResponse<MdmTableResult>> => {
  const response = await APIClient.get<
    MdmTableResult[] | MdmListResponse<MdmTableResult>
  >(`${BASE_URL}/master/tables`, { params });

  return toListResponse(response.data);
};

export const reviewMdmMasterTables = async (
  request: MdmReviewRequest
): Promise<MdmReviewResult[]> => {
  const response = await APIClient.post<MdmReviewResult[]>(
    `${BASE_URL}/master/tables/review`,
    request
  );

  return response.data;
};

export const getMdmRules = async (): Promise<MdmRules> => {
  const response = await APIClient.get<{
    rules?: MdmRules;
    matrixConfirmed?: boolean;
    updatedAt?: number;
    updatedBy?: string;
  } & MdmRules>(`${BASE_URL}/rules`);
  const payload = response.data;
  const nested = payload.rules;

  return {
    version: nested?.version ?? payload.version,
    elements: nested?.elements ?? payload.elements ?? [],
    matrix: nested?.matrix ?? payload.matrix,
    prototypes: nested?.prototypes ?? payload.prototypes,
    matrixConfirmed: payload.matrixConfirmed ?? nested?.matrixConfirmed,
  };
};

export const updateMdmMatrixConfirmed = async (
  matrixConfirmed: boolean
): Promise<void> => {
  await APIClient.put(`${BASE_URL}/rules/matrixConfirmed`, {
    confirmed: matrixConfirmed,
  });
};
