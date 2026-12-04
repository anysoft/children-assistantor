package com.familygrowth.daily.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.familygrowth.daily.entity.ChildTimelineEvent;
import org.apache.ibatis.annotations.*;
public interface ChildTimelineEventMapper extends BaseMapper<ChildTimelineEvent> {
 @Insert("""
   INSERT INTO child_timeline_event
   (id,child_id,event_date,event_time,event_at,event_type,title,summary,source_type,source_id,
    actor_user_id,event_level,visibility,dedup_key,status,deleted,created_at,updated_at,created_by,updated_by)
   VALUES (#{id},#{childId},#{eventDate},#{eventTime},#{eventAt},#{eventType},#{title},#{summary},
    #{sourceType},#{sourceId},#{actorUserId},#{eventLevel},#{visibility},#{dedupKey},'ACTIVE',0,
    #{createdAt},#{updatedAt},#{createdBy},#{updatedBy})
   ON DUPLICATE KEY UPDATE
    event_date=VALUES(event_date),event_time=VALUES(event_time),event_at=VALUES(event_at),
    title=VALUES(title),summary=VALUES(summary),actor_user_id=VALUES(actor_user_id),
    event_level=VALUES(event_level),visibility=VALUES(visibility),status='ACTIVE',deleted=0,
    updated_at=VALUES(updated_at),updated_by=VALUES(updated_by)
   """)
 int upsertSnapshot(ChildTimelineEvent event);
}
