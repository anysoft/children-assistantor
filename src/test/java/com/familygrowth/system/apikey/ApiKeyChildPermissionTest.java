package com.familygrowth.system.apikey;

import com.familygrowth.activity.service.ActivityTaskIntegrationService;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.children.entity.Child;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.children.service.ChildService;
import com.familygrowth.common.exception.GlobalExceptionHandler;
import com.familygrowth.course.service.CourseService;
import com.familygrowth.course.service.ScheduleService;
import com.familygrowth.daily.entity.ChildDailyTask;
import com.familygrowth.daily.enums.DailyTaskStatus;
import com.familygrowth.daily.enums.DailyTaskType;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.mapper.ChildDailySettingMapper;
import com.familygrowth.daily.mapper.ChildDailyTaskMapper;
import com.familygrowth.daily.mapper.ChildDailyTaskTemplateMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.daily.service.DailyRecordService;
import com.familygrowth.daily.service.DailyTaskEvaluationService;
import com.familygrowth.daily.service.DailyTaskService;
import com.familygrowth.growth.service.GrowthRecordService;
import com.familygrowth.member.entity.ChildMember;
import com.familygrowth.member.enums.ChildMemberRole;
import com.familygrowth.member.mapper.ChildMemberMapper;
import com.familygrowth.member.service.ChildMemberService;
import com.familygrowth.member.service.ChildOwnershipService;
import com.familygrowth.member.service.ChildPermissionService;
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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The key remains authenticated while the real child authorization service re-reads membership. */
class ApiKeyChildPermissionTest {
    private final ChildMemberMapper memberMapper = mock(ChildMemberMapper.class);
    private final ChildMapper childMapper = mock(ChildMapper.class);
    private final ChildDailyTaskMapper taskMapper = mock(ChildDailyTaskMapper.class);
    private final AuditService audit = mock(AuditService.class);
    private final ChildTimeService time = mock(ChildTimeService.class);
    private final AtomicReference<ChildMember> membership = new AtomicReference<>();
    private MockMvc mvc;

    @BeforeEach void init() {
        ChildPermissionService permissions = new ChildPermissionService(memberMapper);
        ChildService children = new ChildService(childMapper, memberMapper, mock(ChildOwnershipService.class), permissions, audit);
        ScheduleService schedules = mock(ScheduleService.class);
        DailyTaskService tasks = new DailyTaskService(mock(ChildDailyTaskTemplateMapper.class), taskMapper,
                permissions, time, audit, schedules, mock(ChildDailySettingMapper.class),
                mock(DailyTaskEvaluationService.class), mock(ChildDailyRecordMapper.class),
                mock(SleepTaskIntegrationService.class), mock(ActivityTaskIntegrationService.class));
        AgentController controller = new AgentController(children, mock(ChildMemberService.class), permissions,
                mock(DailyRecordService.class), tasks, time, mock(GrowthRecordService.class),
                mock(AlertService.class), mock(CourseService.class), schedules);
        mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();

        when(memberMapper.selectOne(any())).thenAnswer(invocation -> membership.get());
        membership.set(member(ChildMemberRole.CHILD_OWNER, "ACTIVE"));
        Child child = new Child();
        child.setId(1L);
        child.setName("受关爱儿童");
        when(childMapper.selectById(1L)).thenReturn(child);
        when(time.now(1L)).thenReturn(LocalDateTime.of(2026, 12, 5, 12, 0));

        var authentication = new UsernamePasswordAuthenticationToken(new CurrentUser(100L, "guardian", Set.of()), null, List.of());
        authentication.setDetails(new ApiKeyContext(10L, "care-agent", Set.of("CHILD_READ", "TASK_WRITE"), Set.of(1L)));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @AfterEach void clearAuthentication() { SecurityContextHolder.clearContext(); }

    @Test void removingMembershipImmediatelyBlocksTheSameKeysPreviouslyAuthorizedChildRead() throws Exception {
        mvc.perform(get("/api/v1/agent/children/1")).andExpect(status().isOk());

        membership.set(null);
        mvc.perform(get("/api/v1/agent/children/1")).andExpect(status().isForbidden());

        verify(memberMapper, times(2)).selectOne(any());
        verify(childMapper, times(1)).selectById(1L);
    }

    @Test void disablingMembershipImmediatelyBlocksTheSameKeysPreviouslyAuthorizedChildRead() throws Exception {
        mvc.perform(get("/api/v1/agent/children/1")).andExpect(status().isOk());

        membership.set(member(ChildMemberRole.CHILD_OWNER, "DISABLED"));
        mvc.perform(get("/api/v1/agent/children/1")).andExpect(status().isForbidden());

        verify(memberMapper, times(2)).selectOne(any());
        verify(childMapper, times(1)).selectById(1L);
    }

    @Test void downgradingToViewerKeepsReadsButImmediatelyRejectsTheSameKeysTaskWriteScope() throws Exception {
        ChildDailyTask task = new ChildDailyTask();
        task.setId(99L);
        task.setChildId(1L);
        task.setTaskType(DailyTaskType.CUSTOM);
        task.setTaskStatus(DailyTaskStatus.PENDING);
        when(taskMapper.selectById(99L)).thenReturn(task);

        mvc.perform(patch("/api/v1/agent/children/1/daily-tasks/99")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk());
        assertThat(task.getTaskStatus()).isEqualTo(DailyTaskStatus.COMPLETED);

        membership.set(member(ChildMemberRole.VIEWER, "ACTIVE"));
        mvc.perform(get("/api/v1/agent/children/1")).andExpect(status().isOk());
        mvc.perform(patch("/api/v1/agent/children/1/daily-tasks/99")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SKIPPED\"}"))
                .andExpect(status().isForbidden());

        verify(memberMapper, times(3)).selectOne(any());
        verify(taskMapper, times(1)).selectById(99L);
        verify(taskMapper, times(1)).updateById(any(ChildDailyTask.class));
        assertThat(task.getTaskStatus()).isEqualTo(DailyTaskStatus.COMPLETED);
    }

    private ChildMember member(ChildMemberRole role, String status) {
        ChildMember member = new ChildMember();
        member.setId(5L);
        member.setUserId(100L);
        member.setChildId(1L);
        member.setMemberRole(role);
        member.setStatus(status);
        return member;
    }
}
