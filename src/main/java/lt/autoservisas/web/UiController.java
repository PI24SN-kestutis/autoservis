package lt.autoservisas.web;

import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import lt.autoservisas.app.AutoservisService;
import lt.autoservisas.app.NotFoundException;
import lt.autoservisas.app.StoredOrder;
import lt.autoservisas.domain.blacklist.BlacklistLevel;
import lt.autoservisas.domain.estimate.LineType;
import lt.autoservisas.domain.security.AccessDeniedException;
import lt.autoservisas.domain.security.Action;
import lt.autoservisas.domain.security.Role;
import lt.autoservisas.web.api.ApiViews.BlacklistView;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Simple web pages. There is no login: the visitor picks a role and the choice is kept in the session.
 * Every action goes through {@link AutoservisService}, so the same permission rules as in the REST API apply.
 */
@Controller
public class UiController {

    static final String SESSION_ROLE = "role";
    static final String SESSION_USER = "user";
    private static final String REDIRECT_HOME = "redirect:/";
    private static final String REDIRECT_ORDERS = "redirect:/orders";
    private static final String REDIRECT_BLACKLIST = "redirect:/blacklist";

    private final AutoservisService service;

    public UiController(AutoservisService service) {
        this.service = service;
    }

    // ---- role choice ----

    @PostMapping("/session")
    public String chooseRole(@RequestParam String role, @RequestParam(defaultValue = "") String user,
            HttpSession session, RedirectAttributes redirect) {
        try {
            session.setAttribute(SESSION_ROLE, Role.fromId(role).id());
            session.setAttribute(SESSION_USER, user.trim());
            return REDIRECT_ORDERS;
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_HOME;
        }
    }

    @PostMapping("/session/end")
    public String endSession(HttpSession session) {
        session.invalidate();
        return REDIRECT_HOME;
    }

    // ---- orders ----

    @GetMapping("/orders")
    public String orders(HttpSession session, Model model) {
        Role role = roleOf(session);
        if (role == null) {
            return REDIRECT_HOME;
        }
        String user = userOf(session);
        fillCommon(model, role, user);
        model.addAttribute("orders", service.listOrders(role, user));
        return "orders";
    }

    @PostMapping("/orders")
    public String createOrder(@RequestParam String plate, @RequestParam String ownerPhone,
            HttpSession session, RedirectAttributes redirect) {
        return perform(session, redirect, REDIRECT_ORDERS, "Užsakymas užregistruotas",
                (role, user) -> service.registerOrder(role, user, plate, ownerPhone));
    }

    @GetMapping("/orders/{id}")
    public String order(@PathVariable long id, @RequestParam(defaultValue = "0") int visits,
            HttpSession session, Model model, RedirectAttributes redirect) {
        Role role = roleOf(session);
        if (role == null) {
            return REDIRECT_HOME;
        }
        String user = userOf(session);
        try {
            StoredOrder stored = service.getOrder(role, user, id);
            model.addAttribute("order", stored);
            model.addAttribute("lines", stored.order().lines());
            model.addAttribute("estimate", service.estimate(role, user, id, visits));
            model.addAttribute("visits", visits);
            model.addAttribute("lineTypes", LineType.values());
            fillCommon(model, role, user);
            return "order";
        } catch (AccessDeniedException | NotFoundException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_ORDERS;
        }
    }

    @PostMapping("/orders/{id}/lines")
    public String addLine(@PathVariable long id, @RequestParam String description, @RequestParam String type,
            @RequestParam String quantity, @RequestParam String unitPrice, HttpSession session,
            RedirectAttributes redirect) {
        return perform(session, redirect, "redirect:/orders/" + id, "Eilutė pridėta",
                (role, user) -> service.addLine(role, user, id, description, LineType.valueOf(type),
                        new BigDecimal(quantity.trim()), new BigDecimal(unitPrice.trim())));
    }

    @PostMapping("/orders/{id}/status")
    public String changeStatus(@PathVariable long id, @RequestParam String action, HttpSession session,
            RedirectAttributes redirect) {
        return perform(session, redirect, "redirect:/orders/" + id, "Būsena pakeista",
                (role, user) -> service.changeStatus(role, user, id, action));
    }

    // ---- blacklist ----

    @GetMapping("/blacklist")
    public String blacklist(HttpSession session, Model model, RedirectAttributes redirect) {
        Role role = roleOf(session);
        if (role == null) {
            return REDIRECT_HOME;
        }
        try {
            List<BlacklistView> entries = service.listBlacklist(role).stream()
                    .map(stored -> BlacklistView.of(stored, service.today()))
                    .toList();
            model.addAttribute("entries", entries);
            model.addAttribute("levels", BlacklistLevel.values());
            fillCommon(model, role, userOf(session));
            return "blacklist";
        } catch (AccessDeniedException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_ORDERS;
        }
    }

    @PostMapping("/blacklist")
    public String addToBlacklist(@RequestParam(defaultValue = "") String plate,
            @RequestParam(defaultValue = "") String ownerPhone, @RequestParam String level,
            @RequestParam(defaultValue = "") String reason, @RequestParam(defaultValue = "") String validUntil,
            HttpSession session, RedirectAttributes redirect) {
        return perform(session, redirect, REDIRECT_BLACKLIST, "Įrašas pridėtas į juodąjį sąrašą",
                (role, user) -> service.addToBlacklist(role, plate, ownerPhone, BlacklistLevel.valueOf(level),
                        reason, parseDate(validUntil)));
    }

    @PostMapping("/blacklist/{id}/remove")
    public String removeFromBlacklist(@PathVariable int id, HttpSession session, RedirectAttributes redirect) {
        return perform(session, redirect, REDIRECT_BLACKLIST, "Įrašas pašalintas",
                (role, user) -> service.removeFromBlacklist(role, id));
    }

    // ---- helpers ----

    @FunctionalInterface
    private interface RoleStep {
        void run(Role role, String user);
    }

    private String perform(HttpSession session, RedirectAttributes redirect, String target, String okMessage,
            RoleStep step) {
        Role role = roleOf(session);
        if (role == null) {
            return REDIRECT_HOME;
        }
        try {
            step.run(role, userOf(session));
            redirect.addFlashAttribute("message", okMessage);
        } catch (AccessDeniedException | NotFoundException | IllegalStateException
                | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return target;
    }

    private void fillCommon(Model model, Role role, String user) {
        model.addAttribute("roleId", role.id());
        model.addAttribute("user", user);
        model.addAttribute("canManageOrders", service.isPermitted(role, Action.MANAGE_ORDER));
        model.addAttribute("canViewBlacklist", service.isPermitted(role, Action.VIEW_BLACKLIST));
        model.addAttribute("canManageBlacklist", service.isPermitted(role, Action.MANAGE_BLACKLIST));
    }

    private static Role roleOf(HttpSession session) {
        Object id = session.getAttribute(SESSION_ROLE);
        return id == null ? null : Role.fromId(id.toString());
    }

    private static String userOf(HttpSession session) {
        Object user = session.getAttribute(SESSION_USER);
        return user == null ? "" : user.toString();
    }

    private static LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date (use yyyy-mm-dd): " + text, e);
        }
    }
}
