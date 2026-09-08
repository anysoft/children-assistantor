package com.familygrowth.pickup.dto;import com.familygrowth.pickup.enums.PickupStatus;import jakarta.validation.constraints.NotNull;public record PickupStatusRequest(@NotNull PickupStatus status){}
