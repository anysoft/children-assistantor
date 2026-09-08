package com.familygrowth.pickup.entity;
import com.baomidou.mybatisplus.annotation.TableName; import com.familygrowth.common.entity.BaseEntity; import com.familygrowth.pickup.enums.PickupType; import lombok.*; import java.time.LocalTime;
@Data @EqualsAndHashCode(callSuper=true) @TableName("pickup_plan")
public class PickupPlan extends BaseEntity { private Long childId; private Long courseScheduleId; private PickupType pickupType; private String pickupLocation; private LocalTime expectedPickupTime; private Integer remindBeforeMinutes; private Integer gracePeriodMinutes; private Boolean enabled; private Long pickupUserId; private String remark; }
