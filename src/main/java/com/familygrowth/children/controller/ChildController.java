package com.familygrowth.children.controller;

import com.familygrowth.children.dto.ChildRequest;
import com.familygrowth.children.entity.Child;
import com.familygrowth.children.service.ChildService;
import com.familygrowth.common.api.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Children")
@RestController
@RequestMapping("/api/v1/children")
@RequiredArgsConstructor
public class ChildController {
    private final ChildService service;
    @Operation(summary = "创建儿童档案") @PostMapping public ApiResponse<Child> create(@Valid @RequestBody ChildRequest r) { return ApiResponse.success(service.create(r)); }
    @Operation(summary = "修改儿童档案") @PutMapping("/{id}") public ApiResponse<Child> update(@PathVariable long id, @Valid @RequestBody ChildRequest r) { return ApiResponse.success(service.update(id, r)); }
    @Operation(summary = "查询儿童档案") @GetMapping("/{id}") public ApiResponse<Child> get(@PathVariable long id) { return ApiResponse.success(service.getAuthorized(id)); }
    @Operation(summary = "分页查询儿童") @GetMapping public ApiResponse<PageResponse<Child>> list(
            @RequestParam(required=false) String name, @RequestParam(required=false) String status,
            @RequestParam(required=false) Long familyId, @RequestParam(defaultValue="1") long page,
            @RequestParam(defaultValue="20") long size) { return ApiResponse.success(service.list(name,status,familyId,page,size)); }
    @Operation(summary = "逻辑删除儿童") @DeleteMapping("/{id}") public ApiResponse<Void> delete(@PathVariable long id) { service.delete(id); return ApiResponse.success(); }
}
