package com.campusmarket.vo;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;

/**
 * 分页返回结果
 */
@Data
public class PageVO<T> {
    private long total;
    private long current;
    private long size;
    private long pages;
    private List<T> records;

    public static <T> PageVO<T> of(IPage<?> page, List<T> records) {
        PageVO<T> vo = new PageVO<>();
        vo.setTotal(page.getTotal());
        vo.setCurrent(page.getCurrent());
        vo.setSize(page.getSize());
        vo.setPages(page.getPages());
        vo.setRecords(records);
        return vo;
    }
}
