package com.familygrowth.sleep.reference;
import com.familygrowth.sleep.entity.*;
import java.time.LocalDate;
import java.util.List;
public interface SleepReferenceProvider {
 String code();
 List<SleepReferenceStandard> standards();
 Reference reference(LocalDate birthday,LocalDate date);
 record Reference(boolean supported,String reason,SleepReferenceStandard standard,SleepDurationReference range) {}
}

