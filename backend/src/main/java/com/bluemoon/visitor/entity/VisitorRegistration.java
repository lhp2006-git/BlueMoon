package com.bluemoon.visitor.entity;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.user.entity.User;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity @Table(name="visitor_registrations")
public class VisitorRegistration {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="registration_id") private Long id;
    @Column(name="registration_code",nullable=false,length=24) private String code;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="visitor_id",nullable=false) private Visitor visitor;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="apartment_id",nullable=false) private Apartment apartment;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="registered_by_user_id",nullable=false) private User registeredBy;
    @Column(nullable=false,length=20) private String status="PENDING";
    @Column(name="expected_arrival",nullable=false) private OffsetDateTime expectedArrival;
    @Column(name="expected_departure") private OffsetDateTime expectedDeparture;
    protected VisitorRegistration(){}
    public VisitorRegistration(String code,Visitor visitor,Apartment apartment,User by,OffsetDateTime arrival,OffsetDateTime departure){this.code=code;this.visitor=visitor;this.apartment=apartment;this.registeredBy=by;this.expectedArrival=arrival;this.expectedDeparture=departure;}
    public Long getId(){return id;} public String getCode(){return code;} public Visitor getVisitor(){return visitor;} public Apartment getApartment(){return apartment;} public User getRegisteredBy(){return registeredBy;} public String getStatus(){return status;} public void setStatus(String s){status=s;} public OffsetDateTime getExpectedArrival(){return expectedArrival;} public OffsetDateTime getExpectedDeparture(){return expectedDeparture;}
}
