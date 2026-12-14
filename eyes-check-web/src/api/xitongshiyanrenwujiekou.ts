// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 添加系统实验任务 POST /experiment/addExperiment */
export async function addExperiment(body: API.Experiment, options?: { [key: string]: any }) {
  return request<API.Result>('/experiment/addExperiment', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 根据id查询系统实验数据 GET /experiment/getExperimentById/${param0} */
export async function getExperimentById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getExperimentByIdParams,
  options?: { [key: string]: any }
) {
  const { experimentId: param0, ...queryParams } = params
  return request<API.Result>(`/experiment/getExperimentById/${param0}`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 修改系统实验数据 PUT /experiment/updateExperiment */
export async function updateExperiment(body: API.Experiment, options?: { [key: string]: any }) {
  return request<API.Result>('/experiment/updateExperiment', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
