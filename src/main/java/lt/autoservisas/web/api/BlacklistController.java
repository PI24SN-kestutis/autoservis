package lt.autoservisas.web.api;

import static lt.autoservisas.web.api.ApiHeaders.ROLE;

import java.util.List;
import lt.autoservisas.app.AutoservisService;
import lt.autoservisas.domain.security.Role;
import lt.autoservisas.web.api.ApiRequests.AddBlacklistEntry;
import lt.autoservisas.web.api.ApiViews.BlacklistView;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/blacklist")
public class BlacklistController {

    private final AutoservisService service;

    public BlacklistController(AutoservisService service) {
        this.service = service;
    }

    @GetMapping
    public List<BlacklistView> list(@RequestHeader(value = ROLE, required = false) String roleId) {
        Role role = ApiHeaders.role(roleId);
        return service.listBlacklist(role).stream()
                .map(stored -> BlacklistView.of(stored, service.today()))
                .toList();
    }

    @PostMapping
    public ResponseEntity<BlacklistView> add(@RequestHeader(value = ROLE, required = false) String roleId,
            @RequestBody AddBlacklistEntry body) {
        Role role = ApiHeaders.role(roleId);
        var stored = service.addToBlacklist(role, body.plate(), body.ownerPhone(), body.level(),
                body.reason(), body.validUntil());
        return ResponseEntity.status(HttpStatus.CREATED).body(BlacklistView.of(stored, service.today()));
    }

    @DeleteMapping("/{id}")
    public BlacklistView remove(@RequestHeader(value = ROLE, required = false) String roleId,
            @PathVariable int id) {
        var stored = service.removeFromBlacklist(ApiHeaders.role(roleId), id);
        return BlacklistView.of(stored, service.today());
    }
}
