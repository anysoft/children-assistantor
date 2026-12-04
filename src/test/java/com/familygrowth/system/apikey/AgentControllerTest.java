package com.familygrowth.system.apikey;

import com.familygrowth.activity.service.ActivityTaskIntegrationService;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.children.service.ChildService;
import com.familygrowth.common.exception.GlobalExceptionHandler;
import com.familygrowth.course.service.CourseService;
import com.familygrowth.course.service.ScheduleService;
import com.familygrowth.daily.entity.ChildDailyTask;
import com.familygrowth.daily.enums.DailyTaskStatus;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.mapper.ChildDailySettingMapper;
import com.familygrowth.daily.mapper.ChildDailyTaskMapper;
import com.familygrowth.daily.mapper.ChildDailyTaskTemplateMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.daily.service.DailyRecordService;
import com.familygrowth.daily.service.DailyTaskEvaluationService;
import com.familygrowth.daily.service.DailyTaskService;
import com.familygrowth.growth.service.GrowthRecordService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.enums.ChildMemberRole;
import com.familygrowth.member.enums.RelationType;
import com.familygrowth.member.service.ChildMemberService;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.vo.MyChildView;
import com.familygrowth.sleep.service.SleepTaskIntegrationService;
import com.familygrowth.system.apikey.agent.AgentController;
import com.familygrowth.system.apikey.security.ApiKeyContext;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.CurrentUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AgentControllerTest {
    private static final LocalDate DATE = LocalDate.of(2026, 12, 5);
    private static final Set<String> ALL_SCOPES = Set.of("CHILD_READ", "DAILY_READ", "DAILY_WRITE",
            "GROWTH_READ", "GROWTH_WRITE", "TASK_READ", "TASK_WRITE", "ALERT_READ", "ALERT_WRITE", "COURSE_READ");
    private final ChildService children = mock(ChildService.class);
    private final ChildMemberService members = mock(ChildMemberService.class);
    private final ChildPermissionService permissions = mock(ChildPermissionService.class);
    private final DailyRecordService records = mock(DailyRecordService.class);
    private final DailyTaskService tasks = mock(DailyTaskService.class);
    private final ChildTimeService time = mock(ChildTimeService.class);
    private final GrowthRecordService growth = mock(GrowthRecordService.class);
    private final AlertService alerts = mock(AlertService.class);
    private final CourseService courses = mock(CourseService.class);
    private final ScheduleService schedules = mock(ScheduleService.class);
    private AgentController controller;
    private MockMvc mvc;

    @BeforeEach void init() {
        SecurityContextHolder.clearContext();
        controller = controller(tasks);
        mvc = mvc(controller);
    }

    @AfterEach void clearAuthentication() { SecurityContextHolder.clearContext(); }

    @Test void everyBusinessRouteRejectsMissingScopeBeforeCallingServices() throws Exception {
        authenticate(new ApiKeyContext(10L, "read-only", Set.of(), Set.of(1L)));
        mvc.perform(get("/api/v1/agent/children")).andExpect(status().isForbidden());
        for (MockHttpServletRequestBuilder request : childRequests()) {
            mvc.perform(request).andExpect(status().isForbidden());
        }
        verifyNoInteractions(children, members, permissions, records, tasks, time, growth, alerts, courses, schedules);
    }

    @Test void everyChildRouteRejectsAnUnassignedChildBeforeCallingServices() throws Exception {
        authenticate(new ApiKeyContext(10L, "other-child", ALL_SCOPES, Set.of(2L)));
        for (MockHttpServletRequestBuilder request : childRequests()) {
            mvc.perform(request).andExpect(status().isForbidden());
        }
        verifyNoInteractions(children, members, permissions, records, tasks, time, growth, alerts, courses, schedules);
    }

    @Test void aJwtUserWithoutApiKeyContextCannotCallAgentRoutes() throws Exception {
        authenticate(null);
        for (String path : List.of("/api/v1/agent/me", "/api/v1/agent/children", "/api/v1/agent/children/1")) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(children, members, permissions);
    }

    @Test void aReadKeyCannotWriteEvenWhenTheOwnerCanWrite() throws Exception {
        authenticate(new ApiKeyContext(10L, "observer", Set.of("DAILY_READ", "GROWTH_READ", "TASK_READ", "ALERT_READ"), Set.of(1L)));
        mvc.perform(patch("/api/v1/agent/children/1/daily-records/2026-12-05")
                .contentType(MediaType.APPLICATION_JSON).content("{\"waterMl\":250}")).andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/agent/children/1/daily-tasks/99")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/agent/children/1/alerts/99/ack")).andExpect(status().isForbidden());
        verifyNoInteractions(records, tasks, alerts);
    }

    @Test void alertCannotBeAcknowledgedThroughAnotherChildPath() throws Exception {
        authenticate(new ApiKeyContext(10L, "care", Set.of("ALERT_WRITE"), Set.of(1L)));
        AlertEvent otherChildAlert = new AlertEvent();
        otherChildAlert.setId(99L);
        otherChildAlert.setChildId(2L);
        when(alerts.get(99L)).thenReturn(otherChildAlert);

        mvc.perform(post("/api/v1/agent/children/1/alerts/99/ack")).andExpect(status().isNotFound());

        verify(alerts).get(99L);
        verify(alerts, never()).acknowledge(anyLong());
    }

    @Test void taskBelongingToAnotherChildIsRejectedByTheOriginalServiceWithoutAnUpdate() throws Exception {
        authenticate(new ApiKeyContext(10L, "care", Set.of("TASK_WRITE"), Set.of(1L)));
        ChildDailyTaskMapper taskMapper = mock(ChildDailyTaskMapper.class);
        AuditService audit = mock(AuditService.class);
        DailyTaskService originalService = new DailyTaskService(mock(ChildDailyTaskTemplateMapper.class), taskMapper,
                permissions, time, audit, schedules, mock(ChildDailySettingMapper.class),
                mock(DailyTaskEvaluationService.class), mock(ChildDailyRecordMapper.class),
                mock(SleepTaskIntegrationService.class), mock(ActivityTaskIntegrationService.class));
        ChildDailyTask otherChildTask = new ChildDailyTask();
        otherChildTask.setId(99L);
        otherChildTask.setChildId(2L);
        otherChildTask.setTaskStatus(DailyTaskStatus.PENDING);
        when(taskMapper.selectById(99L)).thenReturn(otherChildTask);

        mvc(controller(originalService)).perform(patch("/api/v1/agent/children/1/daily-tasks/99")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isNotFound());

        verify(permissions).require(1L, ChildAction.MANAGE_DAILY);
        verify(taskMapper).selectById(99L);
        verify(taskMapper, never()).updateById(any(ChildDailyTask.class));
        verifyNoInteractions(audit);
        assertThat(otherChildTask.getTaskStatus()).isEqualTo(DailyTaskStatus.PENDING);
    }

    @Test void readingTasksUsesTheChildLocalDateAndDoesNotGenerateOrRefreshTasks() throws Exception {
        authenticate(new ApiKeyContext(10L, "observer", Set.of("TASK_READ"), Set.of(1L)));
        when(time.today(1L)).thenReturn(DATE);
        when(tasks.list(1L, DATE)).thenReturn(List.of());

        mvc.perform(get("/api/v1/agent/children/1/daily-tasks")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/agent/children/1/daily-tasks").param("date", "2026-12-04"))
                .andExpect(status().isOk());

        verify(time).today(1L);
        verify(tasks).list(1L, DATE);
        verify(tasks).list(1L, DATE.minusDays(1));
        verifyNoMoreInteractions(tasks);
    }

    @Test void childrenRequireBothKeyAssignmentAndCurrentProfilePermission() {
        authenticate(new ApiKeyContext(10L, "family", Set.of("CHILD_READ"), Set.of(1L, 2L)));
        MyChildView allowed = child(1L, ChildMemberRole.GUARDIAN);
        MyChildView pickupOnly = child(2L, ChildMemberRole.PICKUP_ONLY);
        MyChildView unassigned = child(3L, ChildMemberRole.CHILD_OWNER);
        when(members.myChildren()).thenReturn(List.of(allowed, pickupOnly, unassigned));
        when(permissions.can(ChildMemberRole.GUARDIAN, ChildAction.VIEW_PROFILE)).thenReturn(true);
        when(permissions.can(ChildMemberRole.PICKUP_ONLY, ChildAction.VIEW_PROFILE)).thenReturn(false);

        assertThat(controller.children().data()).containsExactly(allowed);
        verify(permissions, never()).can(ChildMemberRole.CHILD_OWNER, ChildAction.VIEW_PROFILE);
    }

    @Test void identityListsOnlyAssignedChildrenThatStillHaveAnActiveRelationship() {
        authenticate(new ApiKeyContext(10L, "daily", Set.of("DAILY_READ"), Set.of(1L, 2L)));
        when(members.myChildren()).thenReturn(List.of(child(1L, ChildMemberRole.GUARDIAN), child(3L, ChildMemberRole.CHILD_OWNER)));

        AgentController.AgentIdentity identity = controller.me().data();

        assertThat(identity.apiKeyId()).isEqualTo(10L);
        assertThat(identity.scopes()).containsExactly("DAILY_READ");
        assertThat(identity.childIds()).containsExactly(1L);
        verifyNoInteractions(children, permissions);
    }

    @Test void paginationIsBoundedBeforeQueryingServices() throws Exception {
        authenticate(new ApiKeyContext(10L, "observer", ALL_SCOPES, Set.of(1L)));
        for (String resource : List.of("daily-records", "growth-records", "alerts")) {
            mvc.perform(get("/api/v1/agent/children/1/" + resource).param("page", "0"))
                    .andExpect(status().isBadRequest());
            mvc.perform(get("/api/v1/agent/children/1/" + resource).param("size", "101"))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(records, growth, alerts);
    }

    @Test void defaultScheduleDatesUseTheChildTimezoneRatherThanTheServerDate() throws Exception {
        authenticate(new ApiKeyContext(10L, "calendar", Set.of("COURSE_READ"), Set.of(1L)));
        when(time.today(1L)).thenReturn(DATE);

        mvc.perform(get("/api/v1/agent/children/1/course-schedules/today")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/agent/children/1/course-schedules/week")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/agent/children/1/course-schedules/week").param("weekOf", "2026-12-01"))
                .andExpect(status().isOk());

        verify(schedules).list(1L, DATE, null);
        verify(schedules).week(1L, DATE);
        verify(schedules).week(1L, LocalDate.of(2026, 12, 1));
        verifyNoMoreInteractions(schedules);
    }

    private List<MockHttpServletRequestBuilder> childRequests() {
        String base = "/api/v1/agent/children/1";
        return List.of(get(base), get(base + "/daily-records"), get(base + "/daily-records/today"),
                get(base + "/daily-records/2026-12-05"),
                put(base + "/daily-records/2026-12-05").contentType(MediaType.APPLICATION_JSON).content("{\"waterMl\":250}"),
                patch(base + "/daily-records/2026-12-05").contentType(MediaType.APPLICATION_JSON).content("{\"waterMl\":250}"),
                get(base + "/growth-records"),
                post(base + "/growth-records").contentType(MediaType.APPLICATION_JSON).content("""
                        {"measurementDate":"2026-12-05","heightCm":120,"weightKg":20,"measurementSource":"HOME"}
                        """),
                get(base + "/daily-tasks"),
                patch(base + "/daily-tasks/99").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"),
                get(base + "/alerts"), post(base + "/alerts/99/ack"), get(base + "/courses"),
                get(base + "/course-schedules"), get(base + "/course-schedules/today"), get(base + "/course-schedules/week"));
    }

    private AgentController controller(DailyTaskService taskService) {
        return new AgentController(children, members, permissions, records, taskService, time, growth, alerts, courses, schedules);
    }

    private MockMvc mvc(AgentController agent) {
        return MockMvcBuilders.standaloneSetup(agent).setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    private void authenticate(ApiKeyContext key) {
        var authentication = new UsernamePasswordAuthenticationToken(new CurrentUser(100L, "owner", Set.of()), null, List.of());
        authentication.setDetails(key);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private MyChildView child(long id, ChildMemberRole role) {
        return new MyChildView(id, "child-" + id, null, null, RelationType.OTHER, role);
    }
}
