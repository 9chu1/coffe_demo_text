package com.coffee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.coffee.entity.OrderItem;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface OrderItemMapper extends BaseMapper<OrderItem> {

    /**
     * 热销商品前五（按销量），关联有效订单
     */
    @Select("""
            SELECT oi.product_id AS productId,
                   oi.product_name AS productName,
                   SUM(oi.quantity) AS totalQuantity,
                   SUM(oi.subtotal) AS totalAmount
            FROM t_order_item oi
            INNER JOIN t_order o ON o.id = oi.order_id
            WHERE o.status IN ('PAID', 'MAKING', 'COMPLETED')
              AND o.created_at >= #{start} AND o.created_at < #{end}
            GROUP BY oi.product_id, oi.product_name
            ORDER BY totalQuantity DESC
            LIMIT 5
            """)
    List<Map<String, Object>> topProducts(@Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end);
}
