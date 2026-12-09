package com.familygrowth.planning.service;

import com.familygrowth.common.exception.ForbiddenException;
import com.familygrowth.nutrition.enums.MealType;
import com.familygrowth.planning.enums.RecipeType;
import com.familygrowth.system.security.SecurityUtils;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RecipeClassificationService {
    public record Classification(@NotNull Set<MealType> meals,@NotNull Set<RecipeType> roles,
                                 @NotNull @Size(max=50) Set<@NotBlank @Size(max=200) String> aliases) {}
    private final JdbcTemplate db;
    private final RecipeService recipes;
    private final AllergenSafetyService safety;
    public record CatalogEntry(com.familygrowth.planning.entity.Recipe recipe, Classification classification,
                               List<String> primaryFoods,AllergenSafetyService.Result allergen) {}
    public List<CatalogEntry> catalog(long child){
        return recipes.list(true).stream().map(recipe->new CatalogEntry(recipe,load(recipe.getId()),db.queryForList("""
                SELECT f.name_cn FROM recipe_ingredient i JOIN food_item f ON f.id=i.food_id
                WHERE i.recipe_id=? AND i.deleted=0 AND i.ingredient_role='PRIMARY' ORDER BY i.sort_order,i.id
                """,String.class,recipe.getId()),safety.recipe(child,recipe.getId()))).toList();
    }

    public Classification get(long recipe){
        recipes.get(recipe);
        return load(recipe);
    }
    Classification load(long recipe){
        return new Classification(Set.copyOf(db.query("SELECT meal_type FROM recipe_meal_type WHERE recipe_id=?",
                (r,n)->MealType.valueOf(r.getString(1)),recipe)),Set.copyOf(db.query("SELECT dish_role FROM recipe_dish_role WHERE recipe_id=?",
                (r,n)->RecipeType.valueOf(r.getString(1)),recipe)),Set.copyOf(db.queryForList("SELECT alias_name FROM recipe_alias WHERE recipe_id=?",String.class,recipe)));
    }
    @Transactional
    public Classification save(long recipe,Classification value){
        var row=recipes.get(recipe).recipe();
        if(!Objects.equals(row.getOwnerUserId(),SecurityUtils.currentUser().id())) throw new ForbiddenException("仅可设置自己的菜谱");
        db.queryForObject("SELECT id FROM recipe WHERE id=? FOR UPDATE",Long.class,recipe);
        db.update("DELETE FROM recipe_alias WHERE recipe_id=?",recipe);
        db.update("DELETE FROM recipe_meal_type WHERE recipe_id=?",recipe);
        db.update("DELETE FROM recipe_dish_role WHERE recipe_id=?",recipe);
        value.meals().forEach(m->db.update("INSERT INTO recipe_meal_type VALUES(?,?)",recipe,m.name()));
        value.roles().forEach(r->db.update("INSERT INTO recipe_dish_role VALUES(?,?)",recipe,r.name()));
        value.aliases().forEach(a->db.update("INSERT INTO recipe_alias VALUES(?,?)",recipe,a.strip()));
        return value;
    }
}
