package com.familygrowth.nutrition.controller;
import com.familygrowth.common.api.*;import com.familygrowth.nutrition.dto.NutritionRequests.*;import com.familygrowth.nutrition.entity.*;import com.familygrowth.nutrition.enums.*;import com.familygrowth.nutrition.service.*;import jakarta.validation.Valid;import lombok.RequiredArgsConstructor;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v1/admin/nutrition") @RequiredArgsConstructor @PreAuthorize("hasAnyAuthority('SUPER_ADMIN','SYSTEM_ADMIN')")
public class NutritionAdminController {private final FoodCatalogService catalog;private final DriEngine dri;
 @GetMapping("/nutrients")public ApiResponse<List<NutrientDefinition>> nutrients(){return ApiResponse.success(catalog.definitions());}
 @GetMapping("/foods")public ApiResponse<PageResponse<FoodItem>> foods(@RequestParam(required=false)String q,@RequestParam(required=false)FoodCategory category,@RequestParam(required=false)FoodType foodType,@RequestParam(defaultValue="1")long page,@RequestParam(defaultValue="20")long size){return ApiResponse.success(catalog.search(q,category,foodType,page,size,true));}
 @GetMapping("/foods/{id}")public ApiResponse<FoodCatalogService.FoodDetail> food(@PathVariable long id){return ApiResponse.success(catalog.food(id));}
 @PostMapping("/foods")public ApiResponse<FoodCatalogService.FoodDetail> food(@Valid @RequestBody Food r){return ApiResponse.success(catalog.saveFood(null,r));}
 @PutMapping("/foods/{id}")public ApiResponse<FoodCatalogService.FoodDetail> food(@PathVariable long id,@Valid @RequestBody Food r){return ApiResponse.success(catalog.saveFood(id,r));}
 @GetMapping("/supplements")public ApiResponse<PageResponse<SupplementProduct>> supplements(@RequestParam(required=false)String q,@RequestParam(defaultValue="1")long page,@RequestParam(defaultValue="20")long size){return ApiResponse.success(catalog.supplements(q,page,size,true));}
 @GetMapping("/supplements/{id}")public ApiResponse<FoodCatalogService.SupplementDetail> supplement(@PathVariable long id){return ApiResponse.success(catalog.supplement(id));}
 @PostMapping("/supplements")public ApiResponse<FoodCatalogService.SupplementDetail> supplement(@Valid @RequestBody Supplement r){return ApiResponse.success(catalog.saveSupplement(null,r));}
 @PutMapping("/supplements/{id}")public ApiResponse<FoodCatalogService.SupplementDetail> supplement(@PathVariable long id,@Valid @RequestBody Supplement r){return ApiResponse.success(catalog.saveSupplement(id,r));}
 @GetMapping("/dri/standards")public ApiResponse<List<NutritionReferenceStandard>> standards(){return ApiResponse.success(dri.standards());}
 @GetMapping("/dri/standards/{id}")public ApiResponse<List<NutritionDriReference>> dri(@PathVariable long id){return ApiResponse.success(dri.rows(id));}
}
