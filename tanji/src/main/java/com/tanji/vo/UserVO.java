package com.tanji.vo;

import com.tanji.entity.User;
import lombok.Data;

@Data
public class UserVO {
    private Long id;
    private String nickname;
    private String avatarUrl;
    private String city;
    private Integer totalPoints;
    private Integer availablePoints;
    private Integer finishedTasks;
    private String level;
    private Long cityRank;

    public static UserVO from(User u) {
        UserVO vo = new UserVO();
        vo.setId(u.getId());
        vo.setNickname(u.getNickname());
        vo.setAvatarUrl(u.getAvatarUrl());
        vo.setCity(u.getCity());
        vo.setTotalPoints(u.getTotalPoints());
        vo.setAvailablePoints(u.getAvailablePoints());
        vo.setFinishedTasks(u.getFinishedTasks());
        vo.setLevel(u.getLevel());
        return vo;
    }
}
