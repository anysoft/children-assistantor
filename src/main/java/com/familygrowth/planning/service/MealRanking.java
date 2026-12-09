package com.familygrowth.planning.service;

import com.familygrowth.nutrition.service.DriEngine;
import com.familygrowth.planning.entity.Recipe;
import com.familygrowth.planning.enums.RecipeType;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.*;

final class MealRanking {
    private record Nutrient(long id,double amount,double coverage) {}
    private record Primary(long id,String group) {}
    private final Map<Long,List<Primary>> primary=new HashMap<>();
    private final Map<Long,List<Nutrient>> nutrients=new HashMap<>();
    private final Map<Long,Integer> preferences=new HashMap<>();
    private final PlanningSettingsService.Settings settings;
    MealRanking(JdbcTemplate db,long child,List<Recipe> recipes,PlanningSettingsService.Settings settings){
        this.settings=settings;
        db.query("""
                SELECT i.recipe_id,SUM(CASE WHEN p.preference_type='DISLIKE' THEN -1 ELSE 1 END * COALESCE(p.preference_level,1))
                FROM recipe_ingredient i JOIN food_item f ON f.id=i.food_id
                JOIN child_food_preference p ON p.child_id=? AND p.deleted=0 AND (p.food_id=f.id OR p.food_category=f.food_category)
                WHERE i.deleted=0 AND p.preference_type IN ('LIKE','FAVORITE','DISLIKE') GROUP BY i.recipe_id
                """,rs->{preferences.put(rs.getLong(1),rs.getInt(2));},child);
        for(var recipe:recipes){
            var id=recipe.getId();
            primary.put(id,db.query("""
                    SELECT i.food_id,COALESCE(f.planning_group,f.food_category) food_group FROM recipe_ingredient i
                    JOIN food_item f ON f.id=i.food_id WHERE i.recipe_id=? AND i.deleted=0 AND
                    (i.ingredient_role='PRIMARY' OR (i.ingredient_role='UNKNOWN' AND f.food_category NOT IN ('OIL','OTHER')
                      AND i.grams_equivalent>0 AND i.grams_equivalent >= 0.25 *
                      (SELECT SUM(j.grams_equivalent) FROM recipe_ingredient j WHERE j.recipe_id=i.recipe_id AND j.deleted=0)))
                    """,(r,n)->new Primary(r.getLong(1),settings.foodGroups().containsKey(r.getLong(1))?settings.foodGroups().get(r.getLong(1)).name():r.getString(2)),id));
            nutrients.put(id,db.query("SELECT nutrient_id,amount_per_serving,coverage_percent FROM recipe_nutrition_value WHERE recipe_id=? AND deleted=0 AND amount_per_serving IS NOT NULL",
                    (r,n)->new Nutrient(r.getLong(1),r.getDouble(2),r.getDouble(3)/100),id));
        }
    }
    double cost(Recipe r,Set<Long> today,Map<Long,Integer> usage,Map<Long,DriEngine.Reference> targets,
                Map<Long,Double> knownIntake,com.familygrowth.planning.dto.PlanningRequests.Generate options){
        long id=r.getId();
        var parts=primary.getOrDefault(id,List.of());
        boolean exempt=settings.repeatRecipeExceptions().contains(id) || parts.stream().anyMatch(p->settings.repeatFoodExceptions().contains(p.id)
                || settings.repeatGroupExceptions().stream().anyMatch(g->g.name().equals(p.group))) || r.getRecipeType()==RecipeType.STAPLE && !Boolean.FALSE.equals(settings.repeatStaples())
                || parts.stream().anyMatch(p->p.group.equals("EGG") && !Boolean.FALSE.equals(settings.repeatEgg())
                        || Set.of("MILK","DAIRY").contains(p.group) && !Boolean.FALSE.equals(settings.repeatDairy()));
        int repeats=Boolean.FALSE.equals(options.considerWeeklyVariety())?0:usage.getOrDefault(id,0);
        double score=exempt?0:(today.contains(id) && !Boolean.FALSE.equals(options.avoidSameDayRecipeRepeat())?settings.weight("sameDay",40):0)
                +settings.weight("weekly",6)*(repeats+Math.max(0,repeats-settings.weeklyRepeat()+1));
        for(long other:today) for(var a:parts) for(var b:primary.getOrDefault(other,List.of())){
            if(!Boolean.FALSE.equals(options.avoidPrimaryIngredientRepeat()) && !exempt && a.id==b.id && !Boolean.FALSE.equals(settings.rotatePrimary())) score+=settings.weight("primary",8);
            if(!exempt && a.group.equals(b.group) && Set.of("BEEF","PORK","CHICKEN","DUCK","LAMB","FISH","SEAFOOD","POULTRY","MEAT").contains(a.group)
                    && !Boolean.FALSE.equals(settings.rotateProtein())) score+=settings.weight("protein",5);
        }
        score-=settings.weight("preference",2)*preferences.getOrDefault(id,0);
        if(settings.favoriteRecipes().contains(id)) score-=settings.weight("favorite",4);
        if(r.getCookMinutes()!=null) score+=settings.weight("complexity",1)*r.getCookMinutes()/60.0;
        for(var n:nutrients.getOrDefault(id,List.of())){
            var target=targets.get(n.id);
            if(target==null||target.target()==null||target.target().signum()<=0)continue;
            double goal=target.target().doubleValue();
            double remaining=Math.max(0,goal-knownIntake.getOrDefault(n.id,0.0));
            score-=settings.weight("nutrition",2)*Math.min(remaining,n.amount)*n.coverage/goal;
        }
        return score;
    }
    java.math.BigDecimal servings(List<Recipe> picks,Map<Long,DriEngine.Reference> targets,com.familygrowth.nutrition.enums.MealType meal){
        for(var e:targets.entrySet()) {
            if(e.getValue().type()!=com.familygrowth.nutrition.enums.ReferenceType.ENERGY_REFERENCE || e.getValue().target()==null)continue;
            double energy=0;
            for(var recipe:picks){
                var value=nutrients.getOrDefault(recipe.getId(),List.of()).stream().filter(n->n.id==e.getKey() && n.coverage>=1).findFirst();
                if(value.isEmpty())return java.math.BigDecimal.ONE;
                energy+=value.get().amount;
            }
            // A planning estimate; never scale an unknown school portion.
            if(energy>0) return java.math.BigDecimal.valueOf(Math.min(1,e.getValue().target().doubleValue()*
                    (meal==com.familygrowth.nutrition.enums.MealType.BREAKFAST?0.25:0.35)/energy))
                    .setScale(3,java.math.RoundingMode.HALF_UP).max(new java.math.BigDecimal("0.001"));
        }
        return java.math.BigDecimal.ONE;
    }
    void accumulate(long recipe,double servings,Map<Long,Double> totals){
        for(var n:nutrients.getOrDefault(recipe,List.of())) totals.merge(n.id,n.amount*servings,Double::sum);
    }
}
