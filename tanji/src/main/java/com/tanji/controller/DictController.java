package com.tanji.controller;

import com.tanji.util.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 字典数据：城市、分类等 */
@RestController
@RequestMapping("/dict")
public class DictController {

    private static final List<String> CITIES = List.of(
            "北京", "上海", "广州", "深圳", "成都", "杭州",
            "武汉", "西安", "南京", "重庆", "天津", "苏州",
            "长沙", "青岛", "厦门", "郑州"
    );

    @GetMapping("/cities")
    public Result<List<String>> cities() {
        return Result.ok(CITIES);
    }
}
