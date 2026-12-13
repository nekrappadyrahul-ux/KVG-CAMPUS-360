package edu.kvgce.campus360.backend.communication.service;

import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.communication.dto.NotificationResponse;
import edu.kvgce.campus360.backend.communication.entity.DeliveryStatus;
import edu.kvgce.campus360.backend.communication.entity.Notification;
import edu.kvgce.campus360.backend.communication.entity.NotificationChannel;
import edu.kvgce.campus360.backend.communication.entity.NotificationDeliveryLog;
import edu.kvgce.campus360.backend.communication.repository.NotificationDeliveryLogRepository;
import edu.kvgce.campus360.backend.communication.repository.NotificationRepository;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import java.time.LocalDateTime;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryLogRepository deliveryLogRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationDeliveryLogRepository deliveryLogRepository,
            ScopeSecurityService scopeSecurityService,
            ObjectProvider<JavaMailSender> mailSenderProvider
    ) {
        this.notificationRepository = notificationRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.mailSenderProvider = mailSenderProvider;
    }

    @Transactional
    public void dispatchInAppAndOptionalEmail(
            User recipient,
            String title,
            String body,
            String referenceType,
            Long referenceId,
            boolean sendEmail
    ) {
        Notification inApp = new Notification();
        inApp.setRecipient(recipient);
        inApp.setTitle(title);
        inApp.setBody(body);
        inApp.setChannel(NotificationChannel.IN_APP);
        inApp.setReferenceType(referenceType);
        inApp.setReferenceId(referenceId);
        Notification savedInApp = notificationRepository.save(inApp);

        NotificationDeliveryLog inAppLog = new NotificationDeliveryLog();
        inAppLog.setNotification(savedInApp);
        inAppLog.setChannel(NotificationChannel.IN_APP.name());
        inAppLog.setProviderName("INTERNAL_INBOX");
        inAppLog.setDeliveryStatus(DeliveryStatus.DELIVERED);
        deliveryLogRepository.save(inAppLog);

        if (sendEmail) {
            Notification emailNotif = new Notification();
            emailNotif.setRecipient(recipient);
            emailNotif.setTitle(title);
            emailNotif.setBody(body);
            emailNotif.setChannel(NotificationChannel.EMAIL);
            emailNotif.setReferenceType(referenceType);
            emailNotif.setReferenceId(referenceId);
            Notification savedEmail = notificationRepository.save(emailNotif);

            NotificationDeliveryLog emailLog = new NotificationDeliveryLog();
            emailLog.setNotification(savedEmail);
            emailLog.setChannel(NotificationChannel.EMAIL.name());
            emailLog.setProviderName("JAVAMAIL");
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender == null || recipient.getEmail() == null || recipient.getEmail().isBlank()) {
                emailLog.setDeliveryStatus(DeliveryStatus.NOT_CONFIGURED);
                emailLog.setErrorMessage("JavaMailSender not configured or recipient email missing");
            } else {
                try {
                    SimpleMailMessage msg = new SimpleMailMessage();
                    msg.setTo(recipient.getEmail());
                    msg.setSubject(title);
                    msg.setText(body);
                    sender.send(msg);
                    emailLog.setDeliveryStatus(DeliveryStatus.SENT);
                } catch (Exception ex) {
                    emailLog.setDeliveryStatus(DeliveryStatus.FAILED);
                    String err = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                    emailLog.setErrorMessage(err.length() > 500 ? err.substring(0, 500) : err);
                }
            }
            deliveryLogRepository.save(emailLog);
        }
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> myNotifications(boolean unreadOnly, Pageable pageable) {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByRecipientIdAndReadFalseOrderByCreatedAtDesc(current.getUserId(), pageable)
                : notificationRepository.findByRecipientIdOrderByCreatedAtDesc(current.getUserId(), pageable);
        return page.map(this::toResponse);
    }

    @Transactional
    public NotificationResponse markAsRead(Long notificationId) {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND", "Notification not found"));
        if (!n.getRecipient().getId().equals(current.getUserId())) {
            throw new AccessDeniedException("Cannot access another user's notification");
        }
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(LocalDateTime.now());
            notificationRepository.save(n);
        }
        return toResponse(n);
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(), n.getTitle(), n.getBody(), n.getChannel(),
                n.getReferenceType(), n.getReferenceId(), n.isRead(), n.getReadAt(), n.getCreatedAt()
        );
    }
}
