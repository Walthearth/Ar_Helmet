// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 POST /DailyInspectionJudgment/addDailyInspectionJudgment */
export async function addDailyInspectionJudgment(
  body: API.Inspection,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/DailyInspectionJudgment/addDailyInspectionJudgment', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 DELETE /DailyInspectionJudgment/deleteDailyInspectionJudgment */
export async function deleteDailyInspectionJudgment(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteDailyInspectionJudgmentParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/DailyInspectionJudgment/deleteDailyInspectionJudgment', {
    method: 'DELETE',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 删除日常巡检指导书图片 PUT /DailyInspectionJudgment/deleteJudgmentPhoto */
export async function deleteGuidelinesPhoto(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteGuidelinesPhotoParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/DailyInspectionJudgment/deleteJudgmentPhoto', {
    method: 'PUT',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /DailyInspectionJudgment/getDailyInspectionJudgment */
export async function getDailyInspectionJudgment(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getDailyInspectionJudgmentParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/DailyInspectionJudgment/getDailyInspectionJudgment', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /DailyInspectionJudgment/listDailyInspectionJudgment */
export async function listDailyInspectionJudgment(options?: { [key: string]: any }) {
  return request<API.Result>('/DailyInspectionJudgment/listDailyInspectionJudgment', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 PUT /DailyInspectionJudgment/updateDailyInspectionJudgment */
export async function updateDailyInspectionJudgment(
  body: API.Inspection,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/DailyInspectionJudgment/updateDailyInspectionJudgment', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
