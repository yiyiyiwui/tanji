package com.tanji.vo;

import lombok.Data;

@Data
public class RankItemVO {
    private Long rank;
    private Long userId;
    private String nickname;
    private String avatarUrl;
    private Integer points;
    private Integer finishedTasks;
}
