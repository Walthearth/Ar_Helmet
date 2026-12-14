// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 添加列控主机检修任务 POST /host/addHost */
export async function addHost(body: API.Host, options?: { [key: string]: any }) {
  return request<API.Result>('/host/addHost', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 根据id查询列控主机检修任务 GET /host/getHostById/${param0} */
export async function getHostById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getHostByIdParams,
  options?: { [key: string]: any }
) {
  const { hostId: param0, ...queryParams } = params
  return request<API.Result>(`/host/getHostById/${param0}`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 修改列控主机检修任务 PUT /host/updateHost */
export async function updateHost(body: API.Host, options?: { [key: string]: any }) {
  return request<API.Result>('/host/updateHost', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
