
declare namespace WEBAPI {

  // type LoginParams = {
  //   appSecret?: string
  //   appID?: string
  //   nickname?: string
  //   UID?: string
  //   cookie?: string
  //   userAuthCode?: string
  // }
  //
  // type CreateRoomParams = {
  //   createTime?: string
  //   createUserId?: string|number
  //   meetingId?: string|number
  //   meetingNo?: string|number
  // }
  //
  // //获取用户数据列表的type
  // type UserListDTO = {
  //   id?: number
  //   username?: string
  //   identity?:number
  //   displayName?: string
  //   createTime?: string
  // }


   type CabinetResult= {
     fanCabinet?: number
     nameplate?: number
     deviceConnection?: number
     cabinetDoorPanel?: number
     cableFastening?: number
     groundingUnit?: number
   }

   type ElectricResult = {
     electricPlug?: number
     voltageValue?: number
     overheatingPhenomenon?: number
     electricFan?: number
   }

   type HostResult = {
     hostLight?:number,
     maintenanceSoftware?: number
     fiberCommunicationStatus?: number
     networkCommunicationStatus?: number
     securityCommunicationStatus?: number
     responderCommunicationStatus?: number
   }

   type NetWorkResult = {
     switchLight?: number
     indicatorLight?: number
     opticalPort?: number
     electricalLight?: number
     wiring?: number
   }

   type ExperimentResult = {
     preparationStatus?: number
     counterLabel?: number
     automaticSwitching?: number
     equipmentDiagram?: number
     deviceConnection?: number
     alarmWindow?: number
   }




}


