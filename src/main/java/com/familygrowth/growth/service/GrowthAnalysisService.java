package com.familygrowth.growth.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.children.entity.Child;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.growth.calculator.*;
import com.familygrowth.growth.entity.*;
import com.familygrowth.growth.enums.*;
import com.familygrowth.growth.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
@Service @RequiredArgsConstructor
public class GrowthAnalysisService {
 private final GrowthAnalysisMapper mapper;
 private final GrowthRecordMapper records;
 private final GrowthStandardService standards;
 private final ChildAgeCalculator ages;
 @Transactional public GrowthAnalysis recalculate(Child child,GrowthRecord record,GrowthStandardCode code) {
  records.lockRecord(record.getId());
  var age=ages.calculate(child.getBirthday(),record.getMeasurementDate());
  GrowthAnalysis a=mapper.selectOne(new LambdaQueryWrapper<GrowthAnalysis>().eq(GrowthAnalysis::getGrowthRecordId,record.getId()).eq(GrowthAnalysis::getStandardCode,code));
  boolean create=a==null;
  if(create)a=new GrowthAnalysis();
  a.setGrowthRecordId(record.getId());a.setChildId(child.getId());a.setStandardCode(code);a.setAgeMonths(age.totalMonths());
  a.setStandardVersion(null);a.setSource(null);
  a.setHeightZScore(null);a.setHeightPercentile(null);a.setWeightZScore(null);a.setWeightPercentile(null);a.setBmiZScore(null);a.setBmiPercentile(null);
  var notes=new ArrayList<String>();int supported=0;
  for(var metric: new GrowthMetric[]{GrowthMetric.HEIGHT_FOR_AGE,GrowthMetric.WEIGHT_FOR_AGE,GrowthMetric.BMI_FOR_AGE}) {
   try{
    var value=switch(metric){case HEIGHT_FOR_AGE->record.getHeightCm();case WEIGHT_FOR_AGE->record.getWeightKg();default->record.getBmi();};
    var result=standards.assess(code,child.getGender(),age,metric,value);
    switch(metric){case HEIGHT_FOR_AGE->{a.setHeightZScore(result.zScore());a.setHeightPercentile(result.percentile());}case WEIGHT_FOR_AGE->{a.setWeightZScore(result.zScore());a.setWeightPercentile(result.percentile());}default->{a.setBmiZScore(result.zScore());a.setBmiPercentile(result.percentile());}}
    a.setStandardVersion(result.standardVersion());a.setSource(result.source());supported++;
   }catch(BusinessException unsupported){notes.add(metric+": "+unsupported.getMessage());}
  }
  a.setAnalysisStatus(supported==3?GrowthAnalysisStatus.COMPLETED:supported==0?GrowthAnalysisStatus.UNSUPPORTED:GrowthAnalysisStatus.PARTIAL);
  a.setNote(String.join("; ",notes));a.setCalculatedAt(LocalDateTime.now());a.setStatus("ACTIVE");
  if(create) {
   try { mapper.insert(a); }
   catch(org.springframework.dao.DuplicateKeyException race) {
    var current=mapper.selectOne(new LambdaQueryWrapper<GrowthAnalysis>().eq(GrowthAnalysis::getGrowthRecordId,record.getId()).eq(GrowthAnalysis::getStandardCode,code).last("FOR UPDATE"));
    if(current==null)throw race;
    a.setId(current.getId());mapper.updateById(a);
   }
  } else mapper.updateById(a);
  return a;
 }
 @Transactional public void recalculate(Child child,GrowthStandardCode code) {
  for(var record:records.selectList(new LambdaQueryWrapper<GrowthRecord>().eq(GrowthRecord::getChildId,child.getId()))) recalculate(child,record,code);
 }
}
