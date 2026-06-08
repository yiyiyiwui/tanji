package com.tanji.controller;

import com.tanji.entity.User;
import com.tanji.interceptor.AuthInterceptor;
import com.tanji.service.SubmissionService;
import com.tanji.util.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 通用统计：用于角标、首页 banner 等 */
@RestController
@RequestMapping("/stat")
@RequiredArgsConstructor
public class StatController {

    private final SubmissionService submissionService;

    /** 当前用户角标：待我审核数 / 未读消息数（一期消息固定 0） */
    @GetMapping("/badge")
    public Result<Map<String, Integer>> badge() {
        User user = AuthInterceptor.CURRENT_USER.get();
        int pending = submissionService.countMyPending(user.getId());
        return Result.ok(Map.of(
                "pendingReviewCount", pending,
                "unreadCount", 0
        ));
    }
}
