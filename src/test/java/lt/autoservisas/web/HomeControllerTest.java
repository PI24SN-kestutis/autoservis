package lt.autoservisas.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

/** Unit test: the controller is created directly, without starting Spring. */
class HomeControllerTest {

    private final HomeController controller = new HomeController();

    @Test
    void homeReturnsIndexViewWithApplicationName() {
        Model model = new ConcurrentModel();

        String viewName = controller.home(model);

        assertThat(viewName).isEqualTo("index");
        assertThat(model.getAttribute("appName")).isEqualTo("Autoservisas");
    }
}
