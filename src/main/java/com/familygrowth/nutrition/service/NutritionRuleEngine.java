package com.familygrowth.nutrition.service;

import com.familygrowth.alert.enums.*;
import com.familygrowth.nutrition.dto.NutritionViews.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.*;

@Component @RequiredArgsConstructor
public class NutritionRuleEngine {
    private final NutritionProperties properties;
    public record NutritionAlertCandidate(AlertType type,AlertLevel level,String nutrientCode,String title,String content) { }
    private static final Map<String,AlertType> LOW=Map.of("ENERGY_KCAL",AlertType.NUTRITION_ENERGY_LOW,"PROTEIN_G",AlertType.NUTRITION_PROTEIN_LOW,"CALCIUM_MG",AlertType.NUTRITION_CALCIUM_LOW,"VITAMIN_D_UG",AlertType.NUTRITION_VITAMIN_D_LOW,"IRON_MG",AlertType.NUTRITION_IRON_LOW,"ZINC_MG",AlertType.NUTRITION_ZINC_LOW,"IODINE_UG",AlertType.NUTRITION_IODINE_LOW);
    public List<NutritionAlertCandidate> evaluate(Day day,Week week) {
        if(!properties.isAlertsEnabled())return List.of();
        var result=new ArrayList<NutritionAlertCandidate>();
        for(var n:day.nutrients())if(n.upperLimit()!=null&&n.actual()!=null&&n.actual().compareTo(n.upperLimit())>0&&n.coverage().compareTo(properties.getMinimumCoverage())>=0)
            result.add(new NutritionAlertCandidate(AlertType.NUTRITION_SUPPLEMENT_OVER_UL,AlertLevel.WARNING,n.code(),n.name()+"摄入记录超过 UL","记录的食物与补充剂合计超过当前年龄参考的可耐受最高摄入水平，请核对剂量；如长期如此，建议咨询专业人员。"));
        for(var n:week.nutrients())if(LOW.containsKey(n.code())&&n.validDays()>=properties.getMinimumValidDays()&&n.averageCompletion()!=null&&n.averageCompletion().compareTo(properties.getLowCompletionPercent())<0&&n.coverage()!=null&&n.coverage().compareTo(properties.getMinimumCoverage())>=0)
            result.add(new NutritionAlertCandidate(LOW.get(n.code()),AlertLevel.NOTICE,n.code(),"近期"+n.name()+"摄入记录偏低","最近7天有 "+n.validDays()+" 天有效记录，平均摄入低于参考目标。这不是缺乏诊断；请核对完整性，长期如此可咨询专业人员。"));
        return result;
    }
}
