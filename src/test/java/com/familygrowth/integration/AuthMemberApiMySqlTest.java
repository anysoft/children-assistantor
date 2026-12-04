package com.familygrowth.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import jakarta.servlet.Filter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
@SpringBootTest(properties = {
        "spring.datasource.url=${MYSQL_TEST_URL}",
        "spring.datasource.username=${MYSQL_TEST_USER:root}",
        "spring.datasource.password=${MYSQL_TEST_PASSWORD:}",
        "children-assistantor.auth.jwt-secret=auth-member-integration-test-012345678901234567890123456789",
        "children-assistantor.alert.scheduler-cron=-",
        "children-assistantor.daily.task-cron=-",
        "children-assistantor.daily.reminder-cron=-",
        "children-assistantor.feishu.enabled=false"
})
@Transactional
class AuthMemberApiMySqlTest {
    private static final AtomicLong IDS = new AtomicLong(System.currentTimeMillis() * 100);
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter springSecurityFilterChain;
    MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;

    record Tokens(String access, String refresh, String userId) {}

    @BeforeEach void configureMockMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(springSecurityFilterChain).build();
    }

    @Test void familyScenariosEnforceInvitationRolesIdorAndOwnerTransfer() throws Exception {
        Tokens father = register("father" + IDS.incrementAndGet());
        Tokens mother = register("mother" + IDS.incrementAndGet());
        Tokens guardian = register("guardian" + IDS.incrementAndGet());
        Tokens pickup = register("pickup" + IDS.incrementAndGet());
        Tokens outsider = register("outsider" + IDS.incrementAndGet());

        String firstChild = createChild(father.access(), "大宝");
        String secondChild = createChild(father.access(), "小宝");
        String outsiderChild = createChild(outsider.access(), "无关儿童");
        assertThat(firstChild).isNotEqualTo(secondChild);

        JsonNode ownerChildren = getJson("/api/v1/me/children", father.access(), 200).path("data");
        assertThat(ownerChildren.size()).isEqualTo(2);
        assertThat(ownerChildren.get(0).path("memberRole").asText()).isEqualTo("CHILD_OWNER");
        getJson("/api/v1/children/" + outsiderChild, father.access(), 403);

        String courseId = postJson("/api/v1/children/" + firstChild + "/courses",
                Map.of("courseName", "英语", "courseType", "SCHOOL", "status", "ACTIVE"), father.access(), 200)
                .path("data").path("id").asText();
        putJson("/api/v1/courses/" + courseId,
                Map.of("courseName", "越权修改", "courseType", "SCHOOL", "status", "ACTIVE"), outsider.access(), 403);

        String motherInvite = invite(firstChild, father.access(), mother.userId(), "MOTHER", "CHILD_ADMIN");
        postJson("/api/v1/member-invitations/" + motherInvite + "/accept", Map.of(), mother.access(), 200);
        postJson("/api/v1/member-invitations/" + motherInvite + "/accept", Map.of(), mother.access(), 409);
        postJson("/api/v1/children/" + firstChild + "/courses",
                Map.of("courseName", "钢琴", "courseType", "INTEREST", "status", "ACTIVE"), mother.access(), 200);

        String guardianInvite = invite(firstChild, mother.access(), guardian.userId(), "GRANDMOTHER", "GUARDIAN");
        postJson("/api/v1/member-invitations/" + guardianInvite + "/accept", Map.of(), guardian.access(), 200);
        getJson("/api/v1/children/" + firstChild + "/courses", guardian.access(), 200);
        postJson("/api/v1/children/" + firstChild + "/members/invitations",
                Map.of("invitee", "nobody", "relationType", "OTHER", "memberRole", "VIEWER", "expiresInHours", 72), guardian.access(), 403);

        String pickupInvite = invite(firstChild, father.access(), pickup.userId(), "OTHER", "PICKUP_ONLY");
        postJson("/api/v1/member-invitations/" + pickupInvite + "/accept", Map.of(), pickup.access(), 200);
        getJson("/api/v1/children/" + firstChild + "/courses", pickup.access(), 200);
        getJson("/api/v1/children/" + firstChild, pickup.access(), 403);
        getJson("/api/v1/children/" + firstChild + "/alerts", pickup.access(), 403);

        JsonNode memberRows = getJson("/api/v1/children/" + firstChild + "/members", father.access(), 200).path("data");
        String fatherMember = findMember(memberRows, father.userId()).path("id").asText();
        String motherMember = findMember(memberRows, mother.userId()).path("id").asText();
        mvc.perform(delete("/api/v1/children/{childId}/members/{memberId}", firstChild, fatherMember)
                        .header("Authorization", bearer(father.access())))
                .andExpect(status().isForbidden());
        postJson("/api/v1/children/" + firstChild + "/owner-transfer",
                Map.of("newOwnerMemberId", motherMember), father.access(), 200);
        postJson("/api/v1/children/" + firstChild + "/owner-transfer",
                Map.of("newOwnerMemberId", fatherMember), father.access(), 403);
        assertThat(db.queryForObject("SELECT member_role FROM child_member WHERE id=?", String.class, motherMember))
                .isEqualTo("CHILD_OWNER");
    }

    @Test void refreshRotationAdminRbacAndAuditAreEffective() throws Exception {
        Tokens user = register("refresh" + IDS.incrementAndGet());
        JsonNode refreshed = postJson("/api/v1/auth/refresh", Map.of("refreshToken", user.refresh()), null, 200).path("data");
        assertThat(refreshed.path("refreshToken").asText()).isNotEqualTo(user.refresh());
        postJson("/api/v1/auth/refresh", Map.of("refreshToken", user.refresh()), null, 401);

        Tokens admin = register("admin" + IDS.incrementAndGet());
        db.update("INSERT INTO sys_user_role(id,user_id,role_id,created_by) VALUES(?,?,1001,0)", IDS.incrementAndGet(), Long.parseLong(admin.userId()));
        getJson("/api/v1/admin/users", admin.access(), 200);
        getJson("/api/v1/admin/roles", admin.access(), 200);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE operator_user_id=?", Long.class, Long.parseLong(user.userId())))
                .isGreaterThan(0);
    }

    @Test void growthApiScenariosEnforceStandardsRolesIdorAndAdminAudit() throws Exception {
        Tokens owner = register("growth-owner" + IDS.incrementAndGet());
        Tokens childAdmin = register("growth-admin" + IDS.incrementAndGet());
        Tokens guardian = register("growth-guardian" + IDS.incrementAndGet());
        Tokens viewer = register("growth-viewer" + IDS.incrementAndGet());
        Tokens pickup = register("growth-pickup" + IDS.incrementAndGet());
        Tokens outsider = register("growth-outsider" + IDS.incrementAndGet());
        String child = createChild(owner.access(), "生长验收儿童");

        JsonNode first = postJson("/api/v1/children/" + child + "/growth-records",
                Map.of("measurementDate", "2026-03-01", "heightCm", 120.2, "weightKg", 20.4,
                        "bmi", 1, "measurementSource", "HOME"), owner.access(), 200).path("data");
        String recordId = first.path("id").asText();
        assertThat(first.path("bmi").decimalValue()).isNotEqualByComparingTo("1");
        postJson("/api/v1/children/" + child + "/growth-records",
                Map.of("measurementDate", "2026-09-01", "heightCm", 123.5, "weightKg", 21.2,
                        "measurementSource", "HOSPITAL"), owner.access(), 200);
        postJson("/api/v1/children/" + child + "/growth-records",
                Map.of("measurementDate", "2026-09-01", "heightCm", 124.0, "weightKg", 21.3,
                        "measurementSource", "HOME"), owner.access(), 200);
        postJson("/api/v1/children/" + child + "/growth-records",
                Map.of("measurementDate", "2026-09-01", "heightCm", 999, "weightKg", 21.2,
                        "measurementSource", "HOME"), owner.access(), 400);

        JsonNode rows = getJson("/api/v1/children/" + child + "/growth-records", owner.access(), 200).path("data");
        assertThat(rows.path("total").asInt()).isEqualTo(3);
        JsonNode summary = getJson("/api/v1/children/" + child + "/growth/summary?standardCode=WHO", owner.access(), 200).path("data");
        assertThat(summary.path("trend").path("period6m").path("heightDeltaCm").decimalValue()).isEqualByComparingTo("3.8");
        assertThat(getJson("/api/v1/growth-records/" + recordId + "/analysis?standardCode=WHO", owner.access(), 200)
                .path("data").path("standardVersion").asText()).isIn("WHO-2006", "WHO-2007");
        assertThat(getJson("/api/v1/growth-records/" + recordId + "/analysis?standardCode=CHINA", owner.access(), 200)
                .path("data").path("analysisStatus").asText()).isEqualTo("UNSUPPORTED");
        JsonNode standards = getJson("/api/v1/growth-standards", owner.access(), 200).path("data");
        assertThat(standards.toString()).contains("artifactSha256", "WHO-2006", "\"available\":false");

        acceptInvite(child, owner, childAdmin, "MOTHER", "CHILD_ADMIN");
        acceptInvite(child, owner, guardian, "GRANDMOTHER", "GUARDIAN");
        acceptInvite(child, owner, viewer, "OTHER", "VIEWER");
        acceptInvite(child, owner, pickup, "OTHER", "PICKUP_ONLY");

        putJson("/api/v1/growth-records/" + recordId,
                Map.of("measurementDate", "2026-03-01", "heightCm", 121.0, "weightKg", 20.8, "measurementSource", "HOME"), childAdmin.access(), 200);
        postJson("/api/v1/children/" + child + "/growth-records",
                Map.of("measurementDate", "2026-08-01", "heightCm", 123.0, "weightKg", 21.0, "measurementSource", "HOME"), guardian.access(), 200);
        putJson("/api/v1/growth-records/" + recordId,
                Map.of("measurementDate", "2026-03-01", "heightCm", 122.0, "weightKg", 21.0, "measurementSource", "HOME"), guardian.access(), 403);
        getJson("/api/v1/children/" + child + "/growth/summary", viewer.access(), 200);
        postJson("/api/v1/children/" + child + "/growth-records",
                Map.of("measurementDate", "2026-08-01", "heightCm", 123.0, "weightKg", 21.0, "measurementSource", "HOME"), viewer.access(), 403);
        getJson("/api/v1/children/" + child + "/growth/summary", pickup.access(), 403);
        getJson("/api/v1/children/" + child + "/growth-records", outsider.access(), 403);
        getJson("/api/v1/growth-records/" + recordId, outsider.access(), 403);

        Tokens operator = register("growth-operator" + IDS.incrementAndGet());
        db.update("INSERT INTO sys_user_role(id,user_id,role_id,created_by) VALUES(?,?,1003,0)", IDS.incrementAndGet(), Long.parseLong(operator.userId()));
        getJson("/api/v1/admin/growth-records?childId=" + child, operator.access(), 200);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE operator_user_id=? AND action='ADMIN_READ' AND resource_type='GROWTH_RECORD'", Integer.class, Long.parseLong(operator.userId()))).isEqualTo(1);
        Tokens auditor = register("growth-auditor" + IDS.incrementAndGet());
        db.update("INSERT INTO sys_user_role(id,user_id,role_id,created_by) VALUES(?,?,1004,0)", IDS.incrementAndGet(), Long.parseLong(auditor.userId()));
        getJson("/api/v1/admin/growth-records?childId=" + child, auditor.access(), 403);
    }

    @Test void dailyApiCoversFieldPatchesMissingValuesRolesAndAdminAudit() throws Exception {
        Tokens owner=register("daily-owner"+IDS.incrementAndGet());
        Tokens outsider=register("daily-outsider"+IDS.incrementAndGet());
        String child=createChild(owner.access(),"每日验收");
        String otherChild=createChild(owner.access(),"另一个孩子");
        String base="/api/v1/children/"+child;
        String date=getJson(base+"/daily-records/today",owner.access(),200).path("data").path("recordDate").asText();
        JsonNode empty=getJson(base+"/daily-records/"+date,owner.access(),200).path("data");
        assertThat(empty.path("breakfastStatus").asText()).isEqualTo("NOT_RECORDED");
        assertThat(empty.hasNonNull("milkMl")).isFalse();
        patchJson(base+"/daily-records/"+date,Map.of("milkMl",500,"exerciseMinutes",30),owner.access(),200);
        patchJson(base+"/daily-records/"+date,Map.of("breakfastStatus","SKIPPED","waterMl",0,"hasSymptom",false),owner.access(),200);
        JsonNode saved=getJson(base+"/daily-records/"+date,owner.access(),200).path("data");
        assertThat(saved.path("milkMl").asInt()).isEqualTo(500);
        assertThat(saved.path("exerciseMinutes").asInt()).isEqualTo(30);
        assertThat(saved.path("waterMl").asInt()).isZero();
        assertThat(saved.path("hasSymptom").asBoolean()).isFalse();
        patchJson(base+"/daily-records/"+date,Map.of("waterMl",-1),owner.access(),400);
        patchJson(base+"/daily-records/"+date,Map.of("sleepMinutes",9999),owner.access(),400);
        patchJson(base+"/daily-records/"+java.time.LocalDate.parse(date).plusDays(1),Map.of("milkMl",1),owner.access(),400);
        String historical=java.time.LocalDate.parse(date).minusDays(1).toString();
        putJson(base+"/daily-records/"+historical,Map.of("sleepMinutes",540),owner.access(),200);
        JsonNode week=getJson(base+"/daily-summary/week",owner.access(),200).path("data");
        assertThat(week.path("sleepSampleDays").asInt()).isEqualTo(1);
        assertThat(week.path("averageSleepMinutes").asInt()).isEqualTo(540);
        assertThat(week.path("breakfastRecordedDays").asInt()).isEqualTo(1);
        getJson(base+"/daily-summary/"+historical,owner.access(),200);
        assertThat(getJson(base+"/daily-records?page=1&size=1",owner.access(),200).path("data").path("total").asInt()).isEqualTo(2);
        var templateBody=Map.of("taskType","CUSTOM","title","阅读","daysOfWeek","1,2,3,4,5,6,7","startDate",date,"enabled",true);
        String otherTemplate=postJson("/api/v1/children/"+otherChild+"/daily-task-templates",templateBody,owner.access(),200).path("data").path("id").asText();
        putJson(base+"/daily-task-templates/"+otherTemplate,templateBody,owner.access(),404);
        for(String role:java.util.List.of("CHILD_ADMIN","GUARDIAN","VIEWER","PICKUP_ONLY")){
            Tokens member=register("daily-member"+IDS.incrementAndGet());
            acceptInvite(child,owner,member,"OTHER",role);
            boolean readable=!role.equals("PICKUP_ONLY");
            boolean writable=role.equals("CHILD_ADMIN")||role.equals("GUARDIAN");
            getJson(base+"/daily-records/today",member.access(),readable?200:403);
            getJson(base+"/daily-summary/week",member.access(),readable?200:403);
            patchJson(base+"/daily-records/"+date,Map.of("dinnerStatus","NORMAL"),member.access(),writable?200:403);
            postJson(base+"/daily-task-templates",templateBody,member.access(),writable?200:403);
            JsonNode events=getJson(base+"/timeline?eventTypes=DAILY_CHECKIN",member.access(),200).path("data");
            if(role.equals("PICKUP_ONLY"))assertThat(events.path("total").asInt()).isZero();
        }
        getJson(base+"/daily-records/today",outsider.access(),403);
        getJson(base+"/timeline",outsider.access(),403);
        patchJson(base+"/daily-records/"+date,Map.of("milkMl",1),outsider.access(),403);
        getJson("/api/v1/admin/daily-records?childId="+child,owner.access(),403);
        Tokens operator=register("daily-operator"+IDS.incrementAndGet());
        db.update("INSERT INTO sys_user_role(id,user_id,role_id,created_by) VALUES(?,?,1003,0)",IDS.incrementAndGet(),Long.parseLong(operator.userId()));
        getJson("/api/v1/admin/daily-records?childId="+child+"&from="+historical+"&to="+date,operator.access(),200);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE operator_user_id=? AND action='ADMIN_READ' AND resource_type='CHILD_DAILY_RECORD'",Integer.class,Long.parseLong(operator.userId()))).isEqualTo(1);
    }

    private JsonNode patchJson(String path,Object body,String access,int expected) throws Exception {
        return json.readTree(mvc.perform(patch(path).header("Authorization",bearer(access))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().is(expected)).andReturn().getResponse().getContentAsString());
    }

    private Tokens register(String username) throws Exception {
        JsonNode data = postJson("/api/v1/auth/register",
                Map.of("username", username, "password", "StrongPass!123", "nickname", username), null, 200).path("data");
        return new Tokens(data.path("accessToken").asText(), data.path("refreshToken").asText(), data.path("user").path("id").asText());
    }

    private String createChild(String access, String name) throws Exception {
        return postJson("/api/v1/children", Map.of("name", name, "gender", "MALE", "birthday", "2019-01-01", "timezone", "Asia/Shanghai", "status", "ACTIVE"), access, 200)
                .path("data").path("id").asText();
    }

    private String invite(String childId, String access, String inviteeUserId, String relation, String role) throws Exception {
        String username = db.queryForObject("SELECT username FROM sys_user WHERE id=?", String.class, Long.parseLong(inviteeUserId));
        JsonNode invitation = postJson("/api/v1/children/" + childId + "/members/invitations",
                Map.of("invitee", username, "relationType", relation, "memberRole", role, "expiresInHours", 72), access, 200).path("data");
        return invitation.path("inviteUrl").asText().replaceFirst("^.*/invite/", "");
    }

    private void acceptInvite(String childId, Tokens inviter, Tokens invitee, String relation, String role) throws Exception {
        String token = invite(childId, inviter.access(), invitee.userId(), relation, role);
        postJson("/api/v1/member-invitations/" + token + "/accept", Map.of(), invitee.access(), 200);
    }

    private JsonNode findMember(JsonNode rows, String userId) {
        for (JsonNode row : rows) if (row.path("userId").asText().equals(userId)) return row;
        throw new AssertionError("member not found for user " + userId);
    }

    private JsonNode getJson(String path, String access, int expected) throws Exception {
        var request = get(path).accept(MediaType.APPLICATION_JSON);
        if (access != null) request.header("Authorization", bearer(access));
        return json.readTree(mvc.perform(request).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString());
    }

    private JsonNode postJson(String path, Object body, String access, int expected) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (access != null) request.header("Authorization", bearer(access));
        return json.readTree(mvc.perform(request).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString());
    }

    private JsonNode putJson(String path, Object body, String access, int expected) throws Exception {
        var request = put(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (access != null) request.header("Authorization", bearer(access));
        return json.readTree(mvc.perform(request).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString());
    }

    private String bearer(String token) { return "Bearer " + token; }
}
