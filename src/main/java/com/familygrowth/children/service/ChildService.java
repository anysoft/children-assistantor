package com.familygrowth.children.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.children.dto.ChildRequest;
import com.familygrowth.children.entity.Child;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.*;
import com.familygrowth.member.entity.ChildMember;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.mapper.ChildMemberMapper;
import com.familygrowth.member.service.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class ChildService {
    private final ChildMapper mapper;
    private final ChildMemberMapper memberMapper;
    private final ChildOwnershipService ownership;
    private final ChildPermissionService permissions;
    private final AuditService audit;

    @Transactional public Child create(ChildRequest request) {
        validateTimezone(request.timezone());
        Child child = new Child();
        copy(request, child);
        mapper.insert(child);
        long userId = SecurityUtils.currentUser().id();
        ownership.createOwner(child.getId(), userId, child.getName());
        audit.record("CREATE", "CHILD", child.getId(), child.getId(), "name=" + child.getName());
        return child;
    }
    @Transactional public Child update(long id, ChildRequest request) {
        permissions.require(id, ChildAction.EDIT_PROFILE);
        validateTimezone(request.timezone());
        Child child = get(id);
        copy(request, child);
        mapper.updateById(child);
        audit.record("UPDATE", "CHILD", id, id, "name=" + child.getName());
        return child;
    }
    public Child getAuthorized(long id) { permissions.require(id, ChildAction.VIEW_PROFILE); return get(id); }
    public Child get(long id) {
        Child child = mapper.selectById(id);
        if (child == null) throw new ResourceNotFoundException("儿童", id);
        return child;
    }
    public PageResponse<Child> list(String name, String status, Long familyId, long page, long size) {
        long userId = SecurityUtils.currentUser().id();
        var memberships = memberMapper.selectList(new LambdaQueryWrapper<ChildMember>()
                .eq(ChildMember::getUserId, userId).eq(ChildMember::getStatus, "ACTIVE"));
        if (memberships.isEmpty()) return new PageResponse<>(java.util.List.of(), 0, page, size, 0);
        var childIds = memberships.stream().map(ChildMember::getChildId).toList();
        var query = new LambdaQueryWrapper<Child>()
                .in(Child::getId, childIds)
                .like(StringUtils.hasText(name), Child::getName, name)
                .eq(StringUtils.hasText(status), Child::getStatus, status)
                .eq(familyId != null, Child::getFamilyId, familyId)
                .orderByDesc(Child::getCreatedAt);
        return PageResponse.of(mapper.selectPage(Page.of(page, Math.min(size, 100)), query));
    }
    @Transactional public void delete(long id) { permissions.require(id, ChildAction.DELETE_CHILD); get(id); mapper.deleteById(id); memberMapper.delete(new LambdaQueryWrapper<ChildMember>().eq(ChildMember::getChildId,id)); audit.record("DELETE","CHILD",id,id,"logical delete"); }
    private void validateTimezone(String timezone) {
        try { ZoneId.of(timezone); } catch (Exception e) { throw new BusinessException("非法时区: " + timezone); }
    }
    private void copy(ChildRequest r, Child c) {
        c.setFamilyId(r.familyId()); c.setName(r.name().trim()); c.setNickname(r.nickname());
        c.setGender(r.gender()); c.setBirthday(r.birthday()); c.setAvatarUrl(r.avatarUrl()); c.setTimezone(r.timezone());
        c.setSchoolName(r.schoolName()); c.setGradeName(r.gradeName()); c.setClassName(r.className());
        c.setBirthHeightCm(r.birthHeightCm()); c.setBirthWeightKg(r.birthWeightKg()); c.setRemark(r.remark());
        c.setStatus(StringUtils.hasText(r.status()) ? r.status() : "ACTIVE");
    }
}
