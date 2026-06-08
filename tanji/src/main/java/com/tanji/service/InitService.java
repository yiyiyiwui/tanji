package com.tanji.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class InitService implements ApplicationRunner {

    private final RankService rankService;

    @Override
    public void run(ApplicationArguments args) {
        log.info("初始化Redis排行榜...");
        try {
            rankService.initFromDb();
            log.info("Redis排行榜初始化完成");
        } catch (Exception e) {
            log.warn("Redis排行榜初始化失败（Redis可能未启动）: {}", e.getMessage());
        }
    }
}
