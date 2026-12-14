declare namespace API {
  type Cabinet = {
    cabinetId?: number
    fanCabinet?: number
    nameplate?: number
    deviceConnection?: number
    cabinetDoorPanel?: number
    cableFastening?: number
    groundingUnit?: number
    createTime?: string
    updateTime?: string
    previousTaskId?: number
    remark?: string
    userId?: number
    photoUrl?: string
    isDelete?: number
    taskType?: number
    previousTaskType?: number
    cabinetNormalNum?: number
    cabinetExceptionNum?: number
    cabinetIsNormal?: number
  }

  type chatParams = {
    prompt: string
    chatId: string
  }

  type deleteCentralizedMaintenanceGuidelinesParams = {
    step: number
  }

  type deleteChatHistoryParams = {
    type: string
    chatId: string
  }

  type deleteDailyInspectionJudgmentParams = {
    step: number
  }

  type deleteGuidelinesPhoto1Params = {
    step: number
    photoIndex: number
  }

  type deleteGuidelinesPhotoParams = {
    step: number
    photoIndex: number
  }

  type deleteInstructionParams = {
    instructionId: number
  }

  type deleteMeetingParams = {
    roomId: number
  }

  type deleteTaskParams = {
    id: number
  }

  type deleteUserParams = {
    userId: number
  }

  type Electric = {
    electricId?: number
    electricPlug?: number
    voltageValue?: number
    overheatingPhenomenon?: number
    electricFan?: number
    createTime?: string
    updateTime?: string
    previousTaskId?: number
    remark?: string
    userId?: number
    photoUrl?: string
    isDelete?: number
    taskType?: number
    previousTaskType?: number
    electricNormalNum?: number
    electricExceptionNum?: number
    electricIsNormal?: number
  }

  type Examine = {
    id?: number
    step?: number
    stepName?: string
    content?: string
    arGuidance?: string
    judgement?: string
    evidence?: string
    photoUrl?: string
    photoUrlList?: string[]
  }

  type ExcelParamDTO = {
    userId?: number
    startTime?: string
    endTime?: string
  }

  type Experiment = {
    experimentId?: number
    preparationStatus?: number
    counterLabel?: number
    automaticSwitching?: number
    equipmentDiagram?: number
    deviceConnection?: number
    alarmWindow?: number
    createTime?: string
    updateTime?: string
    previousTaskId?: number
    remark?: string
    userId?: number
    photoUrl?: string
    isDelete?: number
    taskType?: number
    previousTaskType?: number
    experimentNormalNum?: number
    experimentExceptionNum?: number
    experimentIsNormal?: number
  }

  type finishMeetingParams = {
    roomId: number
  }

  type getAndroidDevicesParams = {
    excludeUserId?: string
  }

  type getCabinetByIdParams = {
    cabinetId: number
  }

  type getCentralizedMaintenanceGuidelinesParams = {
    step: number
  }

  type getChatHistoryParams = {
    type: string
    chatId: string
  }

  type getChatIdsParams = {
    type: string
  }

  type getDailyInspectionJudgmentParams = {
    step: number
  }

  type getElectricByIdParams = {
    electricId: number
  }

  type getExperimentByIdParams = {
    experimentId: number
  }

  type getHostByIdParams = {
    hostId: number
  }

  type getInstructionByIdParams = {
    instructionId: number
  }

  type getNetworkByIdParams = {
    networkId: number
  }

  type getOnlineUserParams = {
    excludeUserId?: string
  }

  type getRoomInfoParams = {
    roomId: string
  }

  type getRoomUsersParams = {
    roomId: string
  }

  type HistoryMeetingParamDTO = {
    roomId?: number
    startTime?: string
    endTime?: string
    pageNumber?: number
  }

  type Host = {
    hostLight?:number,
    hostId?: number
    maintenanceSoftware?: number
    fiberCommunicationStatus?: number
    networkCommunicationStatus?: number
    securityCommunicationStatus?: number
    responderCommunicationStatus?: number
    createTime?: string
    updateTime?: string
    previousTaskId?: number
    remark?: string
    userId?: number
    photoUrl?: string
    isDelete?: number
    taskType?: number
    previousTaskType?: number
    hostNormalNum?: number
    hostExceptionNum?: number
    hostIsNormal?: number
  }

  type Inspection = {
    id?: number
    step?: number
    stepName?: string
    content?: string
    arGuidance?: string
    judgement?: string
    evidence?: string
    photoUrl?: string
    photoUrlList?: string[]
  }

  type Instruction = {
    faultDescription?: string
    faultId?: number
    causeAnalysis?: string
    step?: string
  }

  type LoginDTO = {
    userName?: string
    password?: string
    deviceType?: string
  }

  type Network = {
    networkId?: number
    switchLight?: number
    indicatorLight?: number
    opticalPort?: number
    electricalLight?: number
    wiring?: number
    createTime?: string
    updateTime?: string
    previousTaskId?: number
    remark?: string
    userId?: number
    photoUrl?: string
    isDelete?: number
    taskType?: number
    previousTaskType?: number
    networkNormalNum?: number
    networkExceptionNum?: number
    networkIsNormal?: number
  }

  type Result = {
    code?: number
    message?: string
    data?: Record<string, any>
  }

  type selectMeetingOnlineCountParams = {
    roomId: number
  }

  type selectOnlineInformationParams = {
    roomId: number
  }

  type User = {
    id?: number
    userName?: string
    password?: string
    identity?: number
    displayName?: string
    isDelete?: number
    createTime?: string
    token?: string
    deviceType?: string
  }
}
