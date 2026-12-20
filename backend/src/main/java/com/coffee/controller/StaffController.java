package com.coffee.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.coffee.common.PageResult;
import com.coffee.common.Result;
import com.coffee.dto.CancelDTO;
import com.coffee.dto.OrderDetailVO;
import com.coffee.entity.Order;
import com.coffee.security.RequiresRole;
import com.coffee.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RequiresRole("STAFF")
@RestController
@RequestMapping("/staff/orders")
public class StaffController {

    private final OrderService orderService;

    public StaffController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/page")
    public Result<PageResult<Order>> page(@RequestParam(defaultValue = "1") Long pageNum,
                                          @RequestParam(defaultValue = "10") Long pageSize,
                                          @RequestParam(required = false) String status) {
        IPage<Order> page = orderService.staffPage(pageNum, pageSize, status);
        return Result.success(PageResult.of(page));
    }

    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.success(orderService.detail(id));
    }

    @PutMapping("/{id}/accept")
    public Result<Void> accept(@PathVariable Long id) {
        orderService.accept(id);
        return Result.success();
    }

    @PutMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id) {
        orderService.complete(id);
        return Result.success();
    }

    @PutMapping("/{id}/call")
    public Result<Void> call(@PathVariable Long id) {
        orderService.call(id);
        return Result.success();
    }

    @PutMapping("/{id}/cancel/agree")
    public Result<Void> agreeCancel(@PathVariable Long id,
                                    @Valid @RequestBody(required = false) CancelDTO dto) {
        orderService.handleCancelRequest(id, true, dto != null ? dto.getReason() : null);
        return Result.success();
    }

    @PutMapping("/{id}/cancel/reject")
    public Result<Void> rejectCancel(@PathVariable Long id,
                                     @Valid @RequestBody(required = false) CancelDTO dto) {
        orderService.handleCancelRequest(id, false, dto != null ? dto.getReason() : null);
        return Result.success();
    }
}
