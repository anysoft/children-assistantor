package com.familygrowth.growth.service;
import com.familygrowth.growth.entity.GrowthRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
@Service @RequiredArgsConstructor
public class GrowthTrendService {
 private final GrowthProperties properties;
 public record Change(long intervalDays,BigDecimal heightDeltaCm,BigDecimal weightDeltaKg,BigDecimal bmiDelta) {}
 public record Trend(GrowthRecord latest,GrowthRecord previous,Change period3m,Change period6m,Change period12m,Double heightVelocityCmPerYear,Double weightVelocityKgPerYear,Double weightVelocityKgPerMonth) {}
 public Change rangeChange(List<GrowthRecord> records) {
  var rows=dailyLatest(records);if(rows.size()<2)return null;var first=rows.getFirst();var last=rows.getLast();
  return new Change(ChronoUnit.DAYS.between(first.getMeasurementDate(),last.getMeasurementDate()),last.getHeightCm().subtract(first.getHeightCm()),last.getWeightKg().subtract(first.getWeightKg()),last.getBmi().subtract(first.getBmi()));
 }
 public List<GrowthRecord> dailyLatest(List<GrowthRecord> records) {
  var sorted=records.stream().sorted(Comparator.comparing(GrowthRecord::getMeasurementDate).thenComparing(GrowthRecord::getCreatedAt,Comparator.nullsFirst(Comparator.naturalOrder())).thenComparing(GrowthRecord::getId,Comparator.nullsFirst(Comparator.naturalOrder()))).toList();
  var byDate=new TreeMap<java.time.LocalDate,GrowthRecord>();sorted.forEach(r->byDate.put(r.getMeasurementDate(),r));return new ArrayList<>(byDate.values());
 }
 public Trend calculate(List<GrowthRecord> records) {
  var rows=dailyLatest(records);if(rows.isEmpty())return new Trend(null,null,null,null,null,null,null,null);
  var latest=rows.getLast();GrowthRecord previous=rows.size()>1?rows.get(rows.size()-2):null;
  GrowthRecord base=rows.stream().filter(r->ChronoUnit.DAYS.between(r.getMeasurementDate(),latest.getMeasurementDate())>=properties.getMinimumIntervalDays()).reduce((a,b)->b).orElse(null);
  Double hv=null,wv=null;
  if(base!=null){long days=ChronoUnit.DAYS.between(base.getMeasurementDate(),latest.getMeasurementDate());hv=latest.getHeightCm().subtract(base.getHeightCm()).doubleValue()*365.25/days;wv=latest.getWeightKg().subtract(base.getWeightKg()).doubleValue()*365.25/days;}
  return new Trend(latest,previous,period(rows,latest,3),period(rows,latest,6),period(rows,latest,12),hv,wv,wv==null?null:wv/12);
 }
 private Change period(List<GrowthRecord> rows,GrowthRecord latest,int months) {
  var target=latest.getMeasurementDate().minusMonths(months);
  var base=rows.stream().filter(r->!r.getMeasurementDate().isAfter(target)).reduce((a,b)->b).orElse(null);
  if(base==null||base.getMeasurementDate().isBefore(target.minusDays(45)))return null;
  return new Change(ChronoUnit.DAYS.between(base.getMeasurementDate(),latest.getMeasurementDate()),latest.getHeightCm().subtract(base.getHeightCm()),latest.getWeightKg().subtract(base.getWeightKg()),latest.getBmi().subtract(base.getBmi()));
 }
}
