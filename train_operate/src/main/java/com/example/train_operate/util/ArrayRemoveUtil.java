package com.example.train_operate.util;

import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

public class ArrayRemoveUtil {

    public static String[] removeElement(String[] array, Integer index){
        String[] newArray = new String[array.length - 1];
        System.arraycopy(array, 0, newArray, 0, index);
        System.arraycopy(array, index + 1, newArray, index, array.length - index - 1);
        return newArray;
    }
}
