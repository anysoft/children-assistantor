package com.familygrowth.preventive.controller;
import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.preventive.service.*;
import com.familygrowth.preventive.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.stream.Collectors;

@RestController @RequiredArgsConstructor
public class PreventiveSummaryController {
 private final ChildPermissionService permissions;
 private final VaccineService vaccines;
 private final JdbcTemplate db;
 public record Summary(VaccinationScheduleService.Result vaccinationSchedule,
  Map<VaccinationScheduleService.Status,Long> vaccinationCounts,VisionDtos.Exam lastVision,
  DentalDtos.Visit lastDental,PhysicalDtos.Exam lastPhysical) {}
 @GetMapping("/api/v1/children/{childId}/preventive-care/summary")
 public ApiResponse<Summary> summary(@PathVariable long childId) {
  for(var action:new ChildAction[]{ChildAction.VIEW_VACCINE,ChildAction.VIEW_VISION,ChildAction.VIEW_DENTAL,ChildAction.VIEW_PHYSICAL_EXAM})permissions.require(childId,action);
  var schedule=vaccines.schedule(childId);
  var counts=schedule==null?null:schedule.items().stream().collect(Collectors.groupingBy(VaccinationScheduleService.Item::status,Collectors.counting()));
  var vision=db.query("SELECT * FROM child_vision_exam WHERE child_id=? AND deleted=0 ORDER BY exam_date DESC,id DESC LIMIT 1",new DataClassRowMapper<>(VisionDtos.Exam.class),childId);
  var dental=db.query("SELECT * FROM child_dental_visit WHERE child_id=? AND deleted=0 ORDER BY visit_date DESC,id DESC LIMIT 1",new DataClassRowMapper<>(DentalDtos.Visit.class),childId);
  var physical=db.query("SELECT * FROM child_physical_exam WHERE child_id=? AND deleted=0 ORDER BY exam_date DESC,id DESC LIMIT 1",new DataClassRowMapper<>(PhysicalDtos.Exam.class),childId);
  return ApiResponse.success(new Summary(schedule,counts,vision.isEmpty()?null:vision.getFirst(),dental.isEmpty()?null:dental.getFirst(),physical.isEmpty()?null:physical.getFirst()));
 }
}
