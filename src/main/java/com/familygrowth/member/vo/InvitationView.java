package com.familygrowth.member.vo;import com.familygrowth.member.enums.*;import java.time.LocalDateTime;
public record InvitationView(Long id,Long childId,String childName,String inviterName,String inviteeHint,RelationType relationType,ChildMemberRole memberRole,InvitationStatus status,LocalDateTime expiresAt,String inviteUrl){}
