package com.familygrowth.growth.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.familygrowth.growth.entity.GrowthRecord;
import org.apache.ibatis.annotations.Mapper;
@Mapper public interface GrowthRecordMapper extends BaseMapper<GrowthRecord> {
 @org.apache.ibatis.annotations.Select("SELECT id FROM child WHERE id = #{childId} AND deleted = 0 FOR UPDATE")
 Long lockChild(@org.apache.ibatis.annotations.Param("childId") long childId);
 @org.apache.ibatis.annotations.Select("SELECT id FROM child_growth_record WHERE id = #{id} AND deleted = 0 FOR UPDATE")
 Long lockRecord(@org.apache.ibatis.annotations.Param("id") long id);
}
