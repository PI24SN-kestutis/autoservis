package lt.autoservisas.config;

import java.time.Clock;
import lt.autoservisas.app.AutoservisService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public AutoservisService autoservisService(Clock clock) {
        return new AutoservisService(clock);
    }
}
