package com.coffee.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.coffee.dto.PayDTO;
import com.coffee.entity.Payment;

public interface PaymentService {

    /**
     * 模拟支付
     */
    void pay(Long userId, PayDTO dto);

    /**
     * 管理端按日期分页查询支付记录
     */
    IPage<Payment> pagePayments(Long pageNum, Long pageSize, String startDate, String endDate);
}
