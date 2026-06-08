package com.tanji.service;

import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.tanji.dto.LoginDTO;
import com.tanji.entity.User;
import com.tanji.exception.BusinessException;
import com.tanji.mapper.UserMapper;
import com.tanji.util.JwtUtil;
import com.tanji.util.LevelUtil;
import com.tanji.vo.LoginVO;
import com.tanji.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final RankService rankService;

    @Value("${wx.appid}")
    private String appid;

    @Value("${wx.secret}")
    private String secret;

    public LoginVO login(LoginDTO dto) {
        String url = String.format(
                "https://api.weixin.qq.com/sns/jscode2session" +
                "?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                appid, secret, dto.getCode());

        String resp = HttpUtil.get(url);
        JSONObject json = JSONUtil.parseObj(resp);

        if (json.containsKey("errcode")) {
            log.error("微信登录失败 resp={}", resp);
            throw new BusinessException("微信登录失败，请重试");
        }

        String openId = json.getStr("openid");

        User user = userMapper.findByOpenId(openId);
        if (user == null) {
            user = new User();
            user.setOpenId(openId);
            user.setNickname(dto.getNickname() != null && !dto.getNickname().isBlank()
                    ? dto.getNickname() : "探迹用户");
            user.setAvatarUrl(dto.getAvatarUrl() != null ? dto.getAvatarUrl() : "");
            user.setCity(dto.getCity() != null && !dto.getCity().isBlank() ? dto.getCity() : "北京");
            user.setTotalPoints(0);
            user.setAvailablePoints(0);
            user.setFinishedTasks(0);
            user.setLevel("新手");
            user.setStatus(1);
            user.setVersion(0);
            userMapper.insert(user);
            rankService.updateRank(user);
        } else {
            if (Integer.valueOf(0).equals(user.getStatus())) {
                throw new BusinessException("账号已被封禁，请联系管理员");
            }
            if (dto.getNickname() != null && !dto.getNickname().isBlank()) {
                user.setNickname(dto.getNickname());
                user.setAvatarUrl(dto.getAvatarUrl() != null ? dto.getAvatarUrl() : "");
                userMapper.updateById(user);
            }
        }

        String token = jwtUtil.generateToken(user.getId());

        UserVO userVO = UserVO.from(user);
        userVO.setCityRank(rankService.getMyRank(user));

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUser(userVO);
        return vo;
    }

    public UserVO getProfile(User user) {
        User fresh = userMapper.selectById(user.getId());
        UserVO vo = UserVO.from(fresh);
        vo.setCityRank(rankService.getMyRank(fresh));
        return vo;
    }

    /**
     * 任务通过后给接受者结算：
     * 同一事务内原子更新积分 + 完成数 + 等级，使用乐观锁防并发覆盖。
     * 失败重试 3 次。
     */
    @Transactional
    public void awardCompletion(Long userId, int points) {
        if (points <= 0) return;
        for (int i = 0; i < 3; i++) {
            User user = userMapper.selectById(userId);
            if (user == null) throw new BusinessException("用户不存在");
            user.setTotalPoints(user.getTotalPoints() + points);
            user.setAvailablePoints(user.getAvailablePoints() + points);
            user.setFinishedTasks(user.getFinishedTasks() + 1);
            user.setLevel(LevelUtil.computeLevel(user.getTotalPoints()));
            int rows = userMapper.updateById(user);
            if (rows > 0) {
                rankService.updateRank(user);
                return;
            }
            log.warn("乐观锁冲突，重试 {} userId={}", i + 1, userId);
        }
        throw new BusinessException("积分发放繁忙，请稍后重试");
    }
}
