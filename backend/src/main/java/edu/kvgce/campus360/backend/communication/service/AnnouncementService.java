package edu.kvgce.campus360.backend.communication.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.communication.dto.AnnouncementCreateRequest;
import edu.kvgce.campus360.backend.communication.dto.AnnouncementResponse;
import edu.kvgce.campus360.backend.communication.dto.AnnouncementUpdateRequest;
import edu.kvgce.campus360.backend.communication.dto.AudienceTargetRequest;
import edu.kvgce.campus360.backend.communication.entity.Announcement;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementRecipient;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementRevision;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementStatus;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementTarget;
import edu.kvgce.campus360.backend.communication.repository.AnnouncementRecipientRepository;
import edu.kvgce.campus360.backend.communication.repository.AnnouncementRepository;
import edu.kvgce.campus360.backend.communication.repository.AnnouncementRevisionRepository;
import edu.kvgce.campus360.backend.communication.repository.AnnouncementTargetRepository;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.service.CollegeStructureService;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final AnnouncementTargetRepository targetRepository;
    private final AnnouncementRecipientRepository recipientRepository;
    private final AnnouncementRevisionRepository revisionRepository;
    private final AudienceResolverService audienceResolverService;
    private final NotificationService notificationService;
    private final CollegeStructureService collegeStructureService;
    private final UserRepository userRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public AnnouncementService(
            AnnouncementRepository announcementRepository,
            AnnouncementTargetRepository targetRepository,
            AnnouncementRecipientRepository recipientRepository,
            AnnouncementRevisionRepository revisionRepository,
            AudienceResolverService audienceResolverService,
            NotificationService notificationService,
            CollegeStructureService collegeStructureService,
            UserRepository userRepository,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.announcementRepository = announcementRepository;
        this.targetRepository = targetRepository;
        this.recipientRepository = recipientRepository;
        this.revisionRepository = revisionRepository;
        this.audienceResolverService = audienceResolverService;
        this.notificationService = notificationService;
        this.collegeStructureService = collegeStructureService;
        this.userRepository = userRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public int previewAudienceCount(Long collegeId, List<AudienceTargetRequest> targets) {
        collegeStructureService.requireCollege(collegeId);
        audienceResolverService.validateTargetAuthorization(targets);
        return audienceResolverService.resolveRecipientUserIds(collegeId, targets).size();
    }

    @Transactional
    public AnnouncementResponse createAnnouncement(AnnouncementCreateRequest request) {
        College college = collegeStructureService.requireCollege(request.collegeId());
        audienceResolverService.validateTargetAuthorization(request.targets());
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        User author = userRepository.findById(actor.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Author not found"));

        Announcement ann = new Announcement();
        ann.setCollege(college);
        ann.setTitle(request.title().trim());
        ann.setMessage(request.message().trim());
        ann.setDescription(request.description());
        ann.setCategory(request.category());
        ann.setPriority(request.priority());
        ann.setPinned(request.pinned());
        ann.setAcknowledgementRequired(request.acknowledgementRequired());
        ann.setExpiresAt(request.expiresAt());
        ann.setAuthor(author);

        if (request.publishImmediately()) {
            ann.setStatus(AnnouncementStatus.PUBLISHED);
            ann.setPublishAt(LocalDateTime.now());
            ann.setApprovedBy(actor.getUserId());
        } else if (request.publishAt() != null) {
            ann.setStatus(AnnouncementStatus.SCHEDULED);
            ann.setPublishAt(request.publishAt());
        } else {
            ann.setStatus(AnnouncementStatus.DRAFT);
        }

        Announcement saved = announcementRepository.save(ann);
        for (AudienceTargetRequest tr : request.targets()) {
            AnnouncementTarget target = new AnnouncementTarget();
            target.setAnnouncement(saved);
            target.setAudienceType(tr.audienceType().name());
            target.setDepartmentId(tr.departmentId());
            target.setAcademicYearId(tr.academicYearId());
            target.setSemesterNumber(tr.semesterNumber());
            target.setSectionId(tr.sectionId());
            target.setTargetUserId(tr.targetUserId());
            target.setIncludeParents(tr.includeParents());
            targetRepository.save(target);
        }

        int recipientCount = 0;
        if (saved.getStatus() == AnnouncementStatus.PUBLISHED) {
            recipientCount = fanOutRecipients(saved, request.targets(), request.sendEmailNotification());
        }

        auditService.record(actor.getUserId(), actor.getUsername(), "ANNOUNCEMENT_CREATE", "Announcement",
                String.valueOf(saved.getId()), null, null,
                "Created announcement (" + saved.getStatus() + ") with " + recipientCount + " recipients",
                "COMPLETED", null, null, null);
        return toResponse(saved, recipientCount, null, null);
    }

    @Transactional
    public AnnouncementResponse publishAnnouncement(Long id, boolean sendEmailNotification) {
        Announcement ann = requireAnnouncement(id);
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        if (!ann.getAuthor().getId().equals(actor.getUserId()) && !scopeSecurityService.has("ANNOUNCEMENT_PUBLISH_COLLEGE")) {
            throw new AccessDeniedException("Not authorized to publish this announcement");
        }
        List<AudienceTargetRequest> targets = targetRepository.findByAnnouncementId(ann.getId()).stream()
                .map(t -> new AudienceTargetRequest(
                        edu.kvgce.campus360.backend.communication.entity.AudienceType.valueOf(t.getAudienceType()),
                        t.getDepartmentId(), t.getAcademicYearId(), t.getSemesterNumber(),
                        t.getSectionId(), t.getTargetUserId(), t.isIncludeParents()))
                .toList();
        audienceResolverService.validateTargetAuthorization(targets);

        ann.setStatus(AnnouncementStatus.PUBLISHED);
        ann.setPublishAt(LocalDateTime.now());
        ann.setApprovedBy(actor.getUserId());
        Announcement saved = announcementRepository.save(ann);
        int count = fanOutRecipients(saved, targets, sendEmailNotification);
        auditService.record(actor.getUserId(), actor.getUsername(), "ANNOUNCEMENT_PUBLISH", "Announcement",
                String.valueOf(saved.getId()), null, null, "Published announcement to " + count + " recipients",
                "COMPLETED", null, null, null);
        return toResponse(saved, count, null, null);
    }

    @Transactional
    public AnnouncementResponse updateAnnouncement(Long id, AnnouncementUpdateRequest request) {
        Announcement ann = requireAnnouncement(id);
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        if (!ann.getAuthor().getId().equals(actor.getUserId()) && !scopeSecurityService.has("ANNOUNCEMENT_PUBLISH_COLLEGE")) {
            throw new AccessDeniedException("Not authorized to edit this announcement");
        }

        int nextRev = revisionRepository.countByAnnouncementId(ann.getId()) + 1;
        AnnouncementRevision rev = new AnnouncementRevision();
        rev.setAnnouncement(ann);
        rev.setRevisionNumber(nextRev);
        rev.setPreviousTitle(ann.getTitle());
        rev.setPreviousMessage(ann.getMessage());
        rev.setEditedBy(actor.getUserId());
        revisionRepository.save(rev);

        ann.setTitle(request.title().trim());
        ann.setMessage(request.message().trim());
        ann.setDescription(request.description());
        ann.setCategory(request.category());
        ann.setPriority(request.priority());
        ann.setPinned(request.pinned());
        ann.setExpiresAt(request.expiresAt());
        Announcement saved = announcementRepository.save(ann);

        int count = (int) recipientRepository.countByAnnouncementId(saved.getId());
        auditService.record(actor.getUserId(), actor.getUsername(), "ANNOUNCEMENT_EDIT", "Announcement",
                String.valueOf(saved.getId()), null, null, "Edited announcement revision #" + nextRev,
                "COMPLETED", null, null, null);
        return toResponse(saved, count, null, null);
    }

    @Transactional
    public AnnouncementResponse archiveAnnouncement(Long id) {
        Announcement ann = requireAnnouncement(id);
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        if (!ann.getAuthor().getId().equals(actor.getUserId()) && !scopeSecurityService.has("ANNOUNCEMENT_PUBLISH_COLLEGE")) {
            throw new AccessDeniedException("Not authorized to archive this announcement");
        }
        ann.setStatus(AnnouncementStatus.ARCHIVED);
        Announcement saved = announcementRepository.save(ann);
        int count = (int) recipientRepository.countByAnnouncementId(saved.getId());
        return toResponse(saved, count, null, null);
    }

    @Transactional(readOnly = true)
    public Page<AnnouncementResponse> myFeed(Pageable pageable) {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        return recipientRepository.findFeedForUser(current.getUserId(), AnnouncementStatus.PUBLISHED, pageable)
                .map(ar -> {
                    Announcement a = ar.getAnnouncement();
                    return toResponse(a, (int) recipientRepository.countByAnnouncementId(a.getId()),
                            ar.getReadAt(), ar.getAcknowledgedAt());
                });
    }

    @Transactional
    public AnnouncementResponse markRead(Long announcementId, boolean acknowledge) {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        AnnouncementRecipient ar = recipientRepository.findByAnnouncementIdAndUserId(announcementId, current.getUserId())
                .orElseThrow(() -> new AccessDeniedException("User is not a targeted recipient of announcement " + announcementId));
        LocalDateTime now = LocalDateTime.now();
        if (ar.getReadAt() == null) {
            ar.setReadAt(now);
        }
        if (acknowledge && ar.getAcknowledgedAt() == null) {
            ar.setAcknowledgedAt(now);
        }
        AnnouncementRecipient saved = recipientRepository.save(ar);
        Announcement a = saved.getAnnouncement();
        return toResponse(a, (int) recipientRepository.countByAnnouncementId(a.getId()),
                saved.getReadAt(), saved.getAcknowledgedAt());
    }

    private int fanOutRecipients(Announcement ann, List<AudienceTargetRequest> targets, boolean sendEmail) {
        Set<Long> userIds = audienceResolverService.resolveRecipientUserIds(ann.getCollege().getId(), targets);
        for (Long uid : userIds) {
            if (recipientRepository.findByAnnouncementIdAndUserId(ann.getId(), uid).isPresent()) {
                continue;
            }
            userRepository.findById(uid).ifPresent(u -> {
                AnnouncementRecipient ar = new AnnouncementRecipient();
                ar.setAnnouncement(ann);
                ar.setUser(u);
                recipientRepository.save(ar);
                notificationService.dispatchInAppAndOptionalEmail(
                        u, ann.getTitle(), ann.getMessage(), "ANNOUNCEMENT", ann.getId(), sendEmail);
            });
        }
        return (int) recipientRepository.countByAnnouncementId(ann.getId());
    }

    private Announcement requireAnnouncement(Long id) {
        return announcementRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ANNOUNCEMENT_NOT_FOUND", "Announcement not found: " + id));
    }

    private AnnouncementResponse toResponse(Announcement a, int recipientCount, LocalDateTime readAt, LocalDateTime ackAt) {
        return new AnnouncementResponse(
                a.getId(), a.getCollege().getId(), a.getTitle(), a.getMessage(), a.getDescription(),
                a.getCategory(), a.getPriority(), a.getStatus(), a.isPinned(), a.isAcknowledgementRequired(),
                a.getPublishAt(), a.getExpiresAt(), a.getAuthor().getId(), a.getAuthor().getUsername(),
                recipientCount, readAt, ackAt
        );
    }
}
