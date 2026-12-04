package com.familygrowth.development;
import com.familygrowth.development.service.DevelopmentAgeService;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.assertj.core.api.Assertions.*;
class DevelopmentAgeServiceTest {
 @Test void derivesStageAtRecordDateRatherThanToday(){var s=new DevelopmentAgeService();var birth=LocalDate.of(2019,1,15);assertThat(s.at(birth,LocalDate.of(2021,1,15)).ageStage()).isEqualTo(DevelopmentAgeService.Stage.TODDLER);assertThat(s.at(birth,LocalDate.of(2026,1,15)).ageStage()).isEqualTo(DevelopmentAgeService.Stage.SCHOOL_AGE);assertThat(s.at(birth,LocalDate.of(2020,1,14)).ageMonths()).isEqualTo(11);}
 @Test void rejectsBeforeBirthAndMarksUnsupportedAge(){var s=new DevelopmentAgeService();var birth=LocalDate.of(2020,2,29);assertThatThrownBy(()->s.at(birth,birth.minusDays(1))).isInstanceOf(com.familygrowth.common.exception.BusinessException.class);assertThat(s.at(birth,birth.plusYears(19)).supported()).isFalse();}
}
