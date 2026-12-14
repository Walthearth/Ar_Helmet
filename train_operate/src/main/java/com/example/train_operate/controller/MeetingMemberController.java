package com.example.train_operate.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
//@CrossOrigin
@Tag(name = "通话房间成员信息管理接口")
@RequestMapping("/meetingMember")
public class MeetingMemberController {
}
