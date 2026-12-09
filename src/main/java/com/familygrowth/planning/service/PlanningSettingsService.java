package com.familygrowth.planning.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.nutrition.enums.MealType;
import com.familygrowth.planning.enums.RecipeType;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PlanningSettingsService {
    public enum Group { GRAIN,TUBER,PORK,BEEF,LAMB,CHICKEN,DUCK,FISH,SEAFOOD,EGG,SOY,LEGUME,DAIRY,
        LEAFY_VEGETABLE,ROOT_VEGETABLE,OTHER_VEGETABLE,FRUIT,NUT,OTHER }
    public enum Weekend { SKIP_LUNCH,AUTO_GENERATE_LUNCH,USE_EXISTING_LUNCH }
    public record Settings(Map<MealType,List<Set<RecipeType>>> templates,
                           @Min(2) @Max(8) Integer maxItems,@Positive Integer weeklyRepeat,
                           @Positive Integer maxCookMinutes,Set<Long> favoriteRecipes,Set<Long> excludedRecipes,
                           Boolean allowFoodSupplements,Boolean repeatStaples,Boolean repeatDairy,Boolean repeatEgg,
                           Boolean rotatePrimary,Boolean rotateProtein,Weekend weekend,
                           Map<Long,Group> foodGroups, Set<Long> repeatRecipeExceptions,Set<Long> repeatFoodExceptions,Set<Group> repeatGroupExceptions,Map<String,@Min(0) @Max(100) Integer> weights) {
        public Settings {
            templates=templates==null?Map.of():Map.copyOf(templates);
            maxItems=Objects.requireNonNullElse(maxItems,5); weeklyRepeat=Objects.requireNonNullElse(weeklyRepeat,2);
            favoriteRecipes=favoriteRecipes==null?Set.of():Set.copyOf(favoriteRecipes);
            excludedRecipes=excludedRecipes==null?Set.of():Set.copyOf(excludedRecipes);
            weekend=Objects.requireNonNullElse(weekend,Weekend.USE_EXISTING_LUNCH);
            foodGroups=foodGroups==null?Map.of():Map.copyOf(foodGroups);
            repeatRecipeExceptions=repeatRecipeExceptions==null?Set.of():Set.copyOf(repeatRecipeExceptions);
            repeatFoodExceptions=repeatFoodExceptions==null?Set.of():Set.copyOf(repeatFoodExceptions);
            repeatGroupExceptions=repeatGroupExceptions==null?Set.of():Set.copyOf(repeatGroupExceptions);
            weights=weights==null?Map.of():Map.copyOf(weights);
            for(var slots:templates.values()) if(slots==null || slots.size()<2 || slots.size()>maxItems ||
                    slots.stream().anyMatch(s->s==null || s.isEmpty())) throw new IllegalArgumentException("模板需要 2 至最大菜品数个非空角色");
        }
        int weight(String name,int fallback){return weights.getOrDefault(name,fallback);}
    }
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final ChildPermissionService permissions;
    public Settings get(long child){
        permissions.require(child, ChildAction.VIEW_MEAL_PLAN);
        var rows=db.queryForList("SELECT composition_settings FROM child_meal_plan_setting WHERE child_id=? AND deleted=0",String.class,child);
        return json.readValue(rows.isEmpty() || rows.getFirst()==null?"{}":rows.getFirst(),Settings.class);
    }
    public Settings save(long child,Settings settings){
        permissions.require(child,ChildAction.MANAGE_MEAL_PLAN);
        db.update("""
                INSERT INTO child_meal_plan_setting(id,child_id,composition_settings) VALUES(?,?,?)
                ON DUPLICATE KEY UPDATE composition_settings=VALUES(composition_settings),deleted=0
                """,IdWorker.getId(),child,json.writeValueAsString(settings));
        return settings;
    }
}
