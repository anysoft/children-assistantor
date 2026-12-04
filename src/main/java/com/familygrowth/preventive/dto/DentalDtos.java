package com.familygrowth.preventive.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import com.familygrowth.preventive.dto.VaccineDtos.RecordSource;
public final class DentalDtos {
 private DentalDtos() {}
 public enum VisitType { ROUTINE_CHECK,FLUORIDE,SEALANT,CARIES_TREATMENT,ORTHODONTIC,TOOTH_EXTRACTION,OTHER }
 public enum EventType { ERUPTED,LOST,CARIES_RECORDED,FILLED,SEALED,FLUORIDE,EXTRACTED,TRAUMA,OTHER }
 public record VisitRequest(@NotNull LocalDate visitDate,@NotNull VisitType visitType,
  @Size(max=200) String institutionName,@Size(max=100) String dentistName,@Positive Long medicalVisitId,
  @Size(max=2000) String summary,@Size(max=2000) String recommendation,LocalDate nextFollowupDate,
  @NotNull RecordSource recordSource) {}
 public record Visit(long id,long childId,LocalDate visitDate,String timezone,String visitType,
  String institutionName,String dentistName,Long medicalVisitId,String summary,String recommendation,
  LocalDate nextFollowupDate,String recordSource) {}
 public record EventRequest(@NotBlank @Pattern(regexp="[1-8][1-8]") String toothCode,
  @NotNull EventType eventType,@NotNull LocalDate eventDate,@Positive Long dentalVisitId,
  @Size(max=2000) String detail,@NotNull RecordSource recordSource) {}
 public record Event(long id,long childId,String toothCode,String eventType,LocalDate eventDate,
  String timezone,Long dentalVisitId,String detail,String recordSource) {}
 public record Tooth(String toothCode,String dentitionType,String nameCn,int quadrant,int position,
  String sourceName,String sourceUrl) {}
 public record Chart(List<Tooth> definitions,List<Event> events) {}
}
