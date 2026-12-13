package edu.kvgce.campus360.backend.campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "sports_teams")
public class SportsTeam {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sports_event_id", nullable = false)
    private SportsEvent sportsEvent;

    @Column(name = "team_name", nullable = false, length = 150)
    private String teamName;

    @Column(name = "captain_student_id")
    private Long captainStudentId;

    @Column(length = 255)
    private String achievement;

    public Long getId() { return id; }
    public SportsEvent getSportsEvent() { return sportsEvent; }
    public void setSportsEvent(SportsEvent sportsEvent) { this.sportsEvent = sportsEvent; }
    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }
    public Long getCaptainStudentId() { return captainStudentId; }
    public void setCaptainStudentId(Long captainStudentId) { this.captainStudentId = captainStudentId; }
    public String getAchievement() { return achievement; }
    public void setAchievement(String achievement) { this.achievement = achievement; }
}
