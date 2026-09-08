package com.familygrowth.children.dto;

import com.familygrowth.children.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "儿童档案请求")
public record ChildRequest(
        @Schema(description = "预留家庭 ID") Long familyId,
        @NotBlank @Size(max = 64) @Schema(description = "姓名", requiredMode = Schema.RequiredMode.REQUIRED) String name,
        @Size(max = 64) String nickname,
        @NotNull Gender gender,
        @PastOrPresent @Schema(description = "生日") LocalDate birthday,
        @Size(max = 512) String avatarUrl,
        @NotBlank @Schema(example = "Asia/Shanghai") String timezone,
        @Size(max = 128) String schoolName,
        @Size(max = 64) String gradeName,
        @Size(max = 64) String className,
        @DecimalMin("0.1") BigDecimal birthHeightCm,
        @DecimalMin("0.1") BigDecimal birthWeightKg,
        @Size(max = 1000) String remark,
        @Pattern(regexp = "ACTIVE|INACTIVE") String status) {}
