package com.coffee.controller;

import com.coffee.common.Result;
import com.coffee.dto.SpecOptionDTO;
import com.coffee.entity.SpecGroup;
import com.coffee.entity.SpecOption;
import com.coffee.security.RequiresRole;
import com.coffee.service.SpecService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/specs")
public class SpecController {

    private final SpecService specService;

    public SpecController(SpecService specService) {
        this.specService = specService;
    }

    /**
     * 查询规格组及选项（顾客选规格、管理端渲染都用它）
     */
    @GetMapping("/groups")
    public Result<List<Map<String, Object>>> groups() {
        Map<SpecGroup, List<SpecOption>> data = specService.listGroupsWithOptions();
        List<Map<String, Object>> result = new ArrayList<>();
        data.forEach((group, options) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("group", group);
            item.put("options", options);
            result.add(item);
        });
        return Result.success(result);
    }

    @RequiresRole("ADMIN")
    @PostMapping("/options/save")
    public Result<Void> saveOption(@Valid @RequestBody SpecOptionDTO dto) {
        specService.saveOption(dto);
        return Result.success();
    }

    @RequiresRole("ADMIN")
    @DeleteMapping("/options/{id}")
    public Result<Void> removeOption(@PathVariable Long id) {
        specService.removeOption(id);
        return Result.success();
    }
}
