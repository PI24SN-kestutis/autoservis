package lt.autoservisas.web.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * API tests: real HTTP layer (MockMvc) on top of the real application, no mocks.
 * Every test uses its own plate number, because the data is shared inside one Spring context.
 */
@SpringBootTest
class ApiIT {

    private static final String MANAGER = "autoserviso.vadovas";
    private static final String MECHANIC = "autoserviso.meistras";
    private static final String OWNER = "auto.savininkas";
    private static final String ADMIN = "sistemos.administratorius";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String role, String user, String body)
            throws Exception {
        if (role != null) {
            request.header("X-Role", role);
        }
        if (user != null) {
            request.header("X-User", user);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    /** Registers an order and returns its id (the order id is the number after "id":). */
    private long createOrder(String role, String user, String plate, String phone) throws Exception {
        String json = send(post("/api/orders"), role, user,
                "{\"plate\":\"" + plate + "\",\"ownerPhone\":\"" + phone + "\"}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int start = json.indexOf("\"id\":") + 5;
        int end = start;
        while (Character.isDigit(json.charAt(end))) {
            end++;
        }
        return Long.parseLong(json.substring(start, end));
    }

    private static final String LINE_LABOR =
            "{\"description\":\"Diagnostics\",\"type\":\"LABOR\",\"quantity\":2,\"unitPrice\":40.00}";
    private static final String LINE_PART =
            "{\"description\":\"Oil filter\",\"type\":\"PART\",\"quantity\":1,\"unitPrice\":20.00}";

    // ---- who is calling ----

    @Test
    void missingRoleIsUnauthorized() throws Exception {
        send(get("/api/orders/1"), null, null, null).andExpect(status().isUnauthorized());
    }

    @Test
    void unknownRoleIsUnauthorized() throws Exception {
        send(get("/api/orders/1"), "hacker", null, null).andExpect(status().isUnauthorized());
    }

    // ---- orders ----

    @Test
    void managerRegistersAndReadsOrder() throws Exception {
        long id = createOrder(MANAGER, "vadovas", "API 001", "+37060010001");

        send(get("/api/orders/" + id), MANAGER, null, null)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("API001")))
                .andExpect(content().string(containsString("REGISTERED")));
    }

    @Test
    void carOwnerCannotRegisterOrder() throws Exception {
        send(post("/api/orders"), OWNER, "+37060010002",
                "{\"plate\":\"API002\",\"ownerPhone\":\"+37060010002\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    void administratorCannotRegisterOrder() throws Exception {
        send(post("/api/orders"), ADMIN, "admin", "{\"plate\":\"API003\",\"ownerPhone\":\"+37060010003\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidPlateIsUnprocessable() throws Exception {
        send(post("/api/orders"), MANAGER, "v", "{\"plate\":\"!\",\"ownerPhone\":\"+37060010004\"}")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void missingFieldsAreUnprocessable() throws Exception {
        send(post("/api/orders"), MANAGER, "v", "{}").andExpect(status().isUnprocessableEntity());
    }

    @Test
    void unknownOrderIsNotFound() throws Exception {
        send(get("/api/orders/999999"), MANAGER, null, null).andExpect(status().isNotFound());
    }

    @Test
    void mechanicSeesOwnOrderButNotAnothersOrder() throws Exception {
        long id = createOrder(MECHANIC, "jonas", "API 005", "+37060010005");

        send(get("/api/orders/" + id), MECHANIC, "jonas", null).andExpect(status().isOk());
        send(get("/api/orders/" + id), MECHANIC, "petras", null).andExpect(status().isForbidden());
    }

    @Test
    void carOwnerSeesOnlyOrderOfHisPhone() throws Exception {
        long id = createOrder(MANAGER, "v", "API006", "+37060010006");

        send(get("/api/orders/" + id), OWNER, "8 600 10006", null).andExpect(status().isOk());
        send(get("/api/orders/" + id), OWNER, "+37060019999", null).andExpect(status().isForbidden());
    }

    // ---- lines and estimate ----

    @Test
    void estimateIsCalculatedFromLines() throws Exception {
        long id = createOrder(MANAGER, "v", "API007", "+37060010007");
        send(post("/api/orders/" + id + "/lines"), MANAGER, null, LINE_LABOR).andExpect(status().isCreated());
        send(post("/api/orders/" + id + "/lines"), MANAGER, null, LINE_PART).andExpect(status().isCreated());

        send(get("/api/orders/" + id + "/estimate"), MANAGER, null, null)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("121.00")));
    }

    @Test
    void loyaltyDiscountIsAppliedFromVisitsParameter() throws Exception {
        long id = createOrder(MANAGER, "v", "API008", "+37060010008");
        send(post("/api/orders/" + id + "/lines"), MANAGER, null, LINE_LABOR).andExpect(status().isCreated());

        send(get("/api/orders/" + id + "/estimate?visits=10"), MANAGER, null, null)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("8.00")));
    }

    @Test
    void lineWithZeroQuantityIsUnprocessable() throws Exception {
        long id = createOrder(MANAGER, "v", "API009", "+37060010009");

        send(post("/api/orders/" + id + "/lines"), MANAGER, null,
                "{\"description\":\"x\",\"type\":\"PART\",\"quantity\":0,\"unitPrice\":1}")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void carOwnerCannotAddLines() throws Exception {
        long id = createOrder(MANAGER, "v", "API010", "+37060010010");

        send(post("/api/orders/" + id + "/lines"), OWNER, "+37060010010", LINE_PART)
                .andExpect(status().isForbidden());
    }

    // ---- status ----

    @Test
    void orderGoesThroughAllStatuses() throws Exception {
        long id = createOrder(MANAGER, "v", "API011", "+37060010011");
        send(post("/api/orders/" + id + "/lines"), MANAGER, null, LINE_PART).andExpect(status().isCreated());

        send(post("/api/orders/" + id + "/status"), MANAGER, null, "{\"action\":\"start\"}")
                .andExpect(status().isOk()).andExpect(content().string(containsString("IN_PROGRESS")));
        send(post("/api/orders/" + id + "/status"), MANAGER, null, "{\"action\":\"complete\"}")
                .andExpect(status().isOk()).andExpect(content().string(containsString("COMPLETED")));
        send(post("/api/orders/" + id + "/status"), MANAGER, null, "{\"action\":\"deliver\"}")
                .andExpect(status().isOk()).andExpect(content().string(containsString("DELIVERED")));
    }

    @Test
    void skippingAStatusIsConflict() throws Exception {
        long id = createOrder(MANAGER, "v", "API012", "+37060010012");

        send(post("/api/orders/" + id + "/status"), MANAGER, null, "{\"action\":\"deliver\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void orderWithoutLinesCannotBeCompleted() throws Exception {
        long id = createOrder(MANAGER, "v", "API013", "+37060010013");
        send(post("/api/orders/" + id + "/status"), MANAGER, null, "{\"action\":\"start\"}")
                .andExpect(status().isOk());

        send(post("/api/orders/" + id + "/status"), MANAGER, null, "{\"action\":\"complete\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void cancelledOrderCannotGetNewLines() throws Exception {
        long id = createOrder(MANAGER, "v", "API014", "+37060010014");
        send(post("/api/orders/" + id + "/status"), MANAGER, null, "{\"action\":\"cancel\"}")
                .andExpect(status().isOk());

        send(post("/api/orders/" + id + "/lines"), MANAGER, null, LINE_PART).andExpect(status().isConflict());
    }

    @Test
    void unknownActionIsUnprocessable() throws Exception {
        long id = createOrder(MANAGER, "v", "API015", "+37060010015");

        send(post("/api/orders/" + id + "/status"), MANAGER, null, "{\"action\":\"explode\"}")
                .andExpect(status().isUnprocessableEntity());
    }

    // ---- blacklist ----

    @Test
    void blockedPlateCannotRegisterOrder() throws Exception {
        send(post("/api/blacklist"), MANAGER, null,
                "{\"plate\":\"BLK 001\",\"level\":\"BLOCKED\",\"reason\":\"Did not pay\"}")
                .andExpect(status().isCreated());

        send(post("/api/orders"), MANAGER, "v", "{\"plate\":\"BLK-001\",\"ownerPhone\":\"+37060020001\"}")
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Did not pay")));
    }

    @Test
    void blockedOwnerPhoneCannotRegisterOrderWithAnotherCar() throws Exception {
        send(post("/api/blacklist"), MANAGER, null,
                "{\"ownerPhone\":\"+37060020002\",\"level\":\"BLOCKED\",\"reason\":\"Abusive\"}")
                .andExpect(status().isCreated());

        send(post("/api/orders"), MANAGER, "v", "{\"plate\":\"BLK002\",\"ownerPhone\":\"8 600 20002\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void warningDoesNotBlockButIsReturned() throws Exception {
        send(post("/api/blacklist"), MANAGER, null,
                "{\"plate\":\"WRN001\",\"level\":\"WARNING\",\"reason\":\"Late payer\"}")
                .andExpect(status().isCreated());

        send(post("/api/orders"), MANAGER, "v", "{\"plate\":\"WRN001\",\"ownerPhone\":\"+37060020003\"}")
                .andExpect(status().isCreated())
                .andExpect(content().string(containsString("Late payer")));
    }

    @Test
    void removedEntryNoLongerBlocks() throws Exception {
        String json = send(post("/api/blacklist"), MANAGER, null,
                "{\"plate\":\"RMV001\",\"level\":\"BLOCKED\",\"reason\":\"Temporary\"}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int start = json.indexOf("\"id\":") + 5;
        int end = start;
        while (Character.isDigit(json.charAt(end))) {
            end++;
        }
        String id = json.substring(start, end);

        send(delete("/api/blacklist/" + id), MANAGER, null, null)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"active\":false")));

        send(post("/api/orders"), MANAGER, "v", "{\"plate\":\"RMV001\",\"ownerPhone\":\"+37060020004\"}")
                .andExpect(status().isCreated())
                .andExpect(content().string(not(containsString("Temporary"))));
    }

    @Test
    void blacklistEntryWithoutReasonIsUnprocessable() throws Exception {
        send(post("/api/blacklist"), MANAGER, null, "{\"plate\":\"RSN001\",\"level\":\"WARNING\"}")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void removingUnknownEntryIsNotFound() throws Exception {
        send(delete("/api/blacklist/999999"), MANAGER, null, null).andExpect(status().isNotFound());
    }

    @Test
    void carOwnerCannotSeeBlacklist() throws Exception {
        send(get("/api/blacklist"), OWNER, "+37060020005", null).andExpect(status().isForbidden());
    }

    @Test
    void mechanicSeesBlacklistButCannotChangeIt() throws Exception {
        send(get("/api/blacklist"), MECHANIC, "jonas", null).andExpect(status().isOk());
        send(post("/api/blacklist"), MECHANIC, "jonas",
                "{\"plate\":\"MCH001\",\"level\":\"WARNING\",\"reason\":\"x\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    void administratorSeesBlacklistButCannotChangeIt() throws Exception {
        send(get("/api/blacklist"), ADMIN, null, null).andExpect(status().isOk());
        send(delete("/api/blacklist/0"), ADMIN, null, null).andExpect(status().isForbidden());
    }
}
