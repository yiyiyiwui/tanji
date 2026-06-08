package com.tanji.controller;

import com.tanji.dto.LoginDTO;
import com.tanji.entity.User;
import com.tanji.interceptor.AuthInterceptor;
import com.tanji.service.UserService;
import com.tanji.util.Result;
import com.tanji.vo.LoginVO;
import com.tanji.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final UserService userService;

    /** 微信登录（不需要token） */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        log.info("微信登录：{}",dto.toString());
        return Result.ok(userService.login(dto));
    }

    /** 获取当前用户信息（需要token） */
    @GetMapping("/profile")
    public Result<UserVO> profile() {
        log.info("获取当前用户信息");
        User user = AuthInterceptor.CURRENT_USER.get();
        return Result.ok(userService.getProfile(user));
    }
}
