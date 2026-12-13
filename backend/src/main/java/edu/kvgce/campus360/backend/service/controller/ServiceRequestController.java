package edu.kvgce.campus360.backend.service.controller;

import edu.kvgce.campus360.backend.service.entity.ServiceRequest.RequestStatus;
import edu.kvgce.campus360.backend.service.service.ServiceRequestService;
import edu.kvgce.campus360.backend.service.service.ServiceRequestService.CreateTicketRequest;
import edu.kvgce.campus360.backend.service.service.ServiceRequestService.TicketResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/service-requests")
public class ServiceRequestController {

    private final ServiceRequestService service;

    public ServiceRequestController(ServiceRequestService service) {
        this.service = service;
    }

    public record UpdateStatusRequest(@NotNull RequestStatus status, Long assignedToUserId) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public TicketResponse submit(@Valid @RequestBody CreateTicketRequest req) {
        return service.submit(req);
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public List<TicketResponse> myRequests() {
        return service.myRequests();
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public TicketResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("@perm.has('SERVICE_REQUEST_HANDLE') or @perm.hasRole('PRINCIPAL') or @perm.hasRole('SUPER_ADMIN')")
    public TicketResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest req) {
        return service.updateStatus(id, req.status(), req.assignedToUserId());
    }
}
