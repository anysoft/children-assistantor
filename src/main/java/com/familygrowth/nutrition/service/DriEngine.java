package com.familygrowth.nutrition.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.children.entity.Child;
import com.familygrowth.growth.calculator.ChildAgeCalculator;
import com.familygrowth.nutrition.entity.*;
import com.familygrowth.nutrition.enums.ReferenceType;
import com.familygrowth.nutrition.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service @RequiredArgsConstructor
public class DriEngine {
    private final NutritionReferenceStandardMapper standards;
    private final NutritionDriReferenceMapper references;
    private final ChildNutritionTargetMapper targets;
    private final ChildAgeCalculator ages;
    public record Reference(BigDecimal target, ReferenceType type, BigDecimal upperLimit, boolean custom, String sourceUrl, String standardCode) { }
    public List<NutritionReferenceStandard> standards() {return standards.selectList(new LambdaQueryWrapper<NutritionReferenceStandard>().eq(NutritionReferenceStandard::getStatus,"ACTIVE"));}
    public List<NutritionDriReference> rows(long standardId) {return references.selectList(new LambdaQueryWrapper<NutritionDriReference>().eq(NutritionDriReference::getStandardId,standardId).eq(NutritionDriReference::getStatus,"ACTIVE").orderByAsc(NutritionDriReference::getAgeMinMonths).orderByAsc(NutritionDriReference::getNutrientId));}
    public Map<Long,Reference> resolve(Child child,LocalDate date) {
        long months=ages.calculate(child.getBirthday(),date).totalMonths();
        var standard=standards().stream().filter(s->s.getStandardCode().equals("CHINA_DRI_2023")).findFirst().orElse(null);
        var refs=standard==null?List.<NutritionDriReference>of():references.selectList(new LambdaQueryWrapper<NutritionDriReference>()
                .eq(NutritionDriReference::getStandardId,standard.getId()).eq(NutritionDriReference::getStatus,"ACTIVE")
                .le(NutritionDriReference::getAgeMinMonths,months).gt(NutritionDriReference::getAgeMaxMonths,months));
        var custom=targets.selectList(new LambdaQueryWrapper<ChildNutritionTarget>().eq(ChildNutritionTarget::getChildId,child.getId()).eq(ChildNutritionTarget::getStatus,"ACTIVE")
                .le(ChildNutritionTarget::getValidFrom,date).and(w->w.isNull(ChildNutritionTarget::getValidTo).or().ge(ChildNutritionTarget::getValidTo,date)).orderByDesc(ChildNutritionTarget::getValidFrom).orderByDesc(ChildNutritionTarget::getId));
        return match(refs,custom,child.getGender()==null?"UNKNOWN":child.getGender().name(),standard==null?null:standard.getStandardCode());
    }
    public static Map<Long,Reference> match(List<NutritionDriReference> rows,List<ChildNutritionTarget> custom,String gender,String code) {
        Map<Long,Reference> result=new HashMap<>();
        var eligible=rows.stream().filter(r->"BOTH".equals(r.getGender())||r.getGender().equals(gender)&&!"UNKNOWN".equals(gender)).toList();
        Set<Long> ids=new HashSet<>();eligible.forEach(r->ids.add(r.getNutrientId()));custom.forEach(t->ids.add(t.getNutrientId()));
        for(long id:ids){
            var nutrient=eligible.stream().filter(r->r.getNutrientId()==id).toList();
            var target=nutrient.stream().filter(r->Set.of(ReferenceType.RNI,ReferenceType.AI,ReferenceType.ENERGY_REFERENCE).contains(r.getReferenceType()))
                    .min(Comparator.comparingInt((NutritionDriReference r)->r.getGender().equals(gender)?0:1).thenComparingInt(r->r.getReferenceType()==ReferenceType.RNI?0:1)).orElse(null);
            var ul=nutrient.stream().filter(r->r.getReferenceType()==ReferenceType.UL).map(NutritionDriReference::getReferenceValue).min(BigDecimal::compareTo).orElse(null);
            var override=custom.stream().filter(t->t.getNutrientId()==id).findFirst().orElse(null);
            result.put(id,new Reference(override==null?target==null?null:target.getReferenceValue():override.getTargetValue(),override==null?target==null?null:target.getReferenceType():override.getTargetType(),ul,override!=null,target==null?null:target.getSourceUrl(),code));
        }
        return result;
    }
}
