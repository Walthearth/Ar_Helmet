// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 POST /FaultDiagnosisInstruction/addInstruction */
export async function addInstruction(body: API.Instruction, options?: { [key: string]: any }) {
  return request<API.Result>('/FaultDiagnosisInstruction/addInstruction', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 DELETE /FaultDiagnosisInstruction/deleteInstruction */
export async function deleteInstruction(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteInstructionParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/FaultDiagnosisInstruction/deleteInstruction', {
    method: 'DELETE',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /FaultDiagnosisInstruction/getAllInstruction */
export async function getAllInstruction(options?: { [key: string]: any }) {
  return request<API.Result>('/FaultDiagnosisInstruction/getAllInstruction', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /FaultDiagnosisInstruction/getInstructionById */
export async function getInstructionById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getInstructionByIdParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/FaultDiagnosisInstruction/getInstructionById', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 PUT /FaultDiagnosisInstruction/updateInstruction */
export async function updateInstruction(body: API.Instruction, options?: { [key: string]: any }) {
  return request<API.Result>('/FaultDiagnosisInstruction/updateInstruction', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
