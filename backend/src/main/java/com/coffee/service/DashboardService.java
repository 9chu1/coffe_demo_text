package com.coffee.service;

import java.util.Map;

public interface DashboardService {

    /**
     * 看板数据：今日汇总、热销、时段分布
     *
     * @param date 指定日期，为空则取今天
     */
    Map<String, Object> dashboard(String date);
}
