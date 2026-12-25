package com.bluemoon.visitor.entity;

import jakarta.persistence.*;

@Entity @Table(name="visitors")
public class Visitor {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="visitor_id") private Long visitorId;
    @Column(name="full_name", nullable=false, length=150) private String fullName;
    protected Visitor() {}
    public Visitor(String fullName) { this.fullName=fullName; }
    public Long getVisitorId(){return visitorId;} public String getFullName(){return fullName;}
}
