package com.familygrowth.growth.standard;

import com.familygrowth.children.enums.Gender;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.growth.calculator.ChildAge;
import com.familygrowth.growth.calculator.GrowthPercentileCalculator;
import com.familygrowth.growth.calculator.GrowthZScoreCalculator;
import com.familygrowth.growth.enums.GrowthMetric;
import com.familygrowth.growth.enums.GrowthStandardCode;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Component
public class WhoGrowthStandardProvider implements GrowthStandardProvider {
    private static final double[] CURVE_Z = {-1.880793608, -1.281551566, -0.674489750, 0, 0.674489750, 1.281551566, 1.880793608};
    private static final String SOURCE = "World Health Organization Child Growth Standards 2006 and Growth Reference 2007";
    private static final String MANIFEST_RESOURCE = "growth/who/manifest.properties";
    private final Map<ReferenceKey, GrowthReference> references;
    private final GrowthZScoreCalculator zScores;
    private final GrowthPercentileCalculator percentiles;
    private final Properties manifest;

    public WhoGrowthStandardProvider(GrowthZScoreCalculator zScores, GrowthPercentileCalculator percentiles) {
        this.zScores = zScores;
        this.percentiles = percentiles;
        this.manifest = loadManifest();
        this.references = load();
    }

    @Override public GrowthStandardCode code() { return GrowthStandardCode.WHO; }

    @Override
    public GrowthStandardMetadata metadata() {
        return new GrowthStandardMetadata(code(), "WHO Child Growth Standards / Growth Reference", 0, 228,
                List.of("WHO-2006", "WHO-2007"), SOURCE, true,
                "身高和 BMI 覆盖 0–228 月；体重年龄指标按 WHO 官方范围覆盖 0–120 月",
                requiredProperty("normalized.sha256"), MANIFEST_RESOURCE);
    }

    @Override
    public GrowthAssessment assess(Gender gender, ChildAge age, GrowthMetric metric, BigDecimal value) {
        validateGender(gender);
        GrowthReference reference = reference(gender, metric, age);
        BigDecimal z = metric == GrowthMetric.HEIGHT_FOR_AGE ? zScores.zScore(value, reference) : zScores.restrictedZScore(value, reference);
        return new GrowthAssessment(metric, z, percentiles.percentile(z.doubleValue()), reference.version(), SOURCE);
    }

    @Override
    public List<GrowthCurvePoint> curve(Gender gender, GrowthMetric metric, int ageFromMonths, int ageToMonths) {
        validateGender(gender);
        if (ageFromMonths < 0 || ageToMonths < ageFromMonths || ageToMonths > 228) {
            throw new BusinessException("曲线月龄范围无效");
        }
        List<GrowthCurvePoint> result = new ArrayList<>();
        for (int month = ageFromMonths; month <= ageToMonths; month++) {
            GrowthReference reference;
            try {
                reference = referenceForMonth(gender, metric, month);
            } catch (BusinessException unavailable) {
                continue;
            }
            BigDecimal[] p = Arrays.stream(CURVE_Z).mapToObj(z -> zScores.valueAtZ(reference, z)).toArray(BigDecimal[]::new);
            result.add(new GrowthCurvePoint(month, p[0], p[1], p[2], p[3], p[4], p[5], p[6]));
        }
        return result;
    }

    private GrowthReference reference(Gender gender, GrowthMetric metric, ChildAge age) {
        if (age.totalMonths() <= 60) {
            long day = Math.min(1856, age.totalDays());
            return required(new ReferenceKey(gender, metric, "DAY", Math.toIntExact(day)));
        }
        return required(new ReferenceKey(gender, metric, "MONTH", Math.toIntExact(age.totalMonths())));
    }

    private GrowthReference referenceForMonth(Gender gender, GrowthMetric metric, int month) {
        if (month <= 60) {
            int day = Math.min(1856, (int) Math.round(month * 30.4375));
            return required(new ReferenceKey(gender, metric, "DAY", day));
        }
        return required(new ReferenceKey(gender, metric, "MONTH", month));
    }

    private GrowthReference required(ReferenceKey key) {
        GrowthReference reference = references.get(key);
        if (reference == null) throw new BusinessException("WHO 标准不支持该性别、指标或年龄范围");
        return reference;
    }

    private void validateGender(Gender gender) {
        if (gender == null || gender == Gender.UNKNOWN) throw new BusinessException("Growth 标准分析需要明确儿童性别");
    }

    private Map<ReferenceKey, GrowthReference> load() {
        Map<ReferenceKey, GrowthReference> loaded = new HashMap<>();
        ClassPathResource resource = new ClassPathResource(requiredProperty("normalized.resource"));
        try {
            byte[] bytes;
            try (var input = resource.getInputStream()) {
                bytes = input.readAllBytes();
            }
            String actualHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            if (!actualHash.equals(requiredProperty("normalized.sha256"))) {
                throw new IllegalStateException("WHO Growth reference SHA-256 mismatch: " + actualHash);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8))) {
                reader.readLine();
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] columns = line.split(",");
                    ReferenceKey key = new ReferenceKey(Gender.valueOf(columns[0]), GrowthMetric.valueOf(columns[1]), columns[3], Integer.parseInt(columns[2]));
                    GrowthReference previous = loaded.put(key, new GrowthReference(Double.parseDouble(columns[4]), Double.parseDouble(columns[5]), Double.parseDouble(columns[6]), columns[7]));
                    if (previous != null) throw new IllegalStateException("WHO Growth reference duplicate: " + key);
                }
            }
        } catch (IOException | NoSuchAlgorithmException | RuntimeException e) {
            throw new IllegalStateException("Failed to load WHO Growth LMS reference", e);
        }
        int expectedRows = Integer.parseInt(requiredProperty("normalized.rows"));
        if (loaded.size() != expectedRows) throw new IllegalStateException("WHO Growth reference row count mismatch: " + loaded.size());
        return Map.copyOf(loaded);
    }

    private Properties loadManifest() {
        Properties loaded = new Properties();
        try (var input = new ClassPathResource(MANIFEST_RESOURCE).getInputStream()) {
            loaded.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load WHO Growth source manifest", e);
        }
        if (!"12".equals(loaded.getProperty("source.count"))) {
            throw new IllegalStateException("WHO Growth source manifest is incomplete");
        }
        return loaded;
    }

    private String requiredProperty(String key) {
        String value = manifest.getProperty(key);
        if (value == null || value.isBlank()) throw new IllegalStateException("WHO Growth manifest property missing: " + key);
        return value;
    }

    private record ReferenceKey(Gender gender, GrowthMetric metric, String ageUnit, int ageValue) {}
}
