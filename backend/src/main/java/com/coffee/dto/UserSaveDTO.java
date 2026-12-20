package com.coffee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserSaveDTO {

    private Long id;

    @NotBlank(message = "请输入账号")
    @Size(min = 3, max = 20, message = "账号长度需在 3-20 位之间")
    private String username;

    /** 新建时必填，编辑时留空表示不修改密码 */
    private String password;

    @Size(max = 30, message = "姓名最多 30 个字符")
    private String realName;

    @Pattern(regexp = "^$|^[0-9+\\- ]{6,20}$", message = "手机号格式不正确")
    private String phone;

    @NotBlank(message = "请选择角色")
    @Pattern(regexp = "ADMIN|STAFF|CUSTOMER", message = "账号角色不合法")
    private String role;

    @NotNull(message = "请选择状态")
    @Min(value = 0, message = "账号状态不合法")
    @Max(value = 1, message = "账号状态不合法")
    private Integer status;
}
