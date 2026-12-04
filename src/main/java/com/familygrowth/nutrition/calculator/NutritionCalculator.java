package com.familygrowth.nutrition.calculator;

import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.nutrition.entity.*;
import com.familygrowth.nutrition.enums.*;
import org.springframework.stereotype.Component;
import java.math.*;
import java.util.*;

/** Deterministic decimal arithmetic. No density assumptions and no missing-value imputation. */
@Component
public class NutritionCalculator {
    public static final MathContext MATH = new MathContext(18, RoundingMode.HALF_UP);
    public static final String VERSION = "nutrition-v1.0";
    public static final BigDecimal HUNDRED = new BigDecimal("100");
    public record Quantity(BigDecimal grams, BigDecimal ml, BigDecimal servings, boolean prepared, QuantityQuality quality) { }
    public record Value(long nutrientId, BigDecimal amount, Long sourceId, DataQuality quality) { }

    public Quantity quantity(BigDecimal amount, InputUnit unit, FoodServing serving, FoodPreparationRule preparation) {
        positive(amount); Objects.requireNonNull(unit);
        return switch (unit) {
            case G -> new Quantity(amount, null, null, false, QuantityQuality.MEASURED);
            case ML -> new Quantity(null, amount, null, false, QuantityQuality.MEASURED);
            case PREPARED_ML -> new Quantity(preparation == null ? null : scale(preparation.getPowderGrams(), amount, preparation.getPreparedVolumeMl()), amount, null, true, QuantityQuality.MEASURED);
            case PIECE -> new Quantity(serving == null ? null : multiply(serving.getGramsEquivalent(), amount),
                    serving == null ? null : multiply(serving.getMlEquivalent(), amount), null, false,
                    serving == null ? QuantityQuality.EXACT : QuantityQuality.ESTIMATED);
            case SERVING -> {
                if (serving == null) throw new BusinessException("请选择该食品的标准份量");
                boolean estimate = serving.getDataQuality() == DataQuality.ESTIMATED || serving.getDataQuality() == DataQuality.UNKNOWN;
                yield new Quantity(multiply(serving.getGramsEquivalent(), amount), multiply(serving.getMlEquivalent(), amount), amount, false, estimate ? QuantityQuality.ESTIMATED : QuantityQuality.STANDARD_SERVING);
            }
        };
    }
    public List<Value> food(List<FoodNutrientValue> composition, Quantity q, NutritionBasisType preferred) {
        Map<Long, Value> values = new LinkedHashMap<>();
        var sorted = new ArrayList<>(composition);
        // Prefer the product's declared basis; never sum alternative labels for the same nutrient.
        sorted.sort(Comparator.comparingInt(v -> v.getBasisType() == preferred ? 0 : 1));
        for (var row : sorted) {
            BigDecimal actual = switch (row.getBasisType()) {
                case PER_100_G -> q.grams();
                case PER_100_ML -> q.prepared() ? null : q.ml();
                case PER_PREPARED_100_ML -> q.prepared() ? q.ml() : null;
                case PER_SERVING -> q.servings();
            };
            if (actual != null && row.getAmount() != null && row.getDataQuality() != DataQuality.UNKNOWN)
                values.putIfAbsent(row.getNutrientId(), new Value(row.getNutrientId(), scale(row.getAmount(), actual, row.getBasisAmount()), row.getId(), row.getDataQuality()));
        }
        return List.copyOf(values.values());
    }
    public static BigDecimal normalize(String nutrientCode, String expectedUnit, BigDecimal amount, String inputUnit) {
        if (amount == null) return null;
        if (amount.signum() < 0) throw new BusinessException("营养含量不能小于零");
        String unit = inputUnit == null ? expectedUnit : inputUnit.trim().toUpperCase(Locale.ROOT).replace("ΜG", "UG").replace("µG", "UG").replace("MCG", "UG");
        if (unit.equals(expectedUnit)) return amount;
        if (unit.equals("IU") && nutrientCode.equals("VITAMIN_D_UG")) return VitaminDUnitConverter.toMicrograms(amount);
        Map<String, BigDecimal> grams = Map.of("G", BigDecimal.ONE, "MG", new BigDecimal("0.001"), "UG", new BigDecimal("0.000001"));
        if (grams.containsKey(unit) && grams.containsKey(expectedUnit)) return amount.multiply(grams.get(unit), MATH).divide(grams.get(expectedUnit), MATH);
        throw new BusinessException("不支持此营养素的单位换算：" + inputUnit);
    }
    public static BigDecimal scale(BigDecimal perBasis, BigDecimal actual, BigDecimal basis) { positive(basis); return perBasis.multiply(actual, MATH).divide(basis, MATH); }
    public static BigDecimal multiply(BigDecimal value, BigDecimal times) { return value == null ? null : value.multiply(times, MATH); }
    public static BigDecimal percent(BigDecimal value, BigDecimal total) { return value == null || total == null || total.signum() == 0 ? null : scale(value, HUNDRED, total); }
    public static BigDecimal sum(Collection<BigDecimal> values) { return values.stream().filter(Objects::nonNull).reduce(BigDecimal::add).orElse(null); }
    public static BigDecimal average(Collection<BigDecimal> values) { var known = values.stream().filter(Objects::nonNull).toList(); return known.isEmpty() ? null : sum(known).divide(BigDecimal.valueOf(known.size()), MATH); }
    public static void positive(BigDecimal value) { if (value == null || value.signum() <= 0) throw new BusinessException("数量和换算基准必须大于零"); }
}
