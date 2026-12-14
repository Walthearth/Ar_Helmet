// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 POST /CentralizedMaintenanceGuidelines/addCentralizedMaintenanceGuidelines */
export async function addCentralizedMaintenanceGuidelines(
  body: API.Examine,
  options?: { [key: string]: any }
) {
  return request<API.Result>(
    '/CentralizedMaintenanceGuidelines/addCentralizedMaintenanceGuidelines',
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      data: body,
      ...(options || {}),
    }
  )
}

/** 此处后端没有提供注释 DELETE /CentralizedMaintenanceGuidelines/deleteCentralizedMaintenanceGuidelines */
export async function deleteCentralizedMaintenanceGuidelines(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteCentralizedMaintenanceGuidelinesParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>(
    '/CentralizedMaintenanceGuidelines/deleteCentralizedMaintenanceGuidelines',
    {
      method: 'DELETE',
      params: {
        ...params,
      },
      ...(options || {}),
    }
  )
}

/** 删除集中检修指导书图片 PUT /CentralizedMaintenanceGuidelines/deleteGuidelinesPhoto */
export async function deleteGuidelinesPhoto1(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteGuidelinesPhoto1Params,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/CentralizedMaintenanceGuidelines/deleteGuidelinesPhoto', {
    method: 'PUT',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /CentralizedMaintenanceGuidelines/getCentralizedMaintenanceGuidelines */
export async function getCentralizedMaintenanceGuidelines(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getCentralizedMaintenanceGuidelinesParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>(
    '/CentralizedMaintenanceGuidelines/getCentralizedMaintenanceGuidelines',
    {
      method: 'GET',
      params: {
        ...params,
      },
      ...(options || {}),
    }
  )
}

/** 此处后端没有提供注释 GET /CentralizedMaintenanceGuidelines/listDailyInspectionJudgment */
export async function listCentralizedMaintenanceGuidelines(options?: { [key: string]: any }) {
  return request<API.Result>('/CentralizedMaintenanceGuidelines/listDailyInspectionJudgment', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 PUT /CentralizedMaintenanceGuidelines/updateCentralizedMaintenanceGuidelines */
export async function updateCentralizedMaintenanceGuidelines(
  body: API.Examine,
  options?: { [key: string]: any }
) {
  return request<API.Result>(
    '/CentralizedMaintenanceGuidelines/updateCentralizedMaintenanceGuidelines',
    {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
      },
      data: body,
      ...(options || {}),
    }
  )
}
