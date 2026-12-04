package com.familygrowth.report.service;
import com.familygrowth.daily.entity.ChildTimelineEvent;import com.familygrowth.daily.enums.TimelineVisibility;
import com.familygrowth.report.domain.ReportTypes.Section;import org.springframework.stereotype.Component;import java.util.*;
@Component public class LongitudinalEventSelector {
 public Section section(ChildTimelineEvent e){if(e.getVisibility()==TimelineVisibility.PRIVATE||e.getVisibility()==TimelineVisibility.ADMIN_ONLY)return null;String source=Objects.toString(e.getSourceType(),"");return switch(source){case "GROWTH_RECORD"->Section.GROWTH;case "VACCINATION"->Section.VACCINATION;case "VISION_EXAM"->Section.VISION;case "DENTAL_VISIT","TOOTH_EVENT"->Section.DENTAL;case "PHYSICAL_EXAM"->Section.PREVENTIVE;case "MEDICAL_VISIT"->Section.MEDICAL;case "HEALTH_EPISODE"->Section.HEALTH;case "DEVELOPMENT_MILESTONE","DEVELOPMENT_ASSESSMENT","DEVELOPMENT_INTEREST","DEVELOPMENT_SCHOOL"->Section.DEVELOPMENT;default->null;};}
}
