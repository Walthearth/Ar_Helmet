// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 创建房间 POST /meetingInfo/addMeetingInfo */
export async function addMeetingInfo(options?: { [key: string]: any }) {
  return request<API.Result>('/meetingInfo/addMeetingInfo', {
    method: 'POST',
    ...(options || {}),
  })
}

/** 删除房间 POST /meetingInfo/deleteMeeting */
export async function deleteMeeting(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteMeetingParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/meetingInfo/deleteMeeting', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 结束房间 POST /meetingInfo/finishMeeting */
export async function finishMeeting(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.finishMeetingParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/meetingInfo/finishMeeting', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 查询历史房间列表 POST /meetingInfo/selectHistoryMeetings */
export async function selectHistoryMeetings(
  body: API.HistoryMeetingParamDTO,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/meetingInfo/selectHistoryMeetings', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 查询房间在线人数 POST /meetingInfo/selectMeetingOnlineCount */
export async function selectMeetingOnlineCount(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.selectMeetingOnlineCountParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/meetingInfo/selectMeetingOnlineCount', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 查询房间在线成员信息 POST /meetingInfo/selectOnlineInformation */
export async function selectOnlineInformation(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.selectOnlineInformationParams,
  options?: { [key: string]: any }
) {
  return request<API.Result>('/meetingInfo/selectOnlineInformation', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}
