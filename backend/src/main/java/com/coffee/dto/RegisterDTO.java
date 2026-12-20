package com.coffee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterDTO {

    @NotBlank(message = "请输入账号")
    @Size(min = 3, max = 20, message = "账号长度需在 3-20 位之间")
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 20, message = "密码长度需在 6-20 位之间")
    private String password;

    @Size(max = 30, message = "姓名最多 30 个字符")
    private String realName;

    @Pattern(regexp = "^$|^[0-9+\\- ]{6,20}$", message = "手机号格式不正确")
    private String phone;
}
