package com.familygrowth.daily.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.familygrowth.daily.entity.ChildDailyRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;
public interface ChildDailyRecordMapper extends BaseMapper<ChildDailyRecord>{
 // Serialize same-child summary writes before a first daily row exists, across application instances.
 @Select("SELECT id FROM child WHERE id = #{childId} AND deleted = 0 FOR UPDATE")
 Long lockChild(@Param("childId") long childId);

 // lockChild already serializes every write for one child. A locking miss here would
 // gap-lock the shared secondary-index tail and can deadlock first inserts for
 // unrelated children.
 @Select("SELECT * FROM child_daily_record WHERE child_id = #{childId} AND record_date = #{date} AND deleted = 0 LIMIT 1")
 ChildDailyRecord findCurrent(@Param("childId") long childId, @Param("date") java.time.LocalDate date);

 // Insert before a locking read: a missing-key FOR UPDATE can gap-lock other
 // children's inserts. The no-op duplicate branch preserves existing values.
 @Insert("""
   INSERT INTO child_daily_record
     (id,child_id,record_date,record_status,status,appetite_level,energy_level,mood_level,created_by,updated_by)
   VALUES (#{id},#{childId},#{date},'DRAFT','ACTIVE','NOT_RECORDED','NOT_RECORDED','NOT_RECORDED',#{actor},#{actor})
   ON DUPLICATE KEY UPDATE id=id
   """)
 int ensureRow(@Param("id") long id,@Param("childId") long childId,
               @Param("date") java.time.LocalDate date,@Param("actor") long actor);

 @Select("SELECT * FROM child_daily_record WHERE child_id=#{childId} AND record_date=#{date} AND deleted=0 LIMIT 1 FOR UPDATE")
 ChildDailyRecord lockExisting(@Param("childId") long childId,@Param("date") java.time.LocalDate date);
}
