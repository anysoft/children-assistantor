package com.familygrowth.daily.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.familygrowth.daily.entity.ChildDailyRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
public interface ChildDailyRecordMapper extends BaseMapper<ChildDailyRecord>{
 // Serialize same-child summary writes before a first daily row exists, across application instances.
 @Select("SELECT id FROM child WHERE id = #{childId} AND deleted = 0 FOR UPDATE")
 Long lockChild(@Param("childId") long childId);

 @Select("SELECT * FROM child_daily_record WHERE child_id = #{childId} AND record_date = #{date} AND deleted = 0 LIMIT 1 FOR UPDATE")
 ChildDailyRecord findCurrent(@Param("childId") long childId, @Param("date") java.time.LocalDate date);
}
