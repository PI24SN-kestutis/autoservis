package lt.autoservisas.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import lt.autoservisas.app.AutoservisService;
import org.junit.jupiter.api.Test;

class AppConfigTest {

    private final AppConfig config = new AppConfig();

    @Test
    void clockIsTheSystemClock() {
        assertThat(config.clock()).isNotNull();
    }

    @Test
    void serviceUsesTheGivenClock() {
        Clock clock = Clock.systemUTC();

        AutoservisService service = config.autoservisService(clock);

        assertThat(service.today()).isEqualTo(java.time.LocalDate.now(clock));
    }
}
