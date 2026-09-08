package com.familygrowth.integration.feishu;
import com.familygrowth.alert.service.AlertService;import com.familygrowth.pickup.entity.PickupRecord;import com.familygrowth.pickup.enums.PickupStatus;import com.familygrowth.pickup.service.PickupService;import org.junit.jupiter.api.*;import org.mockito.*;import java.time.LocalDateTime;import static org.assertj.core.api.Assertions.*;import static org.mockito.Mockito.*;
class FeishuCommandServiceTest {@Mock AlertService alerts;@Mock PickupService pickups;@InjectMocks FeishuCommandService service;@BeforeEach void init(){MockitoAnnotations.openMocks(this);}
 @Test void helpCommand(){assertThat(service.execute(1L,"@机器人 /fg help")).contains("alerts","pickup");}
 @Test void confirmsPickupFromGroup(){PickupRecord r=new PickupRecord();r.setId(12L);r.setPickupStatus(PickupStatus.PICKED_UP);r.setConfirmedAt(LocalDateTime.now());when(pickups.confirmAs(1L,12L)).thenReturn(r);assertThat(service.execute(1L,"/fg pickup 12")).contains("已确认接到");}
}
