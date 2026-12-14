// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** AI聊天 POST /ai/chat */
export async function chat(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.chatParams,
  options?: { [key: string]: any }
) {
  return request<string[]>('/ai/chat', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 删除聊天记录 DELETE /ai/deleteChatHistory */
export async function deleteChatHistory(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteChatHistoryParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/ai/deleteChatHistory', {
    method: 'DELETE',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 获取聊天记录 GET /ai/getChatHistory */
export async function getChatHistory(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getChatHistoryParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/ai/getChatHistory', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 获取聊天记录ID列表 GET /ai/getChatIds */
export async function getChatIds(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getChatIdsParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/ai/getChatIds', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}
