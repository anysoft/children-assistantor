package com.familygrowth.integration;
import com.familygrowth.nutrition.dto.NutritionRequests.Food;import com.familygrowth.nutrition.enums.*;import com.familygrowth.nutrition.service.*;import com.familygrowth.planning.dto.PlanningRequests.*;import com.familygrowth.planning.enums.*;import com.familygrowth.planning.service.*;import com.familygrowth.system.security.CurrentUser;import org.junit.jupiter.api.*;import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;import org.springframework.security.core.context.SecurityContextHolder;import java.math.*;import java.time.*;import java.util.*;import java.util.concurrent.atomic.AtomicLong;import static org.assertj.core.api.Assertions.*;
@EnabledIfEnvironmentVariable(named="MYSQL_TEST_URL",matches=".+")@SpringBootTest(properties={"spring.datasource.url=${MYSQL_TEST_URL}","spring.datasource.username=${MYSQL_TEST_USER:root}","spring.datasource.password=${MYSQL_TEST_PASSWORD:}","children-assistantor.auth.jwt-secret=test-only-0123456789012345678901234567890123456789","children-assistantor.alert.scheduler-cron=-","children-assistantor.daily.task-cron=-","children-assistantor.daily.reminder-cron=-","children-assistantor.feishu.enabled=false"})class PlanningMySqlTest{static final AtomicLong IDS=new AtomicLong(System.currentTimeMillis()*100+90000);@Autowired JdbcTemplate db;@Autowired FoodCatalogService foods;@Autowired AllergyService allergy;@Autowired AllergenSafetyService safety;@Autowired MealPlanService plans;long child,user,milkAllergen,food;
 @BeforeEach void seed(){child=IDS.incrementAndGet();user=IDS.incrementAndGet();db.update("INSERT INTO sys_user(id,username,password_hash,nickname) VALUES(?,?,?,?)",user,"plan-"+user,"x","计划测试");db.update("INSERT INTO child(id,name,gender,birthday,timezone) VALUES(?,?,'MALE','2019-01-01','Asia/Shanghai')",child,"计划儿童");db.update("INSERT INTO child_member(id,child_id,user_id,relation_type,member_role,joined_at) VALUES(?,?,?,'OTHER','CHILD_OWNER',NOW())",IDS.incrementAndGet(),child,user);login(user);milkAllergen=allergy.definitions().stream().filter(a->a.getAllergenCode().equals("MILK")).findFirst().orElseThrow().getId();food=foods.saveFood(null,new Food("PLAN-FOOD-"+IDS.incrementAndGet(),"计划安全食物",null,FoodCategory.EGG,FoodType.STANDARD_FOOD,null,null,null,NutritionBasisType.PER_100_G,new BigDecimal("100"),new BigDecimal("100"),"合成测试","v1","v1",true,"ACTIVE",List.of(),List.of(),List.of())).food().getId();}
 @Autowired SchoolMenuImportService imports;
 @Autowired PlanningOperationService operations;
 @Test void schoolMenuPreviewRetrySafetyAndPartialGeneration() {
   var date=LocalDate.now().plusDays(7);
   var lunch=new SchoolMenuImportService.Meal(MealType.LUNCH,List.of(
       new SchoolMenuImportService.Item(null,"待核实校方菜品",null,null,null,null),
       new SchoolMenuImportService.Item(null,null,food,null,null,null)));
   var days=List.of(new SchoolMenuImportService.Day(date,List.of(lunch)));
   var preview=imports.run(child,new SchoolMenuImportService.Request(date,date,true,days));
   assertThat(preview.mealPlanId()).isNull();
   assertThat(preview.unknownAllergenItems()).hasSize(1);
   assertThat(plans.list(child)).isEmpty();
   var request=new SchoolMenuImportService.Request(date,date,false,days);
   var write=operations.execute(child,"school","school-v1",request,false,SchoolMenuImportService.Result.class,()->imports.run(child,request));
   var replay=operations.execute(child,"school","school-v1",request,false,SchoolMenuImportService.Result.class,()->{throw new AssertionError();});
   assertThat(replay).isEqualTo(write);
   var meal=plans.get(write.mealPlanId()).days().getFirst().meals().getFirst();
   assertThat(meal.meal().getLocked()).isTrue();
   assertThat(meal.meal().getSourceType()).isEqualTo("SCHOOL_MENU");
   assertThat(meal.items()).allMatch(i->i.getPlannedServingAmount()==null);
   assertThat(plans.generate(child,new Generate(date,1,null,Set.of(MealType.LUNCH),false,true)).success()).isTrue();
   assertThat(plans.get(write.mealPlanId()).days().getFirst().meals().getFirst().items()).extracting("id")
      .containsExactlyElementsOf(meal.items().stream().map(i->i.getId()).toList());
   assertThat(db.queryForObject("SELECT COUNT(*) FROM child_meal_record WHERE child_id=?",Integer.class,child)).isZero();
 }
 @Test void scopedBreakfastPreviewAndWeekendDinnerNeverWriteOtherMeals(){
   var monday=LocalDate.now().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY));
   long staple=seedRecipe("STAPLE"),main=seedRecipe("MAIN_DISH");seedRecipe("SIDE_DISH");
   var preview=plans.generate(child,new Generate(monday,7,null,Set.of(MealType.BREAKFAST),true,false));
   assertThat(preview.preview()).hasSize(7).allMatch(m->m.items().size()>=2 && m.mealType()==MealType.BREAKFAST);
   assertThat(plans.list(child)).isEmpty();
   var made=plans.generate(child,new Generate(monday,7,null,Set.of(MealType.BREAKFAST),false,false));
   assertThat(made.preview()).isEqualTo(preview.preview());
   var dinner=plans.generate(child,new Generate(monday.plusDays(5),1,null,Set.of(MealType.DINNER),false,false));
   assertThat(dinner.warnings()).anyMatch(w->w.startsWith("LUNCH_CONTEXT_MISSING"));
   assertThat(dinner.plan().days()).allMatch(d->d.meals().stream().noneMatch(m->m.meal().getMealType()==MealType.LUNCH));
   assertThat(dinner.plan().days().getFirst().meals().getFirst().items()).extracting("recipeId").contains(staple,main);
   assertThat(db.queryForObject("SELECT COUNT(*) FROM child_meal_record WHERE child_id=?",Integer.class,child)).isZero();
 }
 private long seedRecipe(String role){
    long id=IDS.incrementAndGet();
    db.update("INSERT INTO recipe(id,recipe_code,name_cn,recipe_type,breakfast,main_meal,owner_user_id,visibility,serving_count,ingredients_complete) VALUES(?,?,?,?,1,1,?,'PRIVATE',1,1)",
       id,"TEST-"+id,"test-"+id,role,user);
    db.update("INSERT INTO recipe_ingredient(id,recipe_id,food_id,amount,unit,grams_equivalent) VALUES(?,?,?,100,'G',100)",IDS.incrementAndGet(),id,food);
    return id;
 }
 @Test void strictAvoidanceExcludesIncompleteRecipesAndKeepsSchoolRisk(){
   long id=seedRecipe("MAIN_DISH");
   allergy.save(child,null,new Allergy(milkAllergen,AllergyStatus.CONFIRMED,SeverityLevel.SEVERE,DiagnosisSource.DOCTOR,null,AvoidanceLevel.STRICT,null));
   allergy.map(food,new Mapping(milkAllergen,AllergenRelationType.FREE_FROM,"测试",DataQuality.OFFICIAL_LABEL,null));
   db.update("UPDATE recipe SET ingredients_complete=NULL WHERE id=?",id);
   assertThat(safety.recipe(child,id).safety()).isEqualTo(AllergenSafety.UNKNOWN);
   allergy.map(food,new Mapping(milkAllergen,AllergenRelationType.CONTAINS,"测试",DataQuality.OFFICIAL_LABEL,null));
   assertThat(safety.recipe(child,id).safety()).isEqualTo(AllergenSafety.CONFLICT);
   var date=LocalDate.now().plusDays(1);
   var request=new SchoolMenuImportService.Request(date,date,false,List.of(new SchoolMenuImportService.Day(date,List.of(
     new SchoolMenuImportService.Meal(MealType.LUNCH,List.of(new SchoolMenuImportService.Item(id,null,null,null,null,null)))))));
   var result=imports.run(child,request);
   assertThat(result.allergyConflicts()).hasSize(1); assertThat(result.matchedRecipeCount()).isEqualTo(1);
   assertThat(plans.get(result.mealPlanId()).days().getFirst().meals().getFirst().items().getFirst().getRecipeId()).isEqualTo(id);
   assertThat(db.queryForObject("SELECT COUNT(*) FROM notification_event WHERE child_id=? AND event_type='MEAL_PLAN_ALLERGY_CONFLICT'",Integer.class,child)).isEqualTo(1);
 }
 @AfterEach void clear(){SecurityContextHolder.clearContext();}static void login(long id){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(id,"test",Set.of()),null,List.of()));}
 @Test void allergenPoliciesStayConservative(){var profile=allergy.save(child,null,new Allergy(milkAllergen,AllergyStatus.CONFIRMED,SeverityLevel.SEVERE,DiagnosisSource.DOCTOR,LocalDate.now(),AvoidanceLevel.AVOID_CONTAINS,null));allergy.map(food,new Mapping(milkAllergen,AllergenRelationType.CONTAINS,"测试标签",DataQuality.OFFICIAL_LABEL,null));assertThat(safety.food(child,food).safety()).isEqualTo(AllergenSafety.CONFLICT);long unknown=foods.saveFood(null,new Food("UNKNOWN-"+IDS.incrementAndGet(),"信息未知食物",null,FoodCategory.OTHER,FoodType.STANDARD_FOOD,null,null,null,NutritionBasisType.PER_100_G,new BigDecimal("100"),new BigDecimal("100"),"测试","v1","v1",true,"ACTIVE",List.of(),List.of(),List.of())).food().getId();assertThat(safety.food(child,unknown).safety()).isEqualTo(AllergenSafety.UNKNOWN);allergy.map(food,new Mapping(milkAllergen,AllergenRelationType.MAY_CONTAIN,"测试标签",DataQuality.OFFICIAL_LABEL,null));assertThat(safety.food(child,food).safety()).isEqualTo(AllergenSafety.MAY_CONTAIN_RISK);allergy.save(child,profile.getId(),new Allergy(milkAllergen,AllergyStatus.CONFIRMED,SeverityLevel.SEVERE,DiagnosisSource.DOCTOR,LocalDate.now(),AvoidanceLevel.STRICT,null));assertThat(safety.food(child,food).safety()).isEqualTo(AllergenSafety.CONFLICT);}
 @Test void lockedItemsSurviveAndPlanIsNotActualUntilExecuted(){allergy.save(child,null,new Allergy(milkAllergen,AllergyStatus.CONFIRMED,SeverityLevel.MODERATE,DiagnosisSource.SELF_REPORTED,null,AvoidanceLevel.STRICT,null));allergy.map(food,new Mapping(milkAllergen,AllergenRelationType.FREE_FROM,"测试标签",DataQuality.OFFICIAL_LABEL,null));for (String role:List.of("STAPLE","MAIN_DISH","SIDE_DISH")) {
   long recipe=IDS.incrementAndGet();
   db.update("INSERT INTO recipe(id,recipe_code,name_cn,recipe_type,breakfast,main_meal,owner_user_id,visibility,serving_count,ingredients_complete) VALUES(?,?,?,?,1,1,?,'PRIVATE',1,1)",
           recipe,"PLAN-"+recipe,role,role,user);
   db.update("INSERT INTO recipe_ingredient(id,recipe_id,food_id,amount,unit,grams_equivalent) VALUES(?,?,?,100,'G',100)",IDS.incrementAndGet(),recipe,food);
 }var result=plans.generate(child,new Generate(LocalDate.now(),1));assertThat(result.success()).isTrue();assertThat(db.queryForObject("SELECT COUNT(*) FROM child_meal_record WHERE child_id=?",Integer.class,child)).isZero();var meal=result.plan().days().getFirst().meals().getFirst();var locked=meal.items().getFirst();plans.lock(locked.getId(),true);var regenerated=plans.regenerate(result.planId());assertThat(regenerated.plan().days().getFirst().meals().getFirst().items()).extracting("id").contains(locked.getId());plans.recordAsEaten(meal.meal().getId());assertThat(db.queryForObject("SELECT COUNT(*) FROM child_meal_record WHERE child_id=?",Integer.class,child)).isEqualTo(1);}
}
