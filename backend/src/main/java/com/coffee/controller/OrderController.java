package com.coffee.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.coffee.common.BusinessException;
import com.coffee.common.PageResult;
import com.coffee.common.Result;
import com.coffee.dto.CancelDTO;
import com.coffee.dto.OrderCreateDTO;
import com.coffee.dto.OrderDetailVO;
import com.coffee.entity.Order;
import com.coffee.security.RequiresRole;
import com.coffee.security.UserContext;
import com.coffee.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RequiresRole("CUSTOMER")
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/create")
    public Result<Order> create(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.success(orderService.createOrder(UserContext.getUserId(), dto));
    }

    @GetMapping("/page")
    public Result<PageResult<Order>> page(@RequestParam(defaultValue = "1") Long pageNum,
                                          @RequestParam(defaultValue = "10") Long pageSize,
                                          @RequestParam(required = false) String status) {
        IPage<Order> page = orderService.customerPage(
                UserContext.getUserId(), pageNum, pageSize, status);
        return Result.success(PageResult.of(page));
    }

    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        OrderDetailVO detail = orderService.detail(id);
        if (!detail.getOrder().getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(com.coffee.common.ResultCode.FORBIDDEN);
        }
        return Result.success(detail);
    }

    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id, @Valid @RequestBody(required = false) CancelDTO dto) {
        String reason = dto != null ? dto.getReason() : null;
        orderService.customerCancel(UserContext.getUserId(), id, reason);
        return Result.success();
    }

    @PutMapping("/{id}/call/ack")
    public Result<Void> acknowledgeCall(@PathVariable Long id) {
        orderService.acknowledgeCall(UserContext.getUserId(), id);
        return Result.success();
    }
}
