// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 添加电源设备检修任务 POST /electric/addElectric */
export async function addElectric(body: API.Electric, options?: { [key: string]: any }) {
  return request<API.Result>('/electric/addElectric', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 根据id查询电源设备检修任务 GET /electric/getElectricById/${param0} */
export async function getElectricById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getElectricByIdParams,
  options?: { [key: string]: any }
) {
  const { electricId: param0, ...queryParams } = params
  return request<API.Result>(`/electric/getElectricById/${param0}`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 修改电源设备检修任务 PUT /electric/updateElectric */
export async function updateElectric(body: API.Electric, options?: { [key: string]: any }) {
  return request<API.Result>('/electric/updateElectric', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
