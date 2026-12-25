package com.bluemoon.visitor.entity;

import com.bluemoon.user.entity.User;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity @Table(name="visitor_checkins")
public class VisitorCheckin {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="checkin_id") private Long id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="registration_id",nullable=false) private VisitorRegistration registration;
    @Column(name="event_type",nullable=false,length=20) private String type;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="recorded_by_user_id",nullable=false) private User recordedBy;
    @Column(name="occurred_at",nullable=false) private OffsetDateTime occurredAt=OffsetDateTime.now();
    protected VisitorCheckin(){}
    public VisitorCheckin(VisitorRegistration r,String type,User user){registration=r;this.type=type;recordedBy=user;}
    public Long getId(){return id;} public String getType(){return type;} public OffsetDateTime getOccurredAt(){return occurredAt;} public User getRecordedBy(){return recordedBy;}
}
