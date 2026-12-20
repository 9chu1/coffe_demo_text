package com.coffee.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CancelDTO {

    /** 取消原因 */
    @Size(max = 100, message = "取消原因最多 100 个字符")
    private String reason;
}
