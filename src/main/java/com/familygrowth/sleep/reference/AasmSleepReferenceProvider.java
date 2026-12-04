package com.familygrowth.sleep.reference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
@Component @RequiredArgsConstructor
public class AasmSleepReferenceProvider implements SleepReferenceProvider {
 private final SleepReferenceStandardMapper standards;
 private final SleepDurationReferenceMapper ranges;
 public String code(){return "AASM";}
 public List<SleepReferenceStandard> standards(){return standards.selectList(new LambdaQueryWrapper<SleepReferenceStandard>().eq(SleepReferenceStandard::getStandardCode,code()).eq(SleepReferenceStandard::getStatus,"ACTIVE").orderByDesc(SleepReferenceStandard::getStandardVersion));}
 public Reference reference(LocalDate birthday,LocalDate date){
  var available=standards();if(available.isEmpty())return new Reference(false,"权威参考数据尚未装载",null,null);
  var standard=available.getFirst();
  if(birthday==null||date.isBefore(birthday))return new Reference(false,"缺少有效出生日期",standard,null);
  long months=ChronoUnit.MONTHS.between(birthday,date);
  var range=ranges.selectOne(new LambdaQueryWrapper<SleepDurationReference>().eq(SleepDurationReference::getStandardId,standard.getId())
   .eq(SleepDurationReference::getStatus,"ACTIVE").le(SleepDurationReference::getMinAgeMonths,months).gt(SleepDurationReference::getMaxAgeMonthsExclusive,months));
  return new Reference(range!=null,range==null?"当前年龄不在已装载标准范围内":null,standard,range);
 }
}

