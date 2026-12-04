package com.familygrowth.activity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.activity.dto.ActivityTypeRequest;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.mapper.*;
import com.familygrowth.common.exception.*;
import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service @RequiredArgsConstructor
public class ActivityTypeService {
    private final ActivityTypeDefinitionMapper types;
    private final ActivityReferenceStandardMapper standards;
    private final ActivityDurationReferenceMapper ranges;
    private final AuditService audit;

    public List<ActivityTypeDefinition> list(){return types.selectList(new LambdaQueryWrapper<ActivityTypeDefinition>()
            .orderByAsc(ActivityTypeDefinition::getSortOrder).orderByAsc(ActivityTypeDefinition::getId));}
    public record ReferenceData(List<ActivityReferenceStandard> standards,List<ActivityDurationReference> ranges) {}
    public ReferenceData references(){return new ReferenceData(standards.selectList(new LambdaQueryWrapper<ActivityReferenceStandard>().orderByAsc(ActivityReferenceStandard::getId)),
            ranges.selectList(new LambdaQueryWrapper<ActivityDurationReference>().orderByAsc(ActivityDurationReference::getMinAgeMonths)));}
    @Transactional public ActivityTypeDefinition create(ActivityTypeRequest r){
        var row=new ActivityTypeDefinition();row.setActivityCode(r.activityCode());apply(row,r);
        try{types.insert(row);}catch(DuplicateKeyException ex){throw new BusinessException("活动类型编码已存在");}
        audit.record("CREATE_ACTIVITY_TYPE","ACTIVITY_TYPE",row.getId(),null,"code="+row.getActivityCode());return row;
    }
    @Transactional public ActivityTypeDefinition update(long id,ActivityTypeRequest r){
        var row=types.selectOne(new LambdaQueryWrapper<ActivityTypeDefinition>().eq(ActivityTypeDefinition::getId,id).last("FOR UPDATE"));
        if(row==null)throw new ResourceNotFoundException("活动类型",id);
        if(!row.getActivityCode().equals(r.activityCode()))throw new BusinessException("活动类型编码创建后不能修改");
        apply(row,r);types.updateById(row);audit.record("UPDATE_ACTIVITY_TYPE","ACTIVITY_TYPE",id,null,"code="+row.getActivityCode()+",status="+row.getStatus());return row;
    }
    private void apply(ActivityTypeDefinition row,ActivityTypeRequest r){
        row.setNameCn(r.nameCn());row.setNameEn(r.nameEn());row.setCategory(r.category().name());row.setDefaultIntensity(r.defaultIntensity());
        row.setIsExerciseDefault(r.isExerciseDefault());row.setIsOutdoorDefault(r.isOutdoorDefault());row.setIsMvpaDefault(r.defaultIntensity().isMvpa());
        row.setIsBoneStrengtheningDefault(r.isBoneStrengtheningDefault());row.setDescription(r.description());row.setIcon(r.icon());
        row.setSortOrder(r.sortOrder()==null?0:r.sortOrder());row.setStatus(r.status());
    }
}
