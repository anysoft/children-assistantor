package com.familygrowth.activity.reference;

import com.familygrowth.activity.entity.ActivityDurationReference;
import com.familygrowth.activity.entity.ActivityReferenceStandard;
import com.familygrowth.children.entity.Child;
import java.time.LocalDate;
import java.util.List;

public interface ActivityReferenceProvider {
    String code();
    List<ActivityReferenceStandard> standards();
    Reference reference(LocalDate birthday, LocalDate date);
    default Reference getActivityReference(Child child, LocalDate date) {
        return reference(child.getBirthday(), date);
    }
    record Reference(boolean supported, String reason, ActivityReferenceStandard standard, ActivityDurationReference range) {}
}
