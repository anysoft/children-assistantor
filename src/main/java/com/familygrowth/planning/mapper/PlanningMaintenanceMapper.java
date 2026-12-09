package com.familygrowth.planning.mapper;import org.apache.ibatis.annotations.*;public interface PlanningMaintenanceMapper{
 @Update("UPDATE child_meal_plan_item SET recipe_id=NULL,recipe_name=NULL,food_id=NULL,food_name=NULL,planned_grams=NULL,planned_ml=NULL WHERE id=#{id}")
 void clearPreviousItemReferences(long id);
 @org.apache.ibatis.annotations.Update("UPDATE child_meal_plan_meal SET locked=#{value},locked_at=IF(#{value},UTC_TIMESTAMP(),NULL),locked_by=IF(#{value},#{user},NULL) WHERE id=#{id}")
 void setMealLock(long id, boolean value, Long user);
@Delete("DELETE FROM recipe_ingredient WHERE recipe_id=#{id}")void ingredients(long id);@Delete("DELETE FROM recipe_nutrition_value WHERE recipe_id=#{id}")void recipeNutrition(long id);@Delete("DELETE FROM child_meal_plan_nutrition WHERE meal_plan_day_id=#{id}")void planNutrition(long id);}
