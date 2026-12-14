// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 添加网络设备检修任务 POST /network/addNetwork */
export async function addNetwork(body: API.Network, options?: { [key: string]: any }) {
  return request<API.Result>('/network/addNetwork', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 通过网络设备检修任务id查询网络设备检修任务 GET /network/getNetworkById/${param0} */
export async function getNetworkById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getNetworkByIdParams,
  options?: { [key: string]: any }
) {
  const { networkId: param0, ...queryParams } = params
  return request<API.Result>(`/network/getNetworkById/${param0}`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 修改网络设备检修任务 PUT /network/updateNetwork */
export async function updateNetwork(body: API.Network, options?: { [key: string]: any }) {
  return request<API.Result>('/network/updateNetwork', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
