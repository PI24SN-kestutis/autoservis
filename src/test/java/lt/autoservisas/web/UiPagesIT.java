package lt.autoservisas.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import lt.autoservisas.app.AutoservisService;
import lt.autoservisas.domain.estimate.LineType;
import lt.autoservisas.domain.security.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Integration tests of the web pages: the role is kept in the session, pages are rendered by Thymeleaf. */
@SpringBootTest
class UiPagesIT {

    private static final String MANAGER = "autoserviso.vadovas";
    private static final String MECHANIC = "autoserviso.meistras";
    private static final String OWNER = "auto.savininkas";
    private static final String ADMIN = "sistemos.administratorius";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AutoservisService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, String role,
            String user) {
        return request.sessionAttr("role", role).sessionAttr("user", user);
    }

    private long registerOrder(String plate, String phone) {
        return service.registerOrder(Role.AUTOSERVISO_VADOVAS, "v", plate, phone).id();
    }

    // ---- role choice ----

    @Test
    void homePageOffersAllRoles() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("autoserviso.meistras")))
                .andExpect(content().string(containsString("sistemos.administratorius")));
    }

    @Test
    void pagesWithoutRoleSendVisitorHome() throws Exception {
        mockMvc.perform(get("/orders")).andExpect(redirectedUrl("/"));
        mockMvc.perform(get("/blacklist")).andExpect(redirectedUrl("/"));
        mockMvc.perform(get("/orders/1")).andExpect(redirectedUrl("/"));
        mockMvc.perform(post("/orders").param("plate", "A1").param("ownerPhone", "+37060000000"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void chosenRoleIsKeptInTheSession() throws Exception {
        mockMvc.perform(post("/session").param("role", MANAGER).param("user", " vadovas "))
                .andExpect(redirectedUrl("/orders"))
                .andExpect(request().sessionAttribute("role", MANAGER))
                .andExpect(request().sessionAttribute("user", "vadovas"));
    }

    @Test
    void unknownRoleIsRejected() throws Exception {
        mockMvc.perform(post("/session").param("role", "hacker"))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void roleCanBeChanged() throws Exception {
        mockMvc.perform(as(post("/session/end"), MANAGER, "")).andExpect(redirectedUrl("/"));
    }

    // ---- orders ----

    @Test
    void managerSeesOrdersAndRegistrationForm() throws Exception {
        registerOrder("UI 001", "+37060030001");

        mockMvc.perform(as(get("/orders"), MANAGER, ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("UI001")))
                .andExpect(content().string(containsString("Naujas užsakymas")));
    }

    @Test
    void carOwnerSeesOnlyOwnOrdersAndNoRegistrationForm() throws Exception {
        registerOrder("UI 002", "+37060030002");
        registerOrder("UI 003", "+37060030003");

        mockMvc.perform(as(get("/orders"), OWNER, "+37060030002"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("UI002")))
                .andExpect(content().string(not(containsString("UI003"))))
                .andExpect(content().string(not(containsString("Naujas užsakymas"))));
    }

    @Test
    void managerRegistersOrderThroughTheForm() throws Exception {
        mockMvc.perform(as(post("/orders").param("plate", "UI 004").param("ownerPhone", "+37060030004"),
                        MANAGER, ""))
                .andExpect(redirectedUrl("/orders"))
                .andExpect(flash().attribute("message", "Užsakymas užregistruotas"));
    }

    @Test
    void invalidOrderShowsErrorMessage() throws Exception {
        mockMvc.perform(as(post("/orders").param("plate", "!").param("ownerPhone", "+37060030005"),
                        MANAGER, ""))
                .andExpect(redirectedUrl("/orders"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void carOwnerCannotRegisterOrderThroughTheForm() throws Exception {
        mockMvc.perform(as(post("/orders").param("plate", "UI 006").param("ownerPhone", "+37060030006"),
                        OWNER, "+37060030006"))
                .andExpect(redirectedUrl("/orders"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void orderPageShowsLinesAndEstimate() throws Exception {
        long id = registerOrder("UI 007", "+37060030007");
        service.addLine(Role.AUTOSERVISO_VADOVAS, "v", id, "Diagnostics", LineType.LABOR,
                new BigDecimal("2"), new BigDecimal("40.00"));
        service.addLine(Role.AUTOSERVISO_VADOVAS, "v", id, "Oil filter", LineType.PART,
                BigDecimal.ONE, new BigDecimal("20.00"));

        mockMvc.perform(as(get("/orders/" + id), MANAGER, ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Diagnostics")))
                .andExpect(content().string(containsString("121.00")));
    }

    @Test
    void orderPageAppliesLoyaltyDiscount() throws Exception {
        long id = registerOrder("UI 008", "+37060030008");
        service.addLine(Role.AUTOSERVISO_VADOVAS, "v", id, "Work", LineType.LABOR,
                BigDecimal.ONE, new BigDecimal("100.00"));

        mockMvc.perform(as(get("/orders/" + id + "?visits=10"), MANAGER, ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("10.00")));
    }

    @Test
    void carOwnerSeesOrderPageWithoutEditingButtons() throws Exception {
        long id = registerOrder("UI 009", "+37060030009");

        mockMvc.perform(as(get("/orders/" + id), OWNER, "+37060030009"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Nauja eilutė"))));
    }

    @Test
    void foreignOrderIsNotShown() throws Exception {
        long id = registerOrder("UI 010", "+37060030010");

        mockMvc.perform(as(get("/orders/" + id), OWNER, "+37060039999"))
                .andExpect(redirectedUrl("/orders"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void unknownOrderIsNotShown() throws Exception {
        mockMvc.perform(as(get("/orders/999999"), MANAGER, ""))
                .andExpect(redirectedUrl("/orders"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void lineCanBeAddedThroughTheForm() throws Exception {
        long id = registerOrder("UI 011", "+37060030011");

        mockMvc.perform(as(post("/orders/" + id + "/lines").param("description", "Brake pads")
                        .param("type", "PART").param("quantity", "2").param("unitPrice", "35.50"),
                        MANAGER, ""))
                .andExpect(redirectedUrl("/orders/" + id))
                .andExpect(flash().attribute("message", "Eilutė pridėta"));
    }

    @Test
    void invalidLineShowsErrorMessage() throws Exception {
        long id = registerOrder("UI 012", "+37060030012");

        mockMvc.perform(as(post("/orders/" + id + "/lines").param("description", "x")
                        .param("type", "PART").param("quantity", "abc").param("unitPrice", "1"),
                        MANAGER, ""))
                .andExpect(redirectedUrl("/orders/" + id))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void statusCanBeChangedAndWrongStepIsRejected() throws Exception {
        long id = registerOrder("UI 013", "+37060030013");

        mockMvc.perform(as(post("/orders/" + id + "/status").param("action", "start"), MANAGER, ""))
                .andExpect(redirectedUrl("/orders/" + id))
                .andExpect(flash().attribute("message", "Būsena pakeista"));
        mockMvc.perform(as(post("/orders/" + id + "/status").param("action", "deliver"), MANAGER, ""))
                .andExpect(redirectedUrl("/orders/" + id))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void mechanicCannotChangeAnotherMechanicsOrder() throws Exception {
        long id = service.registerOrder(Role.AUTOSERVISO_MEISTRAS, "jonas", "UI 014", "+37060030014").id();

        mockMvc.perform(as(post("/orders/" + id + "/status").param("action", "start"), MECHANIC, "petras"))
                .andExpect(flash().attributeExists("error"));
        mockMvc.perform(as(post("/orders/" + id + "/status").param("action", "start"), MECHANIC, "jonas"))
                .andExpect(flash().attribute("message", "Būsena pakeista"));
    }

    // ---- blacklist ----

    @Test
    void managerSeesBlacklistAndForm() throws Exception {
        mockMvc.perform(as(get("/blacklist"), MANAGER, ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Naujas įrašas")));
    }

    @Test
    void administratorSeesBlacklistWithoutForm() throws Exception {
        mockMvc.perform(as(get("/blacklist"), ADMIN, ""))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Naujas įrašas"))));
    }

    @Test
    void carOwnerCannotOpenBlacklist() throws Exception {
        mockMvc.perform(as(get("/blacklist"), OWNER, "+37060030015"))
                .andExpect(redirectedUrl("/orders"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void blockedCarCannotBeRegisteredAfterBlacklistEntryIsAdded() throws Exception {
        mockMvc.perform(as(post("/blacklist").param("plate", "UI BLK1").param("level", "BLOCKED")
                        .param("reason", "Did not pay").param("validUntil", "2999-01-01"), MANAGER, ""))
                .andExpect(redirectedUrl("/blacklist"))
                .andExpect(flash().attribute("message", "Įrašas pridėtas į juodąjį sąrašą"));

        mockMvc.perform(as(post("/orders").param("plate", "UIBLK1").param("ownerPhone", "+37060030016"),
                        MANAGER, ""))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void blacklistEntryCanBeRemoved() throws Exception {
        int id = service.addToBlacklist(Role.AUTOSERVISO_VADOVAS, "UIRMV1", null,
                lt.autoservisas.domain.blacklist.BlacklistLevel.WARNING, "Temporary", null).id();

        mockMvc.perform(as(post("/blacklist/" + id + "/remove"), MANAGER, ""))
                .andExpect(redirectedUrl("/blacklist"))
                .andExpect(flash().attribute("message", "Įrašas pašalintas"));
    }

    @Test
    void invalidBlacklistInputShowsErrorMessage() throws Exception {
        mockMvc.perform(as(post("/blacklist").param("plate", "UIERR1").param("level", "WARNING")
                        .param("reason", ""), MANAGER, ""))
                .andExpect(flash().attributeExists("error"));
        mockMvc.perform(as(post("/blacklist").param("plate", "UIERR2").param("level", "WARNING")
                        .param("reason", "x").param("validUntil", "tomorrow"), MANAGER, ""))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void mechanicCannotAddToBlacklist() throws Exception {
        mockMvc.perform(as(post("/blacklist").param("plate", "UIMCH1").param("level", "WARNING")
                        .param("reason", "x"), MECHANIC, "jonas"))
                .andExpect(flash().attributeExists("error"));
    }
}
