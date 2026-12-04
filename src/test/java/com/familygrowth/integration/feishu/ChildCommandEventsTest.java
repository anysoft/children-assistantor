package com.familygrowth.integration.feishu;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChildCommandEventsTest {
    final ChildCommandBots bots=mock(ChildCommandBots.class);
    final BotCredentials crypto=mock(BotCredentials.class);
    final ObjectMapper json=new ObjectMapper();
    final ChildCommandEvents events=new ChildCommandEvents(bots,crypto,null,null,null,json,null);

    void enable() {
        var view=new ChildCommandBots.View(true,BotPlatform.LARK,"cli_test",List.of("oc_test"));
        when(bots.find(2)).thenReturn(new ChildCommandBots.Bot(view,"secret","cipher"));
        when(crypto.decrypt("cipher")).thenReturn("verified");
    }

    @Test void challengeUsesSelectedChildToken() {
        enable();
        var body=json.readTree("{\"type\":\"url_verification\",\"token\":\"verified\",\"challenge\":\"abc\"}");
        assertThat(events.events(2,body)).containsEntry("challenge","abc");
        assertThatThrownBy(()->events.events(3,body)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(()->events.events(2,json.readTree("{\"token\":\"wrong\"}"))).isInstanceOf(ResponseStatusException.class);
    }

    @Test void anotherAppCannotUseTheCommandHandler() {
        enable();
        var body=json.readTree("{\"header\":{\"app_id\":\"cli_other\",\"token\":\"verified\",\"event_type\":\"im.message.receive_v1\"}}");
        assertThat(events.events(2,body)).containsEntry("code",0);
    }
}
