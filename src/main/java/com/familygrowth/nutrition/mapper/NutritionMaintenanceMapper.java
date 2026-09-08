package com.familygrowth.nutrition.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

/** Scoped replacement of live compositions / derived cache rows only. Intake snapshots are never changed here. */
public interface NutritionMaintenanceMapper {
    @Delete("DELETE FROM food_nutrient_value WHERE food_id=#{id}") void foodNutrients(@Param("id") long id);
    @Delete("DELETE FROM food_serving WHERE food_id=#{id}") void foodServings(@Param("id") long id);
    @Delete("DELETE FROM food_preparation_rule WHERE food_id=#{id}") void foodPreparations(@Param("id") long id);
    @Delete("DELETE FROM supplement_nutrient_value WHERE supplement_product_id=#{id}") void supplementNutrients(@Param("id") long id);
    @Delete("DELETE FROM child_meal_item_nutrient WHERE meal_item_id=#{id}") void itemSnapshots(@Param("id") long id);
    @Delete("DELETE FROM child_nutrition_daily_value WHERE nutrition_daily_id=#{id}") void dailyValues(@Param("id") long id);
}
