package com.example.train_operate.constants;

public class YunXinConstants {

    public static final String APP_KEY = System.getenv().getOrDefault("YUNXIN_APP_KEY", "");

    public static final String APP_SECRET = System.getenv().getOrDefault("YUNXIN_APP_SECRET", "");

    public static final String UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    public static final String LOWERCASE = "abcdefghijklmnopqrstuvwxyz";

    public static final String DIGITS = "0123456789";

    //云信token生存时间
    public static final Integer DEFAULT_TTL_SEC = 36000;

}