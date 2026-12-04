package com.familygrowth.nutrition;

import com.familygrowth.common.exception.ForbiddenException;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.nutrition.calculator.NutritionCalculator;
import com.familygrowth.nutrition.enums.InputUnit;
import com.familygrowth.nutrition.mapper.FoodItemMapper;
import com.familygrowth.nutrition.mapper.FoodServingMapper;
import com.familygrowth.nutrition.service.FoodCatalogService;
import com.familygrowth.system.audit.service.AuditService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FamilyFoodTest {
    @Mock FoodItemMapper foods;
    @Mock FoodServingMapper servings;
    @Mock ChildPermissionService permissions;
    @Mock AuditService audit;
    @InjectMocks FoodCatalogService catalog;

    @Test void weighedPiecesHaveMassAndUnknownNutrients() {
        var detail = catalog.createFamilyFood(7, " 水饺 ", new BigDecimal("18.5"));
        assertThat(detail.food().getNameCn()).isEqualTo("水饺");
        assertThat(detail.food().getOwnerChildId()).isEqualTo(7L);
        var piece = detail.servingFor(InputUnit.PIECE, null);
        var quantity = new NutritionCalculator().quantity(new BigDecimal("4"), InputUnit.PIECE, piece, null);
        assertThat(quantity.grams()).isEqualByComparingTo("74");
        assertThat(detail.nutrients()).isEmpty();
        verify(permissions).require(7, ChildAction.MANAGE_NUTRITION);
    }

    @Test void readOnlyMemberCannotCreateFood() {
        when(permissions.require(7, ChildAction.MANAGE_NUTRITION)).thenThrow(new ForbiddenException("只读"));
        assertThatThrownBy(() -> catalog.createFamilyFood(7, "水饺", BigDecimal.TEN))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(foods, servings);
    }
}
