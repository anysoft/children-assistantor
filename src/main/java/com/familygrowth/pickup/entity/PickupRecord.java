package com.familygrowth.pickup.entity;
import com.baomidou.mybatisplus.annotation.TableName; import com.familygrowth.common.entity.BaseEntity; import com.familygrowth.pickup.enums.PickupStatus; import lombok.*; import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("pickup_record")
public class PickupRecord extends BaseEntity { private Long pickupPlanId; private Long childId; private LocalDate scheduleDate; private LocalDateTime expectedPickupTime; private LocalDateTime actualPickupTime; private Long pickupUserId; private PickupStatus pickupStatus; private LocalDateTime confirmedAt; private String remark; }
