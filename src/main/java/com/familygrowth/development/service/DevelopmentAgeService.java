package com.familygrowth.development.service;
import com.familygrowth.common.exception.BusinessException;
import org.springframework.stereotype.Service;
import java.time.*;

@Service
public class DevelopmentAgeService {
 public enum Stage { INFANT,TODDLER,PRESCHOOL,SCHOOL_AGE,ADOLESCENT,OUTSIDE_SUPPORTED_AGE }
 public record Age(long ageMonths,Stage ageStage,boolean supported) {}
 public Age at(LocalDate birthday,LocalDate recordDate) {
  if(birthday==null||recordDate==null||recordDate.isBefore(birthday))throw new BusinessException("观察日期和出生日期无效");
  long months=Period.between(birthday,recordDate).toTotalMonths();
  Stage stage=months<12?Stage.INFANT:months<36?Stage.TODDLER:months<72?Stage.PRESCHOOL:months<144?Stage.SCHOOL_AGE:months<=216?Stage.ADOLESCENT:Stage.OUTSIDE_SUPPORTED_AGE;
  return new Age(months,stage,stage!=Stage.OUTSIDE_SUPPORTED_AGE);
 }
}
