package edu.kvgce.campus360.backend.hostel.controller;

import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.AllocateBedRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.ComplaintRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.CreateBedRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.CreateBlockRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.CreateHostelRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.CreateRoomRequest;
import edu.kvgce.campus360.backend.hostel.service.HostelService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hostels")
public class HostelController {

    private final HostelService service;

    public HostelController(HostelService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('HOSTEL_MANAGE')")
    public Map<String, Long> createHostel(@Valid @RequestBody CreateHostelRequest req) {
        return Map.of("id", service.createHostel(req));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<Map<String, Object>> listHostels(@RequestParam Long collegeId) {
        return service.listHostels(collegeId);
    }

    @PostMapping("/blocks")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('HOSTEL_MANAGE')")
    public Map<String, Long> createBlock(@Valid @RequestBody CreateBlockRequest req) {
        return Map.of("id", service.createBlock(req));
    }

    @PostMapping("/rooms")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('HOSTEL_MANAGE')")
    public Map<String, Long> createRoom(@Valid @RequestBody CreateRoomRequest req) {
        return Map.of("id", service.createRoom(req));
    }

    @PostMapping("/beds")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('HOSTEL_MANAGE')")
    public Map<String, Long> createBed(@Valid @RequestBody CreateBedRequest req) {
        return Map.of("id", service.createBed(req));
    }

    @PostMapping("/allocations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('HOSTEL_MANAGE')")
    public Map<String, Long> allocateBed(@Valid @RequestBody AllocateBedRequest req) {
        return Map.of("id", service.allocateBed(req));
    }

    @PostMapping("/allocations/{allocationId}/vacate")
    @PreAuthorize("@perm.has('HOSTEL_MANAGE')")
    public void vacateBed(@PathVariable Long allocationId) {
        service.vacateBed(allocationId);
    }

    @PostMapping("/complaints")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public Map<String, Long> submitComplaint(@Valid @RequestBody ComplaintRequest req) {
        return Map.of("id", service.submitComplaint(req));
    }
}
