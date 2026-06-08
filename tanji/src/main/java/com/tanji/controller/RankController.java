package com.tanji.controller;

import com.tanji.entity.User;
import com.tanji.interceptor.AuthInterceptor;
import com.tanji.service.RankService;
import com.tanji.util.Result;
import com.tanji.vo.MyRankVO;
import com.tanji.vo.RankItemVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/rank")
@RequiredArgsConstructor
@Slf4j
public class RankController {

    private final RankService rankService;

    /** 城市排行榜（公开） */
    @GetMapping("/list")
    public Result<List<RankItemVO>> list(
            @RequestParam(defaultValue = "北京") String city,
            @RequestParam(defaultValue = "total") String period,
            @RequestParam(defaultValue = "50") int top) {
        log.info("城市排行榜（公开）{} {} {}",city,period,top);
        return Result.ok(rankService.getCityRank(city, period, top));
    }

    /** 我的排名（需登录） */
    @GetMapping("/myRank")
    public Result<MyRankVO> myRank() {
        log.info("我的排名");
        User user = AuthInterceptor.CURRENT_USER.get();
        MyRankVO vo = new MyRankVO();
        vo.setRank(rankService.getMyRank(user));
        vo.setPoints(user.getTotalPoints());
        return Result.ok(vo);
    }
}
