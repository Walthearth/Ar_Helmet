// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 添加机柜外观检查任务 POST /cabinet/addCabinet */
export async function addCabinet(body: API.Cabinet, options?: { [key: string]: any }) {
  return request<API.Result>('/cabinet/addCabinet', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 根据id查询机柜外观检查任务 GET /cabinet/getCabinetById/${param0} */
export async function getCabinetById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getCabinetByIdParams,
  options?: { [key: string]: any }
) {
  const { cabinetId: param0, ...queryParams } = params
  return request<API.Result>(`/cabinet/getCabinetById/${param0}`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 修改机柜外观检查任务 PUT /cabinet/updateCabinet */
export async function updateCabinet(body: API.Cabinet, options?: { [key: string]: any }) {
  return request<API.Result>('/cabinet/updateCabinet', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
