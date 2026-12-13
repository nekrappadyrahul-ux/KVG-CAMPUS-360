package edu.kvgce.campus360.backend.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "grievances")
public class Grievance {

    public enum GrievanceType { ACADEMIC, EXAMINATION, HOSTEL, ANTI_RAGGING, HARASSMENT, GENERAL }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_request_id", nullable = false, unique = true)
    private ServiceRequest serviceRequest;

    @Enumerated(EnumType.STRING)
    @Column(name = "grievance_type", nullable = false,
            columnDefinition = "ENUM('ACADEMIC','EXAMINATION','HOSTEL','ANTI_RAGGING','HARASSMENT','GENERAL')")
    private GrievanceType grievanceType;

    @Column(name = "restricted_access", nullable = false)
    private boolean restrictedAccess = true;

    public Long getId() { return id; }
    public ServiceRequest getServiceRequest() { return serviceRequest; }
    public void setServiceRequest(ServiceRequest serviceRequest) { this.serviceRequest = serviceRequest; }
    public GrievanceType getGrievanceType() { return grievanceType; }
    public void setGrievanceType(GrievanceType grievanceType) { this.grievanceType = grievanceType; }
    public boolean isRestrictedAccess() { return restrictedAccess; }
    public void setRestrictedAccess(boolean restrictedAccess) { this.restrictedAccess = restrictedAccess; }
}
