package com.tanji.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tanji.entity.User;
import com.tanji.mapper.UserMapper;
import com.tanji.util.JwtUtil;
import com.tanji.util.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 存当前登录用户，请求结束后清除 */
    public static final ThreadLocal<User> CURRENT_USER = new ThreadLocal<>();

    @Override
    public boolean preHandle(HttpServletRequest req,
                             HttpServletResponse res,
                             Object handler) throws Exception {
        String authHeader = req.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            Long userId = jwtUtil.parseUserId(token);
            if (userId != null) {
                User user = userMapper.selectById(userId);
                if (user != null && user.getDeleted() == 0) {
                    CURRENT_USER.set(user);
                    return true;
                }
            }
        }
        res.setStatus(401);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write(
            MAPPER.writeValueAsString(Result.fail(401, "请先登录"))
        );
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res,
                                Object handler, Exception ex) {
        CURRENT_USER.remove();
    }
}
