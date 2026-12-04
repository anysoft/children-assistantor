package com.familygrowth.activity.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record CourseActivityRequest(@NotNull @AssertTrue Boolean actualParticipationConfirmed,
                                    @NotNull @Valid ActivitySessionRequest activity) {}
