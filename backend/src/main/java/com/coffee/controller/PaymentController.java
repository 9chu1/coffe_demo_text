package com.coffee.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.coffee.common.PageResult;
import com.coffee.common.Result;
import com.coffee.dto.PayDTO;
import com.coffee.entity.Payment;
import com.coffee.security.RequiresRole;
import com.coffee.security.UserContext;
import com.coffee.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * 模拟支付
     */
    @RequiresRole("CUSTOMER")
    @PostMapping("/pay")
    public Result<Void> pay(@Valid @RequestBody PayDTO dto) {
        paymentService.pay(UserContext.getUserId(), dto);
        return Result.success();
    }

    /**
     * 管理端按日期查询支付记录
     */
    @RequiresRole("ADMIN")
    @GetMapping("/page")
    public Result<PageResult<Payment>> page(@RequestParam(defaultValue = "1") Long pageNum,
                                            @RequestParam(defaultValue = "10") Long pageSize,
                                            @RequestParam(required = false) String startDate,
                                            @RequestParam(required = false) String endDate) {
        IPage<Payment> page = paymentService.pagePayments(pageNum, pageSize, startDate, endDate);
        return Result.success(PageResult.of(page));
    }
}
