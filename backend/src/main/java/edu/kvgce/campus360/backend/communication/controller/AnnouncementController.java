package edu.kvgce.campus360.backend.communication.controller;

import edu.kvgce.campus360.backend.communication.dto.AnnouncementCreateRequest;
import edu.kvgce.campus360.backend.communication.dto.AnnouncementResponse;
import edu.kvgce.campus360.backend.communication.dto.AnnouncementUpdateRequest;
import edu.kvgce.campus360.backend.communication.dto.AudienceTargetRequest;
import edu.kvgce.campus360.backend.communication.service.AnnouncementService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @PostMapping("/preview-audience")
    @PreAuthorize("@perm.has('ANNOUNCEMENT_PUBLISH_COLLEGE') or @perm.has('ANNOUNCEMENT_PUBLISH_SCOPED')")
    public Map<String, Integer> previewAudience(
            @RequestParam Long collegeId,
            @Valid @RequestBody List<AudienceTargetRequest> targets
    ) {
        return Map.of("estimatedRecipients", announcementService.previewAudienceCount(collegeId, targets));
    }

    @PostMapping
    @PreAuthorize("@perm.has('ANNOUNCEMENT_PUBLISH_COLLEGE') or @perm.has('ANNOUNCEMENT_PUBLISH_SCOPED')")
    public ResponseEntity<AnnouncementResponse> create(@Valid @RequestBody AnnouncementCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(announcementService.createAnnouncement(request));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("@perm.has('ANNOUNCEMENT_PUBLISH_COLLEGE') or @perm.has('ANNOUNCEMENT_PUBLISH_SCOPED')")
    public AnnouncementResponse publish(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean sendEmailNotification
    ) {
        return announcementService.publishAnnouncement(id, sendEmailNotification);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('ANNOUNCEMENT_PUBLISH_COLLEGE') or @perm.has('ANNOUNCEMENT_PUBLISH_SCOPED')")
    public AnnouncementResponse update(@PathVariable Long id, @Valid @RequestBody AnnouncementUpdateRequest request) {
        return announcementService.updateAnnouncement(id, request);
    }

    @PostMapping("/{id}/archive")
    @PreAuthorize("@perm.has('ANNOUNCEMENT_PUBLISH_COLLEGE') or @perm.has('ANNOUNCEMENT_PUBLISH_SCOPED')")
    public AnnouncementResponse archive(@PathVariable Long id) {
        return announcementService.archiveAnnouncement(id);
    }

    @GetMapping("/my-feed")
    @PreAuthorize("isAuthenticated()")
    public Page<AnnouncementResponse> myFeed(@PageableDefault(size = 20) Pageable pageable) {
        return announcementService.myFeed(pageable);
    }

    @PostMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public AnnouncementResponse markRead(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean acknowledge
    ) {
        return announcementService.markRead(id, acknowledge);
    }
}
