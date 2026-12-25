package com.bluemoon.visitor.dto;
import java.time.OffsetDateTime; import java.util.List;
public record VisitorRegistrationResponse(Long id,String code,String visitorName,Long apartmentId,String apartmentCode,String buildingName,String status,OffsetDateTime expectedArrival,OffsetDateTime expectedDeparture,List<Event> events){public record Event(String type,OffsetDateTime occurredAt,String staffName){}}
