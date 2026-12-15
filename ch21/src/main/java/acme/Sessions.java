package acme;

import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Chapter 5's conversations, kept in memory. */
@Configuration
public class Sessions {

    @Bean
    SessionService sessionService() {
        return inMemory();
    }

    static SessionService inMemory() {
        return DefaultSessionService.builder()
                .sessionRepository(
                        InMemorySessionRepository.builder().build())
                .build();
    }
}
