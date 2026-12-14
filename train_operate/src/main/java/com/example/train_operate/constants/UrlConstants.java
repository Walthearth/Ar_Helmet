package com.example.train_operate.constants;

public class UrlConstants {

    /**
     * 创建房间(云信)
     */
    public static final String CREATE_MEETING_URL = "https://rtc.yunxinapi.com/v2/api/room";

    /**
     * 创建房间(云屋)
     */
    public static final String CREATE_ROOM_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/create";

    /**
     * 结束房间(云屋)
     */
    public static final String FINISH_ROOM_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/end";

    /**
     * 删除房间(云屋)
     */
    public static final String DELETE_ROOM_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/delete";

    /**
     * 获取房间在线人数(云屋)
     */
    public static final String GET_ONLINE_NUMBER_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/onlineUsersNum/query";

    /**
     * 获取房间在线用户信息(云屋)
     */
    public static final String GET_ONLINE_INFO_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/onlineMembers/query";

    /**
     * 获取房间历史记录(云屋)
     */
    public static final String GET_HISTORY_ROOM_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/history/query";

    /**
     * 获取历史房间参会列表
     */
    public static final String GET_HISTORY_ROOM_MEMBER_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/history/participants";

    /**
     * 邀请用户加入房间(云屋)
     */
    public static final String INVITE_USER_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/v2/room/invite";

    /**
     * 将用户提出房间(云屋)
     */
    public static final String KICK_USER_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/kickOut";

    /**
     * 开启云录制(云屋)
     */
    public static final String START_RECORD_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/record/start";

    /**
     * 停止云录制(云屋)
     */
    public static final String STOP_RECORD_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/record/stop";

    /**
     * 查询webrtc拉流地址(云屋)
     */
    public static final String GET_WEBRTC_URL = "https://sdk.cloudroom.com/CLOUDMEETING-API/room/webrtcUrl/query";
}
