package com.tanji.util;

import lombok.Data;
import java.util.List;

@Data
public class PageResult<T> {
    private List<T> list;
    private Boolean hasMore;
    private Long total;
    private Integer todayNewCount;

    public static <T> PageResult<T> of(List<T> list, boolean hasMore, long total) {
        PageResult<T> p = new PageResult<>();
        p.list = list;
        p.hasMore = hasMore;
        p.total = total;
        return p;
    }
}
