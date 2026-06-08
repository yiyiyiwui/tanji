package com.tanji.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

// ===== 登录 =====
@Data
public class LoginDTO {
    @NotBlank(message = "code不能为空")
    private String code;
    private String nickname;
    private String avatarUrl;
    private String city;
}