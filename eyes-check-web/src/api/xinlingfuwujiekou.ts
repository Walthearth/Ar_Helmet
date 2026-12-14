// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 清理过期会话 POST /signaling/cleanup */
export async function cleanupSession(options?: { [key: string]: any }) {
  return request<API.Result>('/signaling/cleanup', {
    method: 'POST',
    ...(options || {}),
  })
}

/** 获取ICE服务器配置 GET /signaling/ice-servers */
export async function getIceServers(options?: { [key: string]: any }) {
  return request<API.Result>('/signaling/ice-servers', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 获取房间信息 GET /signaling/room/${param0} */
export async function getRoomInfo(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getRoomInfoParams,
  options?: { [key: string]: any }
) {
  const { roomId: param0, ...queryParams } = params
  return request<API.Result>(`/signaling/room/${param0}`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 获取房间用户列表 GET /signaling/room/${param0}/users */
export async function getRoomUsers(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getRoomUsersParams,
  options?: { [key: string]: any }
) {
  const { roomId: param0, ...queryParams } = params
  return request<API.Result>(`/signaling/room/${param0}/users`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}
