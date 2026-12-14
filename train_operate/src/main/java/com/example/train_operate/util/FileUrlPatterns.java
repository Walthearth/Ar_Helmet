package com.example.train_operate.util;

import java.io.File;

public class FileUrlPatterns {

    public static final String FILE_SEPARATOR = File.separator;

    public static final String FILE_URL_LOCAL = "C:" + FILE_SEPARATOR + "train_operate_file" + FILE_SEPARATOR;

    public static final String EXCEL_URL_LOCAL = "C:" + FILE_SEPARATOR + "train_operate_excel" + FILE_SEPARATOR + "excel" + FILE_SEPARATOR;
    public static final String  FILE_URL_DB = "/api/train_operate_file/";
}
