package com.tanji.controller;

import com.tanji.dto.ReviewSubmissionDTO;
import com.tanji.dto.SubmitTaskDTO;
import com.tanji.entity.User;
import com.tanji.interceptor.AuthInterceptor;
import com.tanji.service.SubmissionService;
import com.tanji.util.Result;
import com.tanji.vo.SubmissionVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/submission")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    /** 提交任务完成凭证（需登录） */
    @PostMapping("/submit")
    public Result<Void> submit(@Valid @RequestBody SubmitTaskDTO dto) {
        User user = AuthInterceptor.CURRENT_USER.get();
        submissionService.submit(dto, user);
        return Result.ok();
    }

    /** 审核提交（需登录，仅任务发布者本人可调用） */
    @PostMapping("/review")
    public Result<Void> review(@Valid @RequestBody ReviewSubmissionDTO dto) {
        User reviewer = AuthInterceptor.CURRENT_USER.get();
        submissionService.review(dto, reviewer.getId());
        return Result.ok();
    }

    /** 我（发布者）所有任务下的待审核提交 */
    @GetMapping("/myPending")
    public Result<List<SubmissionVO>> myPending() {
        User user = AuthInterceptor.CURRENT_USER.get();
        return Result.ok(submissionService.myPendingList(user.getId()));
    }

    /** 某任务下所有提交（仅任务发布者可看） */
    @GetMapping("/byTask")
    public Result<List<SubmissionVO>> byTask(@RequestParam Long taskId) {
        User user = AuthInterceptor.CURRENT_USER.get();
        return Result.ok(submissionService.listByTask(taskId, user.getId()));
    }

    // 兼容旧路径（已废弃，前端会逐步迁到 /myPending）
    @Deprecated
    @GetMapping("/pending")
    public Result<List<SubmissionVO>> pending() {
        User user = AuthInterceptor.CURRENT_USER.get();
        return Result.ok(submissionService.myPendingList(user.getId()));
    }
}
