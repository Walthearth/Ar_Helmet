package com.example.train_operate.constants;

public class YunWuConstants {

    /**
     * 云屋APP_ID
     */
    public static final String APP_ID = System.getenv().getOrDefault("YUNWU_APP_ID", "");

    /**
     * 云屋APP_SECRET
     */
    public static final String APP_SECRET = System.getenv().getOrDefault("YUNWU_APP_SECRET", "");

    /**
     * 云屋COMP_ID
     */
    public static final Integer COMP_ID = Integer.valueOf(System.getenv().getOrDefault("YUNWU_COMP_ID", "0"));

    /**
     * 云屋COMP_SECRET
     */
    public static final String COMP_SECRET = System.getenv().getOrDefault("YUNWU_COMP_SECRET", "");

    /**
     * 状态码RspCode
     */
    public static final String RSP_CODE = "RspCode";

    /**
     * 提示信息RspDesc
     */
    public static final String RSP_DESC = "RspDesc";

    /**
     * 响应数据集合Data
     */
    public static final String DATA = "Data";

    /**
     * 响应数据集合参数Confpwd
     */
    public static final String CONFPWD = "ConfPwd";

    /**
     * 响应数据集合参数RoomId
     */
    public static final String ROOM_ID = "RoomId";

    /**
     * 在线人数UsersCount
     */
    public static final String USERS_COUNT = "UsersCount";

    /**
     * 每页数量
     */
    public static final Integer PAGE_SIZE = 20;
}
