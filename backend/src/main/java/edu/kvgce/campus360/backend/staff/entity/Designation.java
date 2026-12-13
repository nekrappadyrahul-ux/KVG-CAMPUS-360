package edu.kvgce.campus360.backend.staff.entity;

import edu.kvgce.campus360.backend.institution.entity.College;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "designations")
public class Designation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 150)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "staff_category", nullable = false, columnDefinition = "ENUM('TEACHING','NON_TEACHING','TECHNICAL','LAB_ASSISTANT','ADMINISTRATIVE','HOSTEL','LIBRARY','SPORTS','MAINTENANCE','CONTRACT','VISITING')")
    private StaffCategory staffCategory;

    @Column(name = "hierarchy_rank", nullable = false)
    private int hierarchyRank = 100;

    public Long getId() { return id; }
    public College getCollege() { return college; }
    public void setCollege(College college) { this.college = college; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public StaffCategory getStaffCategory() { return staffCategory; }
    public void setStaffCategory(StaffCategory staffCategory) { this.staffCategory = staffCategory; }
    public int getHierarchyRank() { return hierarchyRank; }
    public void setHierarchyRank(int hierarchyRank) { this.hierarchyRank = hierarchyRank; }
}
