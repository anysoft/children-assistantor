package com.familygrowth.activity.enums;

/** Reserved contracts only: external integrations are not exposed by household write DTOs. */
public enum ActivitySourceType {
    MANUAL, PARENT_REPORTED, COURSE, DEVICE, APPLE_HEALTH, HEALTH_CONNECT, SMART_WATCH, IMPORT, PICKUP
}
