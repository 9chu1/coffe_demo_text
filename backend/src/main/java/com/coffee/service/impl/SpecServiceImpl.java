package com.coffee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.coffee.common.BusinessException;
import com.coffee.dto.SpecOptionDTO;
import com.coffee.entity.SpecGroup;
import com.coffee.entity.SpecOption;
import com.coffee.mapper.SpecGroupMapper;
import com.coffee.mapper.SpecOptionMapper;
import com.coffee.service.SpecService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SpecServiceImpl extends ServiceImpl<SpecGroupMapper, SpecGroup> implements SpecService {

    private final SpecOptionMapper specOptionMapper;

    public SpecServiceImpl(SpecOptionMapper specOptionMapper) {
        this.specOptionMapper = specOptionMapper;
    }

    @Override
    public Map<SpecGroup, List<SpecOption>> listGroupsWithOptions() {
        List<SpecGroup> groups = this.list(new LambdaQueryWrapper<SpecGroup>()
                .orderByAsc(SpecGroup::getSort));
        List<SpecOption> options = specOptionMapper.selectList(new LambdaQueryWrapper<SpecOption>()
                .eq(SpecOption::getStatus, 1)
                .orderByAsc(SpecOption::getGroupId)
                .orderByAsc(SpecOption::getSort));
        Map<SpecGroup, List<SpecOption>> result = new LinkedHashMap<>();
        for (SpecGroup group : groups) {
            List<SpecOption> inGroup = options.stream()
                    .filter(o -> o.getGroupId().equals(group.getId()))
                    .toList();
            result.put(group, inGroup);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveOption(SpecOptionDTO dto) {
        if (this.getById(dto.getGroupId()) == null) {
            throw new BusinessException("规格组不存在");
        }
        if (dto.getExtraPrice() == null || dto.getExtraPrice().signum() < 0) {
            throw new BusinessException("规格加价不能小于 0 元");
        }
        if (dto.getStatus() == null || (dto.getStatus() != 0 && dto.getStatus() != 1)) {
            throw new BusinessException("规格选项状态不合法");
        }
        SpecOption option;
        if (dto.getId() == null) {
            option = new SpecOption();
        } else {
            option = specOptionMapper.selectById(dto.getId());
            if (option == null) {
                throw new BusinessException("规格选项不存在");
            }
        }
        option.setGroupId(dto.getGroupId());
        option.setName(dto.getName() == null ? null : dto.getName().trim());
        option.setExtraPrice(dto.getExtraPrice());
        option.setSort(dto.getSort());
        option.setStatus(dto.getStatus());
        if (dto.getId() == null) {
            specOptionMapper.insert(option);
        } else {
            specOptionMapper.updateById(option);
        }
    }

    @Override
    public void removeOption(Long optionId) {
        specOptionMapper.deleteById(optionId);
    }

    @Override
    public List<SpecOption> resolveOptions(String specOptionIds) {
        if (specOptionIds == null || specOptionIds.isBlank()) {
            throw new BusinessException("请选择完整规格");
        }
        String[] parts = specOptionIds.split(",");
        List<SpecOption> options = new ArrayList<>();
        for (String part : parts) {
            Long id;
            try {
                id = Long.parseLong(part.trim());
            } catch (NumberFormatException e) {
                throw new BusinessException("规格参数不合法");
            }
            SpecOption option = specOptionMapper.selectById(id);
            if (option == null || option.getStatus() == null || option.getStatus() == 0) {
                throw new BusinessException("所选规格已停用，请重新选择");
            }
            options.add(option);
        }
        // 每个规格组必须恰好选择一个选项
        long groupCount = options.stream().map(SpecOption::getGroupId).distinct().count();
        long totalGroups = this.count();
        if (options.size() != groupCount || groupCount != totalGroups) {
            throw new BusinessException("请为每个规格组各选择一个选项");
        }
        // 按组排序，保证文本与加价顺序稳定
        Map<Long, Integer> groupSort = new LinkedHashMap<>();
        this.list(new LambdaQueryWrapper<SpecGroup>().orderByAsc(SpecGroup::getSort))
                .forEach(g -> groupSort.put(g.getId(), g.getSort()));
        options.sort((a, b) -> groupSort.get(a.getGroupId()).compareTo(groupSort.get(b.getGroupId())));
        return options;
    }

    @Override
    public BigDecimal sumExtraPrice(List<SpecOption> options) {
        return options.stream()
                .map(o -> o.getExtraPrice() == null ? BigDecimal.ZERO : o.getExtraPrice())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public String buildSpecText(List<SpecOption> options) {
        return String.join("/", options.stream().map(SpecOption::getName).toList());
    }
}
