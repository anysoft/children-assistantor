package com.familygrowth.planning.service;

import com.familygrowth.nutrition.enums.MealType;
import com.familygrowth.planning.entity.Recipe;
import com.familygrowth.planning.enums.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
@RequiredArgsConstructor
class RecipeCompositionService {
    private final JdbcTemplate db;
    private final RecipeService recipes;
    private final AllergenSafetyService safety;

    private final RecipeClassificationService classifications;
    Map<Long,RecipeClassificationService.Classification> metadata(List<Recipe> recipes){
        var result=new HashMap<Long,RecipeClassificationService.Classification>();
        recipes.forEach(r->result.put(r.getId(),classifications.load(r.getId())));return result;
    }

    List<Recipe> candidates(long child) {
        // Check every ingredient, including optional ingredients and seasonings.
        var restricted = new HashSet<>(db.queryForList("""
            SELECT DISTINCT i.recipe_id FROM recipe_ingredient i
            JOIN food_item f ON f.id=i.food_id
            JOIN child_food_preference p ON p.child_id=? AND p.deleted=0
                AND (p.food_id=f.id OR p.food_category=f.food_category)
            WHERE i.deleted=0 AND p.preference_type IN ('AVOID','PARENT_RESTRICTED')
            """, Long.class, child));
        restricted.addAll(db.queryForList("""
                SELECT DISTINCT i.recipe_id FROM recipe_ingredient i LEFT JOIN food_item f ON f.id=i.food_id
                WHERE i.deleted=0 AND (f.id IS NULL OR f.deleted<>0 OR f.status<>'ACTIVE' OR
                    (f.owner_child_id IS NOT NULL AND f.owner_child_id<>?))
                """,Long.class,child));
        return recipes.list().stream().filter(r -> !restricted.contains(r.getId()))
                .filter(r -> safety.recipe(child,r.getId()).safety()==AllergenSafety.SAFE).toList();
    }

    Set<MealType> actualIntake(long child,java.time.LocalDate date,Map<Long,Double> totals) {
        var actual=new HashSet<MealType>();
        db.query("""
                SELECT m.meal_type,n.nutrient_id,SUM(n.amount) amount FROM child_meal_record m
                LEFT JOIN child_meal_item i ON i.meal_id=m.id AND i.deleted=0
                LEFT JOIN child_meal_item_nutrient n ON n.meal_item_id=i.id AND n.deleted=0
                WHERE m.child_id=? AND m.meal_date=? AND m.deleted=0 GROUP BY m.meal_type,n.nutrient_id
                """,rs->{if(rs.getString(1)!=null)actual.add(MealType.valueOf(rs.getString(1)));
                    if(rs.getObject(3)!=null)totals.merge(rs.getLong(2),rs.getDouble(3),Double::sum);},child,date);
        return actual;
    }

    Map<Integer,Set<RecipeType>> slots(MealType meal) {
        var result = new TreeMap<Integer,Set<RecipeType>>();
        db.query("SELECT slot_order,recipe_type FROM meal_composition_template WHERE meal_type=? ORDER BY slot_order",
                rs -> { result.computeIfAbsent(rs.getInt(1), k -> EnumSet.noneOf(RecipeType.class))
                        .add(RecipeType.valueOf(rs.getString(2))); }, meal.name());
        return result;
    }

    MealRanking ranking(long child,List<Recipe> recipes,PlanningSettingsService.Settings settings){return new MealRanking(db,child,recipes,settings);}

    static List<Recipe> select(MealType meal, Map<Integer,Set<RecipeType>> slots, List<Recipe> pool,
                               Map<Long,RecipeClassificationService.Classification> metadata, java.util.function.ToDoubleFunction<Recipe> cost, List<String> missing) {
        record Partial(List<Recipe> picks,boolean combined,double score,List<String> gaps) {}
        List<Partial> frontier=List.of(new Partial(List.of(),false,0,List.of()));
        if(slots.isEmpty()) missing.add("RECIPE_POOL_INSUFFICIENT:"+meal+":TEMPLATE");
        var ordered=pool.stream().filter(recipe->{
            var allowed=metadata.get(recipe.getId()).meals();
            if(!allowed.isEmpty())return allowed.contains(meal);
            return switch(meal){
                case BREAKFAST -> Boolean.TRUE.equals(recipe.getBreakfast());
                case LUNCH,DINNER -> Boolean.TRUE.equals(recipe.getMainMeal());
                default -> recipe.getRecipeType()==RecipeType.SNACK;
            };
        }).sorted(Comparator.comparingDouble(cost).thenComparing(Recipe::getId)).toList();
        for(var roles:slots.values()){
            var next=new ArrayList<Partial>();
            for(var partial:frontier){
                if(partial.combined && roles.contains(RecipeType.MAIN_DISH)){next.add(partial);continue;}
                int added=0;
                for(var recipe:ordered){
                    var configured=metadata.get(recipe.getId()).roles();
                    var dishRoles=configured.isEmpty()?Set.of(recipe.getRecipeType()):configured;
                    boolean combined=dishRoles.contains(RecipeType.COMBINED_MEAL);
                    if(Collections.disjoint(roles,dishRoles) && !(combined && roles.contains(RecipeType.STAPLE)))continue;
                    if(partial.picks.contains(recipe))continue;
                    var picks=new ArrayList<>(partial.picks);picks.add(recipe);
                    next.add(new Partial(picks,partial.combined||combined,partial.score+cost.applyAsDouble(recipe),partial.gaps));
                    if(++added==8)break;
                }
                if(added==0){
                    var gaps=new ArrayList<>(partial.gaps);gaps.add("RECIPE_POOL_INSUFFICIENT:"+meal+":"+roles);
                    next.add(new Partial(partial.picks,partial.combined,partial.score,gaps));
                }
            }
            frontier=next.stream().sorted(Comparator.<Partial>comparingInt(p->p.gaps.size())
                    .thenComparingDouble(Partial::score)).limit(8).toList();
        }
        missing.addAll(frontier.getFirst().gaps);
        return frontier.getFirst().picks;
    }
}
