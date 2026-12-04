package com.familygrowth.sleep.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.sleep.entity.SleepSession;
import com.familygrowth.sleep.mapper.SleepSessionMapper;
import com.familygrowth.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
/** Must run after acquiring the shared child row lock. Half-open UTC intervals allow adjoining sessions. */
@Service @RequiredArgsConstructor
public class SleepOverlapValidator {
 private final SleepSessionMapper sessions;
 public void validate(SleepSession session) {
  var conflicts=sessions.selectList(new LambdaQueryWrapper<SleepSession>().eq(SleepSession::getChildId,session.getChildId())
   .ne(session.getId()!=null,SleepSession::getId,session.getId()).lt(SleepSession::getOnsetUtc,session.getWakeUtc())
   .gt(SleepSession::getWakeUtc,session.getOnsetUtc()).last("LIMIT 1 FOR UPDATE"));
  if(!conflicts.isEmpty())throw new BusinessException("该儿童已有重叠的睡眠记录");
 }
}

