// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 获取Android设备列表 GET /user/android-devices */
export async function getAndroidDevices(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getAndroidDevicesParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/user/android-devices', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 删除用户 DELETE /user/delete/${param0} */
export async function deleteUser(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteUserParams,
  options?: { [key: string]: any }
) {
  const { userId: param0, ...queryParams } = params
  return request<API.Result>(`/user/delete/${param0}`, {
    method: 'DELETE',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 获取用户信息列表 GET /user/getUserList */
export async function getUserList(options?: { [key: string]: any }) {
  return request<API.Result>('/user/getUserList', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 用户登录 POST /user/login */
export async function login(body: API.LoginDTO, options?: { [key: string]: any }) {
  return request<API.Result>('/user/login', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 退出登录 POST /user/logout */
export async function logout(options?: { [key: string]: any }) {
  return request<API.Result>('/user/logout', {
    method: 'POST',
    ...(options || {}),
  })
}

/** 获取所有在线用户 GET /user/online */
export async function getOnlineUser(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getOnlineUserParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/user/online', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 用户注册 POST /user/register */
export async function register(body: API.User, options?: { [key: string]: any }) {
  return request<API.Result>('/user/register', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 获取在线用户统计 GET /user/stats */
export async function getStats(options?: { [key: string]: any }) {
  return request<API.Result>('/user/stats', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 修改用户信息 PUT /user/update */
export async function updateUser(body: API.User, options?: { [key: string]: any }) {
  return request<API.Result>('/user/update', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 修改密码 PUT /user/updatePassword */
export async function updatePassword(body: API.User, options?: { [key: string]: any }) {
  return request<API.Result>('/user/updatePassword', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
