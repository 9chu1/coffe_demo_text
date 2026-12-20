package com.coffee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.coffee.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    /**
     * 统计某时间之后已支付（含制作中、已完成）订单数，用于生成当日取餐号
     */
    @Select("SELECT COUNT(1) FROM t_order WHERE pay_time IS NOT NULL AND pay_time >= #{start}")
    Long countPaidSince(@Param("start") LocalDateTime start);

    /**
     * 统计时间区间内有效订单（已支付及之后状态）的订单数与销售额
     */
    @Select("""
            SELECT COUNT(1) AS orderCount,
                   COALESCE(SUM(pay_amount), 0) AS salesAmount
            FROM t_order
            WHERE status IN ('PAID', 'MAKING', 'COMPLETED')
              AND created_at >= #{start} AND created_at < #{end}
            """)
    Map<String, Object> summary(@Param("start") LocalDateTime start,
                                @Param("end") LocalDateTime end);

    /**
     * 时段分布：按下单小时统计订单数
     */
    @Select("""
            SELECT HOUR(created_at) AS hour, COUNT(1) AS count
            FROM t_order
            WHERE status IN ('PAID', 'MAKING', 'COMPLETED')
              AND created_at >= #{start} AND created_at < #{end}
            GROUP BY HOUR(created_at)
            ORDER BY hour
            """)
    List<Map<String, Object>> hourlyDistribution(@Param("start") LocalDateTime start,
                                                  @Param("end") LocalDateTime end);
}
