// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 管理员删除某次任务 DELETE /task/deleteTask/${param0} */
export async function deleteTask(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteTaskParams,
  options?: { [key: string]: any }
) {
  const { id: param0, ...queryParams } = params
  return request<API.Result>(`/task/deleteTask/${param0}`, {
    method: 'DELETE',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 将完成的任务导出成excel POST /task/exportTaskExcel */
export async function exportTaskExcel(body: API.ExcelParamDTO, options?: { [key: string]: any }) {
  return request<any>('/task/exportTaskExcel', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 管理员查询各机柜检修异常数 GET /task/selectAllTaskAbnormalCount */
export async function selectAllTaskAbnormalCount(options?: { [key: string]: any }) {
  return request<API.Result>('/task/selectAllTaskAbnormalCount', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 管理员查询全部任务详情列表 POST /task/selectAllTaskDetailList */
export async function selectAllTaskDetailList(
  body: API.ExcelParamDTO,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/task/selectAllTaskDetailList', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 管理员查询各机柜检修正常数 GET /task/selectAllTaskNormalCount */
export async function selectAllTaskNormalCount(options?: { [key: string]: any }) {
  return request<API.Result>('/task/selectAllTaskNormalCount', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 查询任务详情列表 GET /task/selectTaskDetailList */
export async function selectTaskDetailList(options?: { [key: string]: any }) {
  return request<API.Result>('/task/selectTaskDetailList', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 查询巡检过程中正常数和异常数 GET /task/selectTotalCount */
export async function selectTotalCount(options?: { [key: string]: any }) {
  return request<API.Result>('/task/selectTotalCount', {
    method: 'GET',
    ...(options || {}),
  })
}
