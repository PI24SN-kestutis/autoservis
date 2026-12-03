package lt.autoservisas.web.api;

import static lt.autoservisas.web.api.ApiHeaders.ROLE;
import static lt.autoservisas.web.api.ApiHeaders.USER;

import lt.autoservisas.app.AutoservisService;
import lt.autoservisas.app.StoredOrder;
import lt.autoservisas.domain.estimate.Estimate;
import lt.autoservisas.domain.security.Role;
import lt.autoservisas.web.api.ApiRequests.AddLine;
import lt.autoservisas.web.api.ApiRequests.ChangeStatus;
import lt.autoservisas.web.api.ApiRequests.CreateOrder;
import lt.autoservisas.web.api.ApiViews.OrderView;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final AutoservisService service;

    public OrderController(AutoservisService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<OrderView> create(@RequestHeader(value = ROLE, required = false) String roleId,
            @RequestHeader(value = USER, required = false) String user, @RequestBody CreateOrder body) {
        Role role = ApiHeaders.role(roleId);
        StoredOrder stored = service.registerOrder(role, user, body.plate(), body.ownerPhone());
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderView.of(stored));
    }

    @GetMapping("/{id}")
    public OrderView get(@RequestHeader(value = ROLE, required = false) String roleId,
            @RequestHeader(value = USER, required = false) String user, @PathVariable long id) {
        return OrderView.of(service.getOrder(ApiHeaders.role(roleId), user, id));
    }

    @PostMapping("/{id}/lines")
    public ResponseEntity<OrderView> addLine(@RequestHeader(value = ROLE, required = false) String roleId,
            @RequestHeader(value = USER, required = false) String user, @PathVariable long id,
            @RequestBody AddLine body) {
        StoredOrder stored = service.addLine(ApiHeaders.role(roleId), user, id, body.description(),
                body.type(), body.quantity(), body.unitPrice());
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderView.of(stored));
    }

    @PostMapping("/{id}/status")
    public OrderView changeStatus(@RequestHeader(value = ROLE, required = false) String roleId,
            @RequestHeader(value = USER, required = false) String user, @PathVariable long id,
            @RequestBody ChangeStatus body) {
        return OrderView.of(service.changeStatus(ApiHeaders.role(roleId), user, id, body.action()));
    }

    @GetMapping("/{id}/estimate")
    public Estimate estimate(@RequestHeader(value = ROLE, required = false) String roleId,
            @RequestHeader(value = USER, required = false) String user, @PathVariable long id,
            @RequestParam(defaultValue = "0") int visits) {
        return service.estimate(ApiHeaders.role(roleId), user, id, visits);
    }
}
