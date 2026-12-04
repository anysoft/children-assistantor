package com.familygrowth.health.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.familygrowth.health.entity.*;
import com.familygrowth.health.mapper.*;
import com.familygrowth.daily.service.DailySummaryService;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HealthDailySummaryService {
    private final HealthDailyMapper summaries;
    private final SymptomRecordMapper symptoms;
    private final SymptomObservationMapper changes;
    private final TemperatureRecordMapper temperatures;
    private final HealthObservationMapper observations;
    private final BowelRecordMapper bowels;
    private final HealthEpisodeMapper episodes;
    private final SymptomDefinitionMapper definitions;
    private final ChildDailyRecordMapper locks;
    private final HealthCalculationService calculator;
    private final DailySummaryService daily;
    private final Clock clock;

    /** Read persisted domain summaries without recalculating or producing alerts. */
    public java.util.List<HealthDaily> range(long childId,LocalDate from,LocalDate to) {
        return summaries.selectList(new LambdaQueryWrapper<HealthDaily>().eq(HealthDaily::getChildId,childId)
                .between(HealthDaily::getSummaryDate,from,to).orderByAsc(HealthDaily::getSummaryDate));
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public HealthDaily recalculateDay(long childId, LocalDate date) {
        locks.lockChild(childId);
        var symptomRows=symptoms.selectList(new LambdaQueryWrapper<SymptomRecord>().eq(SymptomRecord::getChildId,childId)
                .le(SymptomRecord::getSymptomDate,date).and(q->q.isNull(SymptomRecord::getEndedAt).or().ge(SymptomRecord::getEndedAt,date.atStartOfDay())));
        var ids=symptomRows.stream().map(SymptomRecord::getId).toList();
        var history=ids.isEmpty()?java.util.List.<SymptomObservation>of():changes.selectList(new LambdaQueryWrapper<SymptomObservation>()
                .eq(SymptomObservation::getChildId,childId).in(SymptomObservation::getSymptomRecordId,ids).lt(SymptomObservation::getObservedAt,date.plusDays(1).atStartOfDay()));
        var readingRows=temperatures.selectList(new LambdaQueryWrapper<TemperatureRecord>().eq(TemperatureRecord::getChildId,childId).eq(TemperatureRecord::getTemperatureDate,date));
        var stateRows=observations.selectList(new LambdaQueryWrapper<HealthObservation>().eq(HealthObservation::getChildId,childId).eq(HealthObservation::getObservationDate,date));
        var bowelRows=bowels.selectList(new LambdaQueryWrapper<BowelRecord>().eq(BowelRecord::getChildId,childId).eq(BowelRecord::getBowelDate,date));
        var episodeRows=episodes.selectList(new LambdaQueryWrapper<HealthEpisode>().eq(HealthEpisode::getChildId,childId)
                .lt(HealthEpisode::getStartedAt,date.plusDays(1).atStartOfDay()).and(q->q.isNull(HealthEpisode::getEndedAt).or().ge(HealthEpisode::getEndedAt,date.atStartOfDay())));
        var feverIds=definitions.selectList(new LambdaQueryWrapper<SymptomDefinition>().eq(SymptomDefinition::getSymptomCode,"FEVER"))
                .stream().map(SymptomDefinition::getId).collect(Collectors.toSet());
        var result=calculator.calculate(date,symptomRows,history,readingRows,stateRows,bowelRows,episodeRows,feverIds);
        var row=summaries.selectOne(new LambdaQueryWrapper<HealthDaily>().eq(HealthDaily::getChildId,childId).eq(HealthDaily::getSummaryDate,date));
        boolean created=row==null;
        if(created){row=new HealthDaily();row.setChildId(childId);row.setSummaryDate(date);row.setStatus("ACTIVE");}
        row.setHasActiveSymptom(result.hasActiveSymptom());row.setActiveSymptomCount(result.activeSymptomCount());row.setMaxSymptomSeverity(result.maxSeverity());
        row.setLatestTemperatureCelsius(result.latestTemperature());row.setLatestTemperatureAt(result.latestTemperatureAt());row.setLatestTemperatureSite(result.latestTemperatureSite());
        row.setMaxTemperatureCelsius(result.maxTemperature());row.setTemperatureRecordCount(result.temperatureCount());row.setHasTemperatureRecord(readingRows.isEmpty()?null:true);
        row.setHasFeverRecord(result.hasFeverRecord());row.setAppetiteLevel(result.appetite());row.setEnergyLevel(result.energy());row.setMoodLevel(result.mood());
        row.setStoolStatus(result.stoolStatus());row.setStoolCount(result.stoolCount());row.setOpenEpisodeCount(result.openEpisodeCount());
        row.setCalculationStatus(symptomRows.isEmpty()&&readingRows.isEmpty()&&stateRows.isEmpty()&&bowelRows.isEmpty()&&episodeRows.isEmpty()?"EMPTY":"RECORDED");
        row.setCalculationVersion("HEALTH_V1");row.setCalculatedAt(LocalDateTime.now(clock));
        if(created)summaries.insert(row);else summaries.updateById(row);
        daily.updateHealthSummary(childId,date,new DailySummaryService.HealthValues(result.hasActiveSymptom(),result.hasFeverRecord(),result.maxTemperature(),
                result.stoolStatus(),result.stoolCount(),result.appetite(),result.energy(),result.mood()));
        return row;
    }
}
