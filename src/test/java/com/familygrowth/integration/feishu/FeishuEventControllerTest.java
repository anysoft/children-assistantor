package com.familygrowth.integration.feishu;

import com.familygrowth.system.user.service.UserAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class FeishuEventControllerTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test void disabledIntegrationRejectsForgedCallback() {
        var controller = controller(new FeishuProperties(false, "", "", "", "", "", "", List.of(), List.of()));
        assertThatThrownBy(() -> controller.events(json.readTree("{\"token\":\"forged\"}")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(404));
    }

    @Test void enabledIntegrationFailsClosedWithoutVerificationToken() {
        var controller = controller(new FeishuProperties(true, "app", "secret", "", "", "", "", List.of(), List.of("oc_allowed")));
        assertThatThrownBy(() -> controller.events(json.readTree("{\"token\":\"forged\"}")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(503));
    }

    @Test void validChallengeRequiresMatchingVerificationToken() {
        var controller = controller(new FeishuProperties(true, "app", "secret", "verify-me", "", "", "", List.of(), List.of("oc_allowed")));
        assertThatThrownBy(() -> controller.events(json.readTree("{\"token\":\"wrong\",\"challenge\":\"x\"}")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(403));
        assertThat(controller.events(json.readTree("{\"token\":\"verify-me\",\"challenge\":\"ok\"}")))
                .containsEntry("challenge", "ok");
    }

    private FeishuEventController controller(FeishuProperties properties) {
        return new FeishuEventController(properties, mock(FeishuClient.class), mock(FeishuCommandService.class),
                mock(FeishuBindingService.class), mock(UserAccountService.class), json);
    }
}
