package com.example.train_operate;

import com.example.train_operate.constants.UrlConstants;
import com.example.train_operate.constants.YunWuConstants;
import com.example.train_operate.dto.AddMeetingDTO;
import com.example.train_operate.dto.RoomDTO;
import com.example.train_operate.util.OkHttpRequest;
import com.google.gson.Gson;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.web.WebAppConfiguration;

@SpringBootTest
class TrainOperateApplicationTests {

    @Test
    void contextLoads() {
        AddMeetingDTO addMeetingDTO = new AddMeetingDTO();
        addMeetingDTO.setMode(2);
        addMeetingDTO.setUid(123L);
        addMeetingDTO.setChannelName("测试会议");
        Gson gson = new Gson();
        String requestBody = gson.toJson(addMeetingDTO);
        System.out.println(requestBody);
    }

    @Test
    void test(){
        String name = "World";
        String text = String.format("""
    Hello, %s!
    This is a multiline
    text block.
    """, name);

        System.out.println(text);
    }

    @Test
    void test1(){
        String requestBody = """
                {
                    "channelName": "abc",
                    "mode": 2,
                    "uid": 163
                }
                """;
        System.out.println(requestBody);
    }




}
