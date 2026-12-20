package com.coffee.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.coffee.dto.SpecOptionDTO;
import com.coffee.entity.SpecGroup;
import com.coffee.entity.SpecOption;

import java.util.List;
import java.util.Map;

public interface SpecService extends IService<SpecGroup> {

    /**
     * 查询全部规格组及组内启用选项，按排序返回
     */
    Map<SpecGroup, List<SpecOption>> listGroupsWithOptions();

    /**
     * 新增或编辑规格选项
     */
    void saveOption(SpecOptionDTO dto);

    /**
     * 删除规格选项
     */
    void removeOption(Long optionId);

    /**
     * 校验规格选项 id 列表合法，并返回对应的选项（按组排序）
     */
    List<SpecOption> resolveOptions(String specOptionIds);

    /**
     * 计算规格总加价
     */
    java.math.BigDecimal sumExtraPrice(List<SpecOption> options);

    /**
     * 生成规格文本，如 大杯/冰/五分糖
     */
    String buildSpecText(List<SpecOption> options);
}
