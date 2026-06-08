package com.tanji.service;

import com.tanji.entity.User;
import com.tanji.mapper.UserMapper;
import com.tanji.vo.RankItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RankService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final UserMapper userMapper;

    /** 城市总榜 key */
    private String totalKey(String city) {
        return "rank:total:" + city;
    }

    /** 城市月榜 key */
    private String monthKey(String city) {
        return "rank:month:" + city + ":" + YearMonth.now();
    }

    /** 更新用户排行分数 */
    public void updateRank(User user) {
        ZSetOperations<String, Object> zset = redisTemplate.opsForZSet();
        String uid = user.getId().toString();
        zset.add(totalKey(user.getCity()), uid, user.getTotalPoints());
        zset.add(monthKey(user.getCity()), uid, user.getTotalPoints());
    }

    /** 查城市排行榜 top N */
    public List<RankItemVO> getCityRank(String city, String period, int top) {
        ZSetOperations<String, Object> zset = redisTemplate.opsForZSet();
        String key = "month".equals(period) ? monthKey(city) : totalKey(city);

        Set<ZSetOperations.TypedTuple<Object>> items =
                zset.reverseRangeWithScores(key, 0, top - 1);

        if (items == null || items.isEmpty()) return List.of();

        // 批量查用户
        List<Long> ids = items.stream()
                .map(t -> Long.valueOf(t.getValue().toString()))
                .collect(Collectors.toList());
        Map<Long, User> userMap = userMapper.selectBatchIds(ids)
                .stream().collect(Collectors.toMap(User::getId, u -> u));

        long[] rankNum = {1};
        return items.stream()
                .map(t -> {
                    Long uid = Long.valueOf(t.getValue().toString());
                    User u = userMap.get(uid);
                    if (u == null) return null;
                    RankItemVO vo = new RankItemVO();
                    vo.setRank(rankNum[0]++);
                    vo.setUserId(uid);
                    vo.setNickname(u.getNickname());
                    vo.setAvatarUrl(u.getAvatarUrl());
                    vo.setPoints(t.getScore().intValue());
                    vo.setFinishedTasks(u.getFinishedTasks());
                    return vo;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /** 获取当前用户在城市总榜的排名 */
    public Long getMyRank(User user) {
        Long rank = redisTemplate.opsForZSet()
                .reverseRank(totalKey(user.getCity()), user.getId().toString());
        return rank != null ? rank + 1 : null;
    }

    /** 初始化：将数据库中已有用户积分同步到Redis（首次启动时调用） */
    public void initFromDb() {
        List<User> users = userMapper.selectList(null);
        for (User u : users) {
            updateRank(u);
        }
    }
}
