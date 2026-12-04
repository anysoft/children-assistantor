package com.familygrowth.preventive.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.preventive.dto.VaccineDtos.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.*;
import java.util.*;

@Service @Validated @RequiredArgsConstructor
public class VaccineService {
    private final JdbcTemplate db;
    private final ChildMapper children;
    private final ChildDailyRecordMapper locks;
    private final ChildPermissionService permissions;
    private final ChildTimeService childTime;
    private final Clock clock;
    private final VaccinationScheduleService engine;
    private final TimelineService timeline;
    private final AuditService audit;

    public List<Definition> definitions(long childId) {
        permissions.require(childId, ChildAction.VIEW_VACCINE);
        return definitionsQuery();
    }

    @PreAuthorize("hasAuthority('VACCINATION_STANDARD_MANAGE')")
    public List<Definition> adminDefinitions() { return definitionsQuery(); }

    private List<Definition> definitionsQuery() {
        return db.query("SELECT * FROM vaccine_definition WHERE status='ACTIVE' ORDER BY vaccine_code", mapper(Definition.class));
    }

    @PreAuthorize("hasAuthority('VACCINATION_STANDARD_MANAGE')")
    @Transactional
    public Definition createDefinition(@Valid DefinitionRequest r) {
        long id = IdWorker.getId();
        db.update("INSERT INTO vaccine_definition(id,vaccine_code,name_cn,name_en,disease_name_cn,vaccine_type,manufacturer,description) VALUES(?,?,?,?,?,?,?,?)",
                id, r.vaccineCode().trim(), r.nameCn().trim(), r.nameEn(), r.diseaseNameCn(), r.vaccineType().name(), r.manufacturer(), r.description());
        audit.record("CREATE_VACCINE_DEFINITION", "VACCINE_DEFINITION", id, null, "code=" + r.vaccineCode());
        return definition(id);
    }

    private Definition definition(long id) {
        return one("SELECT * FROM vaccine_definition WHERE id=? AND status='ACTIVE'", Definition.class, "疫苗定义", id);
    }

    public List<StandardRow> standards(long childId) {
        permissions.require(childId, ChildAction.VIEW_VACCINE);
        return standardsQuery();
    }

    @PreAuthorize("hasAuthority('VACCINATION_STANDARD_MANAGE')")
    public List<StandardRow> adminStandards() { return standardsQuery(); }

    private List<StandardRow> standardsQuery() {
        return db.query("SELECT * FROM vaccination_schedule_standard WHERE status='PUBLISHED' ORDER BY effective_from DESC,id DESC", mapper(StandardRow.class));
    }

    /** Atomic JSON import and publication. Published versions are append-only through this API. */
    @PreAuthorize("hasAuthority('VACCINATION_STANDARD_MANAGE')")
    @Transactional
    public StandardRow importStandard(@Valid ImportRequest r) {
        long id = IdWorker.getId();
        try {
            new VaccinationScheduleService.Standard(id, r.standardCode(), r.version(), r.countryCode(), r.regionCode(),
                    r.sourceName(), URI.create(r.sourceUrl()), r.effectiveFrom(), r.effectiveTo(), r.sourceVerified());
        } catch (IllegalArgumentException ex) { throw new BusinessException("计划来源或有效日期无效"); }
        Set<String> doses = new HashSet<>();
        for (var e : r.entries()) {
            definition(e.vaccineId());
            try { new VaccinationScheduleService.Entry(1, id, e.vaccineId(), e.doseNumber(),
                    e.recommendedAgeMinDays(), e.recommendedAgeMaxDays(), e.recommendedIntervalDays()); }
            catch (IllegalArgumentException ex) { throw new BusinessException("剂次年龄或间隔配置无效"); }
            if (!doses.add(e.vaccineId() + ":" + e.doseNumber())) throw new BusinessException("同一版本的疫苗剂次重复");
        }
        db.update("INSERT INTO vaccination_schedule_standard(id,standard_code,standard_name,country_code,region_code,version,source_name,source_url,effective_from,effective_to,verified_by,verified_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,UTC_TIMESTAMP(3))",
                id, r.standardCode().trim(), r.standardName().trim(), r.countryCode().trim(),
                r.regionCode() == null ? "" : r.regionCode().trim(), r.version().trim(), r.sourceName().trim(),
                r.sourceUrl(), r.effectiveFrom(), r.effectiveTo(), SecurityUtils.currentUser().id());
        for (var e : r.entries()) db.update("INSERT INTO vaccination_schedule_entry(id,schedule_standard_id,vaccine_id,dose_number,recommended_age_min_days,recommended_age_max_days,recommended_interval_days,is_required,notes,sort_order) VALUES(?,?,?,?,?,?,?,?,?,?)",
                IdWorker.getId(), id, e.vaccineId(), e.doseNumber(), e.recommendedAgeMinDays(), e.recommendedAgeMaxDays(),
                e.recommendedIntervalDays(), e.isRequired(), e.notes(), e.sortOrder());
        audit.record("PUBLISH_VACCINATION_STANDARD", "VACCINATION_STANDARD", id, null, "version=" + r.version() + "; human source verification");
        return standard(id);
    }

    private StandardRow standard(long id) {
        return one("SELECT * FROM vaccination_schedule_standard WHERE id=? AND status='PUBLISHED'", StandardRow.class, "已发布接种标准", id);
    }

    public List<EntryRow> entries(long childId, long standardId) {
        permissions.require(childId, ChildAction.VIEW_VACCINE); standard(standardId);
        return entriesQuery(standardId);
    }

    @PreAuthorize("hasAuthority('VACCINATION_STANDARD_MANAGE')")
    public List<EntryRow> adminEntries(long standardId) { standard(standardId); return entriesQuery(standardId); }

    private List<EntryRow> entriesQuery(long standardId) {
        return db.query("SELECT * FROM vaccination_schedule_entry WHERE schedule_standard_id=? AND status='ACTIVE' ORDER BY sort_order,id",
                mapper(EntryRow.class), standardId);
    }

    public Setting setting(long childId) {
        permissions.require(childId, ChildAction.VIEW_VACCINE);
        return settingQuery(childId);
    }

    private Setting settingQuery(long childId) {
        var rows = db.query("SELECT * FROM child_vaccination_setting WHERE child_id=?", mapper(Setting.class), childId);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Setting saveSetting(long childId, @Valid SettingRequest r) {
        lock(childId); var standard = standard(r.scheduleStandardId()); var today = childTime.today(childId);
        // A previously selected historical version remains readable; a new selection must be effective now.
        if (today.isBefore(standard.effectiveFrom()) || standard.effectiveTo() != null && today.isAfter(standard.effectiveTo()))
            throw new BusinessException("请选择当前有效的接种标准；历史记录保留原版本");
        db.update("INSERT INTO child_vaccination_setting(child_id,schedule_standard_id,reminder_enabled,remind_days_before) VALUES(?,?,?,?) ON DUPLICATE KEY UPDATE schedule_standard_id=?,reminder_enabled=?,remind_days_before=?,updated_at=UTC_TIMESTAMP(3)",
                childId, r.scheduleStandardId(), r.reminderEnabled(), r.remindDaysBefore(), r.scheduleStandardId(), r.reminderEnabled(), r.remindDaysBefore());
        audit.record("UPDATE_VACCINATION_SETTING", "CHILD_VACCINATION_SETTING", childId, childId, "standard=" + r.scheduleStandardId());
        return settingQuery(childId);
    }

    /** Null means the family has not selected a standard, never an empty/healthy schedule. */
    @Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
    public VaccinationScheduleService.Result schedule(long childId) {
        permissions.require(childId, ChildAction.VIEW_VACCINE);
        return scheduleForReminder(childId);
    }

    // Package-private: only the existing scheduler integration may project without a logged-in family member.
    VaccinationScheduleService.Result scheduleForReminder(long childId) {
        var setting = settingQuery(childId);
        if (setting == null) return null;
        var s = standard(setting.scheduleStandardId());
        var reference = new VaccinationScheduleService.Standard(s.id(), s.standardCode(), s.version(), s.countryCode(),
                s.regionCode(), s.sourceName(), URI.create(s.sourceUrl()), s.effectiveFrom(), s.effectiveTo(), true);
        var entries = entriesQuery(s.id()).stream().map(e -> new VaccinationScheduleService.Entry(e.id(), e.scheduleStandardId(),
                e.vaccineId(), e.doseNumber(), e.recommendedAgeMinDays(), e.recommendedAgeMaxDays(), e.recommendedIntervalDays())).toList();
        var records = db.query("SELECT * FROM child_vaccination_record WHERE child_id=? AND deleted=0 ORDER BY vaccinated_at,id",
                mapper(VaccinationRow.class), childId).stream().map(r -> new VaccinationScheduleService.Vaccination(r.id(), childId,
                r.vaccineId(), r.doseNumber(), r.scheduleEntryId(), r.vaccinatedAt())).toList();
        return engine.calculate(childId, children.selectById(childId).getBirthday(), childTime.today(childId), reference,
                entries, records, Set.of(), setting.reminderEnabled(), setting.remindDaysBefore());
    }

    public PageResponse<VaccinationRow> list(long childId, long page, long size) {
        permissions.require(childId, ChildAction.VIEW_VACCINE);
        return recordsQuery(childId, page, size);
    }

    @PreAuthorize("hasAuthority('CHILD_READ')")
    public PageResponse<VaccinationRow> adminRecords(long childId, long page, long size) {
        var rows = recordsQuery(childId, page, size);
        audit.record("ADMIN_READ", "CHILD_VACCINATION_RECORD", null, childId, "explicit child vaccination search");
        return rows;
    }

    private PageResponse<VaccinationRow> recordsQuery(long childId, long page, long size) {
        if (page < 1 || page > 1000000 || size < 1 || size > 100) throw new BusinessException("分页参数无效");
        long count = db.queryForObject("SELECT COUNT(*) FROM child_vaccination_record WHERE child_id=? AND deleted=0", Long.class, childId);
        var rows = db.query("SELECT * FROM child_vaccination_record WHERE child_id=? AND deleted=0 ORDER BY vaccinated_at DESC,id DESC LIMIT ? OFFSET ?",
                mapper(VaccinationRow.class), childId, size, (page-1)*size);
        return new PageResponse<>(rows, count, page, size, (count+size-1)/size);
    }

    public VaccinationRow get(long id) {
        var row = required(id); permissions.require(row.childId(), ChildAction.VIEW_VACCINE); return row;
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public VaccinationRow create(long childId, @Valid VaccinationRequest r) {
        lock(childId); String zone = childTime.zone(childId).getId(); validateRecord(childId, zone, r);
        long id = IdWorker.getId(), user = SecurityUtils.currentUser().id();
        db.update("INSERT INTO child_vaccination_record(id,child_id,vaccine_id,schedule_entry_id,dose_number,vaccinated_at,timezone,institution_name,doctor_name,manufacturer,product_name,batch_number,expiry_date,injection_site,administration_route,record_source,remark,created_by,updated_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id, childId, r.vaccineId(), r.scheduleEntryId(), r.doseNumber(), r.vaccinatedAt(), zone, r.institutionName(),
                r.doctorName(), r.manufacturer(), r.productName(), r.batchNumber(), r.expiryDate(), r.injectionSite(),
                r.administrationRoute(), r.recordSource().name(), r.remark(), user, user);
        var row = required(id); publish(row);
        audit.record("CREATE_VACCINATION", "CHILD_VACCINATION_RECORD", id, childId, "date=" + r.vaccinatedAt());
        return row;
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public VaccinationRow update(long id, @Valid VaccinationRequest r) {
        var old = required(id); lock(old.childId()); old = required(id); validateRecord(old.childId(), old.timezone(), r);
        db.update("UPDATE child_vaccination_record SET vaccine_id=?,schedule_entry_id=?,dose_number=?,vaccinated_at=?,institution_name=?,doctor_name=?,manufacturer=?,product_name=?,batch_number=?,expiry_date=?,injection_site=?,administration_route=?,record_source=?,remark=?,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",
                r.vaccineId(), r.scheduleEntryId(), r.doseNumber(), r.vaccinatedAt(), r.institutionName(), r.doctorName(),
                r.manufacturer(), r.productName(), r.batchNumber(), r.expiryDate(), r.injectionSite(), r.administrationRoute(),
                r.recordSource().name(), r.remark(), SecurityUtils.currentUser().id(), id, old.childId());
        var row = required(id); publish(row);
        audit.record("UPDATE_VACCINATION", "CHILD_VACCINATION_RECORD", id, row.childId(), "date=" + r.vaccinatedAt());
        return row;
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void delete(long id) {
        var row = required(id); lock(row.childId()); row = required(id);
        db.update("UPDATE child_vaccination_record SET deleted=1,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",
                SecurityUtils.currentUser().id(), id, row.childId());
        timeline.removeSource(row.childId(), "VACCINATION", id);
        audit.record("DELETE_VACCINATION", "CHILD_VACCINATION_RECORD", id, row.childId(), "logical deletion");
    }

    private void validateRecord(long childId, String zone, VaccinationRequest r) {
        definition(r.vaccineId());
        LocalDate birthday = children.selectById(childId).getBirthday();
        if (r.vaccinatedAt().isBefore(birthday) || r.vaccinatedAt().isAfter(LocalDate.now(clock.withZone(ZoneId.of(zone)))))
            throw new BusinessException("实际接种日期不能在出生前或未来");
        if (r.scheduleEntryId() != null) {
            var e = one("SELECT * FROM vaccination_schedule_entry WHERE id=? AND status='ACTIVE'", EntryRow.class, "计划剂次", r.scheduleEntryId());
            if (e.vaccineId() != r.vaccineId() || r.doseNumber() != null && e.doseNumber() != r.doseNumber())
                throw new BusinessException("疫苗或剂次与关联计划不一致");
        }
    }

    private void publish(VaccinationRow row) {
        String name = definition(row.vaccineId()).nameCn();
        timeline.publishAt(row.childId(), TimelineEventType.MEDICAL, "疫苗接种记录", name + (row.doseNumber() == null ? "" : " · 第" + row.doseNumber() + "剂"),
                "VACCINATION", row.id(), AlertLevel.INFO, TimelineVisibility.GUARDIAN_ONLY,
                "vaccination:" + row.id(), SecurityUtils.currentUserIdOrNull(), row.vaccinatedAt().atStartOfDay());
    }

    private void lock(long childId) {
        permissions.require(childId, ChildAction.MANAGE_VACCINE);
        if (locks.lockChild(childId) == null) throw new ResourceNotFoundException("儿童", childId);
        permissions.require(childId, ChildAction.MANAGE_VACCINE);
    }
    private VaccinationRow required(long id) {
        return one("SELECT * FROM child_vaccination_record WHERE id=? AND deleted=0", VaccinationRow.class, "接种记录", id);
    }
    private <T> T one(String sql, Class<T> type, String name, long id) {
        var rows = db.query(sql, mapper(type), id);
        if (rows.isEmpty()) throw new ResourceNotFoundException(name, id);
        return rows.getFirst();
    }
    private static <T> DataClassRowMapper<T> mapper(Class<T> type) { return new DataClassRowMapper<>(type); }
}
