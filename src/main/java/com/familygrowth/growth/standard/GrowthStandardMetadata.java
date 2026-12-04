package com.familygrowth.growth.standard;

import com.familygrowth.growth.enums.GrowthStandardCode;

import java.util.List;

public record GrowthStandardMetadata(
        GrowthStandardCode code,
        String name,
        int ageFromMonths,
        int ageToMonths,
        List<String> versions,
        String source,
        boolean available,
        String note,
        String artifactSha256,
        String sourceManifest
) {}
