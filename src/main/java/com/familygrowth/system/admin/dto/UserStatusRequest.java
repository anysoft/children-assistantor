package com.familygrowth.system.admin.dto;import jakarta.validation.constraints.Pattern;public record UserStatusRequest(@Pattern(regexp="ACTIVE|DISABLED")String status){}
