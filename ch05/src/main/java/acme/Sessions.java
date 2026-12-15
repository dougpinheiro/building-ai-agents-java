package acme;

import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Where conversations are kept: in memory, for now. */
@Configuration
public class Sessions {

    @Bean
    SessionService sessionService() {
        return DefaultSessionService.builder()
                .sessionRepository(
                        InMemorySessionRepository.builder().build())
                .build();
    }
}
