package com.coffee.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("t_spec_option")
public class SpecOption {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long groupId;
    private String name;
    private BigDecimal extraPrice;
    private Integer sort;
    private Integer status;
}
