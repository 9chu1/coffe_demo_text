package com.coffee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class PayDTO {

    @NotBlank(message = "缺少订单号")
    private String orderNo;

    /** 支付方式：ALIPAY / WECHAT / BALANCE */
    @Pattern(regexp = "(?i)^(|ALIPAY|WECHAT|BALANCE)$", message = "不支持的支付方式")
    private String payMethod = "ALIPAY";
}
