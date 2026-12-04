package com.familygrowth.nutrition.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.*;
import com.familygrowth.nutrition.calculator.NutritionCalculator;
import com.familygrowth.nutrition.dto.NutritionRequests.*;
import com.familygrowth.nutrition.entity.*;
import com.familygrowth.nutrition.enums.*;
import com.familygrowth.nutrition.mapper.*;
import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.math.BigDecimal;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.enums.ChildAction;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class FoodCatalogService {
    private final FoodItemMapper foods;
    private final FoodNutrientValueMapper nutrients;
    private final FoodServingMapper servings;
    private final FoodPreparationRuleMapper preparations;
    private final NutrientDefinitionMapper definitions;
    private final SupplementProductMapper supplements;
    private final SupplementNutrientValueMapper supplementValues;
    private final NutritionMaintenanceMapper maintenance;
    private final AuditService audit;
    private final ChildPermissionService permissions;

    public record FoodDetail(FoodItem food, List<FoodNutrientValue> nutrients, List<FoodServing> servings, List<FoodPreparationRule> preparations) {
        public FoodServing servingFor(InputUnit unit, Long id) {
            if (unit == InputUnit.PIECE) {
                return servings.stream().filter(s -> "PIECE".equalsIgnoreCase(s.getServingUnit()) || "个".equals(s.getServingUnit()))
                        .filter(s -> id == null || id.equals(s.getId()))
                        .min(java.util.Comparator.comparing(FoodServing::getId)).orElse(null);
            }
            if (id == null) return null;
            return servings.stream().filter(s -> id.equals(s.getId())).findFirst()
                    .orElseThrow(() -> new BusinessException("份量不属于该食品"));
        }
    }
    public record SupplementDetail(SupplementProduct product, List<SupplementNutrientValue> nutrients) { }
    public List<NutrientDefinition> definitions() { return definitions.selectList(new LambdaQueryWrapper<NutrientDefinition>().eq(NutrientDefinition::getStatus,"ACTIVE").orderByAsc(NutrientDefinition::getSortOrder)); }
    public Map<Long,NutrientDefinition> definitionMap() { return definitions().stream().collect(Collectors.toMap(NutrientDefinition::getId, Function.identity())); }
    public PageResponse<FoodItem> search(String q, FoodCategory category, FoodType type, long page, long size, boolean admin) {
        return search(null,q,category,type,page,size,admin);
    }
    public PageResponse<FoodItem> search(Long childId, String q, FoodCategory category, FoodType type, long page, long size, boolean admin) {
        if (childId != null) permissions.require(childId, ChildAction.VIEW_NUTRITION);
        paging(page,size);
        return PageResponse.of(foods.selectPage(Page.of(page,size), new LambdaQueryWrapper<FoodItem>()
                .and(w -> w.isNull(FoodItem::getOwnerChildId).or(childId != null, x -> x.eq(FoodItem::getOwnerChildId, childId)))
                .eq(!admin,FoodItem::getStatus,"ACTIVE").eq(category!=null,FoodItem::getFoodCategory,category).eq(type!=null,FoodItem::getFoodType,type)
                .and(q!=null&&!q.isBlank(), w->w.like(FoodItem::getNameCn,q).or().like(FoodItem::getNameEn,q).or().like(FoodItem::getBrandName,q).or().eq(FoodItem::getBarcode,q))
                .orderByAsc(FoodItem::getNameCn).orderByAsc(FoodItem::getId)));
    }
    @Transactional(readOnly=true) public FoodDetail food(long id) { var food = required(foods.selectById(id),id); checkAccess(food); return detail(food); }
    public FoodDetail lockFood(long id) {
        var food=required(foods.selectOne(new LambdaQueryWrapper<FoodItem>().eq(FoodItem::getId,id).last("FOR UPDATE")),id);
        if(!"ACTIVE".equals(food.getStatus()))throw new BusinessException("食品已停用");
        checkAccess(food);
        return detail(food);
    }
    public Map<Long,FoodDetail> lockFoods(Collection<Long> ids) {
        if(ids.isEmpty())return Map.of();
        var locked=foods.selectList(new LambdaQueryWrapper<FoodItem>().in(FoodItem::getId,ids).last("FOR UPDATE"));
        if(locked.size()!=new HashSet<>(ids).size()||locked.stream().anyMatch(f->!"ACTIVE".equals(f.getStatus())))throw new BusinessException("食品不存在或已停用");
        locked.forEach(this::checkAccess);
        var nutrientRows=nutrients.selectList(new LambdaQueryWrapper<FoodNutrientValue>().in(FoodNutrientValue::getFoodId,ids));
        var servingRows=servings.selectList(new LambdaQueryWrapper<FoodServing>().in(FoodServing::getFoodId,ids));
        var preparationRows=preparations.selectList(new LambdaQueryWrapper<FoodPreparationRule>().in(FoodPreparationRule::getFoodId,ids));
        return locked.stream().collect(Collectors.toMap(FoodItem::getId,f->new FoodDetail(f,
                nutrientRows.stream().filter(n->n.getFoodId().equals(f.getId())).toList(),
                servingRows.stream().filter(s->s.getFoodId().equals(f.getId())).toList(),
                preparationRows.stream().filter(p->p.getFoodId().equals(f.getId())).toList())));
    }
    private void checkAccess(FoodItem food) {
        if (food.getOwnerChildId() != null) permissions.require(food.getOwnerChildId(), ChildAction.VIEW_NUTRITION);
    }

    @Transactional
    public FoodDetail createFamilyFood(long childId, String name, BigDecimal grams) {
        permissions.require(childId, ChildAction.MANAGE_NUTRITION);
        FoodItem food = new FoodItem();
        food.setOwnerChildId(childId);
        food.setFoodCode("FAMILY_" + UUID.randomUUID());
        food.setNameCn(name.strip());
        food.setFoodType(FoodType.HOMEMADE);
        food.setFoodCategory(FoodCategory.OTHER);
        food.setDefaultBasisType(NutritionBasisType.PER_100_G);
        food.setDefaultBasisAmount(NutritionCalculator.HUNDRED);
        food.setVersionLabel("1");
        food.setDataSource("USER_ENTERED");
        food.setVerified(false);
        food.setStatus("ACTIVE");
        foods.insert(food);
        FoodServing piece = new FoodServing();
        piece.setFoodId(food.getId());
        piece.setServingName("1 个");
        piece.setServingUnit("PIECE");
        piece.setGramsEquivalent(grams);
        piece.setDataQuality(DataQuality.USER_ENTERED);
        piece.setIsDefault(true);
        piece.setStatus("ACTIVE");
        servings.insert(piece);
        audit.record("CREATE_FOOD", "FOOD", food.getId(), childId, null);
        return new FoodDetail(food, List.of(), List.of(piece), List.of());
    }
    private FoodDetail detail(FoodItem f) { return new FoodDetail(f,nutrients.selectList(new LambdaQueryWrapper<FoodNutrientValue>().eq(FoodNutrientValue::getFoodId,f.getId())),servings.selectList(new LambdaQueryWrapper<FoodServing>().eq(FoodServing::getFoodId,f.getId())),preparations.selectList(new LambdaQueryWrapper<FoodPreparationRule>().eq(FoodPreparationRule::getFoodId,f.getId()))); }
    @Transactional public FoodDetail saveFood(Long id, Food r) {
        var f=id==null?new FoodItem():required(foods.selectOne(new LambdaQueryWrapper<FoodItem>().eq(FoodItem::getId,id).last("FOR UPDATE")),id);
        var defs=definitionMap();Set<String> keys=new HashSet<>();
        for(var n:r.nutrients()) { validateNutrient(defs,n.nutrientId()); if(!keys.add(n.nutrientId()+":"+n.basisType()))throw new BusinessException("同一营养素及基准不能重复"); validateBasis(n.basisType(),n.basisAmount()); }
        validateBasis(r.defaultBasisType(),r.defaultBasisAmount());
        if(r.servings().stream().filter(Serving::isDefault).count()>1||r.preparations().stream().filter(Preparation::isDefault).count()>1)throw new BusinessException("默认份量或冲调规则只能有一个");
        f.setFoodCode(r.foodCode());f.setNameCn(r.nameCn());f.setNameEn(r.nameEn());f.setFoodCategory(r.foodCategory());f.setFoodType(r.foodType());f.setBrandName(r.brandName());f.setBarcode(r.barcode());f.setDescription(r.description());f.setDefaultBasisType(r.defaultBasisType());f.setDefaultBasisAmount(r.defaultBasisAmount());f.setEdiblePortionPercent(r.ediblePortionPercent());f.setDataSource(r.dataSource());f.setDataSourceVersion(r.dataSourceVersion());f.setVersionLabel(r.versionLabel());f.setVerified(r.verified());f.setStatus(r.status()==null?"ACTIVE":r.status());
        if(id==null)foods.insert(f);else foods.updateById(f);
        maintenance.foodNutrients(f.getId());maintenance.foodServings(f.getId());maintenance.foodPreparations(f.getId());
        for(var n:r.nutrients()) { var d=defs.get(n.nutrientId());var row=new FoodNutrientValue();row.setFoodId(f.getId());row.setNutrientId(n.nutrientId());row.setAmount(NutritionCalculator.normalize(d.getNutrientCode(),d.getDefaultUnit(),n.amount(),n.unit()));row.setBasisType(n.basisType());row.setBasisAmount(n.basisAmount());row.setDataQuality(n.dataQuality());row.setDataSource(n.dataSource()==null?r.dataSource():n.dataSource());row.setStatus("ACTIVE");nutrients.insert(row); }
        for(var s:r.servings()) { var row=new FoodServing();row.setFoodId(f.getId());row.setServingName(s.servingName());row.setServingUnit(s.servingUnit());row.setGramsEquivalent(s.gramsEquivalent());row.setMlEquivalent(s.mlEquivalent());row.setIsDefault(s.isDefault());row.setDataQuality(s.dataQuality());row.setSortOrder(0);row.setStatus("ACTIVE");servings.insert(row); }
        for(var p:r.preparations()) {var row=new FoodPreparationRule();row.setFoodId(f.getId());row.setPowderGrams(p.powderGrams());row.setWaterMl(p.waterMl());row.setPreparedVolumeMl(p.preparedVolumeMl());row.setRuleDescription(p.ruleDescription());row.setIsDefault(p.isDefault());row.setStatus("ACTIVE");preparations.insert(row);}
        audit.record(id==null?"CREATE_FOOD":"UPDATE_FOOD","FOOD",f.getId(),null,"version="+r.versionLabel());return detail(f);
    }
    public PageResponse<SupplementProduct> supplements(String q,long page,long size,boolean admin) {
        paging(page,size);return PageResponse.of(supplements.selectPage(Page.of(page,size),new LambdaQueryWrapper<SupplementProduct>().eq(!admin,SupplementProduct::getStatus,"ACTIVE").and(q!=null&&!q.isBlank(),w->w.like(SupplementProduct::getProductName,q).or().like(SupplementProduct::getBrandName,q).or().eq(SupplementProduct::getBarcode,q)).orderByAsc(SupplementProduct::getProductName)));
    }
    @Transactional(readOnly=true) public SupplementDetail supplement(long id) {return supplementDetail(required(supplements.selectById(id),id));}
    public SupplementDetail lockSupplement(long id) {var p=required(supplements.selectOne(new LambdaQueryWrapper<SupplementProduct>().eq(SupplementProduct::getId,id).last("FOR UPDATE")),id);if(!"ACTIVE".equals(p.getStatus()))throw new BusinessException("补充剂已停用");return supplementDetail(p);}
    private SupplementDetail supplementDetail(SupplementProduct p) {return new SupplementDetail(p,supplementValues.selectList(new LambdaQueryWrapper<SupplementNutrientValue>().eq(SupplementNutrientValue::getSupplementProductId,p.getId())));}
    @Transactional public SupplementDetail saveSupplement(Long id,Supplement r) {
        var p=id==null?new SupplementProduct():required(supplements.selectOne(new LambdaQueryWrapper<SupplementProduct>().eq(SupplementProduct::getId,id).last("FOR UPDATE")),id);
        var defs=definitionMap();Set<Long> keys=new HashSet<>();for(var n:r.nutrients()){validateNutrient(defs,n.nutrientId());if(!keys.add(n.nutrientId()))throw new BusinessException("营养成分不能重复");}
        p.setBrandName(r.brandName());p.setProductName(r.productName());p.setProductType(r.productType());p.setBarcode(r.barcode());p.setServingDescription(r.servingDescription());p.setVersionLabel(r.versionLabel());p.setDataSource(r.dataSource());p.setStatus(r.status()==null?"ACTIVE":r.status());
        if(id==null)supplements.insert(p);else supplements.updateById(p);maintenance.supplementNutrients(p.getId());
        for(var n:r.nutrients()){var d=defs.get(n.nutrientId());var row=new SupplementNutrientValue();row.setSupplementProductId(p.getId());row.setNutrientId(n.nutrientId());row.setAmountPerServing(NutritionCalculator.normalize(d.getNutrientCode(),d.getDefaultUnit(),n.amount(),n.unit()));row.setUnit(d.getDefaultUnit());row.setLabelValue(n.amount());row.setLabelUnit(n.unit());row.setDataQuality(n.dataQuality());row.setStatus("ACTIVE");supplementValues.insert(row);}
        audit.record(id==null?"CREATE_SUPPLEMENT":"UPDATE_SUPPLEMENT","SUPPLEMENT_PRODUCT",p.getId(),null,"version="+r.versionLabel());return supplementDetail(p);
    }
    public static void validateNutrient(Map<Long,NutrientDefinition> definitions,long id){if(!definitions.containsKey(id))throw new BusinessException("未知营养素");}
    private static void validateBasis(NutritionBasisType type,java.math.BigDecimal amount){NutritionCalculator.positive(amount);if(type!=NutritionBasisType.PER_SERVING&&amount.compareTo(NutritionCalculator.HUNDRED)!=0)throw new BusinessException("每100克/毫升的基准量必须为100");}
    public static void paging(long page,long size){if(page<1||size<1||size>100)throw new BusinessException("分页参数无效");}
    private static <T>T required(T value,long id){if(value==null)throw new ResourceNotFoundException("营养资源",id);return value;}
}
