package com.tanji.controller;

import com.tanji.dto.PublishTaskDTO;
import com.tanji.entity.User;
import com.tanji.interceptor.AuthInterceptor;
import com.tanji.service.TaskService;
import com.tanji.util.PageResult;
import com.tanji.util.Result;
import com.tanji.vo.TaskStatusVO;
import com.tanji.vo.TaskVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/task")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    /** 任务广场列表（公开） */
    @GetMapping("/list")
    public Result<PageResult<TaskVO>> list(
            @RequestParam(defaultValue = "all") String category,
            @RequestParam(defaultValue = "北京") String city,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(taskService.listTasks(category, city, page, pageSize));
    }

    /** 任务详情（公开） */
    @GetMapping("/detail")
    public Result<TaskVO> detail(@RequestParam Long id) {
        return Result.ok(taskService.getDetail(id));
    }

    /** 发布任务（需登录） */
    @PostMapping("/publish")
    public Result<Void> publish(@Valid @RequestBody PublishTaskDTO dto) {
        User user = AuthInterceptor.CURRENT_USER.get();
        taskService.publishTask(dto, user);
        return Result.ok();
    }

    /** 接受任务（需登录） */
    @PostMapping("/accept")
    public Result<Void> accept(@RequestBody Map<String, Long> body) {
        User user = AuthInterceptor.CURRENT_USER.get();
        taskService.acceptTask(body.get("taskId"), user);
        return Result.ok();
    }

    /** 获取任务对当前用户的状态（需登录） */
    @GetMapping("/myStatus")
    public Result<TaskStatusVO> myStatus(@RequestParam Long taskId) {
        User user = AuthInterceptor.CURRENT_USER.get();
        return Result.ok(taskService.getMyStatus(taskId, user.getId()));
    }

    /** 我接受的任务列表（需登录） */
    @GetMapping("/myAccepted")
    public Result<List<TaskVO>> myAccepted() {
        User user = AuthInterceptor.CURRENT_USER.get();
        return Result.ok(taskService.myAccepted(user.getId()));
    }

    /** 我发布的任务列表（需登录） */
    @GetMapping("/myPublished")
    public Result<List<TaskVO>> myPublished() {
        User user = AuthInterceptor.CURRENT_USER.get();
        return Result.ok(taskService.myPublished(user.getId()));
    }
}
