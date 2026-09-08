package com.familygrowth.member.entity;
import com.baomidou.mybatisplus.annotation.TableName;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.member.enums.*;import lombok.*;import java.time.LocalDateTime;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_member") public class ChildMember extends BaseEntity {private Long childId;private Long userId;private RelationType relationType;private ChildMemberRole memberRole;private String displayName;private Boolean isPrimary;private LocalDateTime joinedAt;}
