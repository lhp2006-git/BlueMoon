package com.bluemoon.visitor.service;
import com.bluemoon.apartment.entity.Apartment; import com.bluemoon.apartment.repository.ApartmentRepository; import com.bluemoon.common.exception.*; import com.bluemoon.security.AccessControlService; import com.bluemoon.user.entity.User; import com.bluemoon.user.repository.UserRepository; import com.bluemoon.visitor.dto.*; import com.bluemoon.visitor.entity.*; import com.bluemoon.visitor.mapper.VisitorMapper; import com.bluemoon.visitor.repository.*; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import org.springframework.data.jpa.domain.Specification; import org.springframework.data.domain.Sort; import jakarta.persistence.criteria.Predicate; import java.time.OffsetDateTime; import java.util.*;
@Service public class VisitorRegistrationService {
 private final VisitorRepository visitors; private final VisitorRegistrationRepository registrations; private final VisitorCheckinRepository events; private final ApartmentRepository apartments; private final UserRepository users; private final AccessControlService access;
 public VisitorRegistrationService(VisitorRepository v,VisitorRegistrationRepository r,VisitorCheckinRepository e,ApartmentRepository a,UserRepository u,AccessControlService c){visitors=v;registrations=r;events=e;apartments=a;users=u;access=c;}
 private User user(String email){return users.findByEmailIgnoreCase(email).orElseThrow(()->new UnauthorizedException("User not found"));}
 @Transactional public VisitorRegistrationResponse create(String email,CreateVisitorRegistrationRequest q){User u=user(email);if(q.expectedDeparture()!=null&&!q.expectedDeparture().isAfter(q.expectedArrival()))throw new BadRequestException("Departure must be after arrival");access.requireApartmentAccess(u.getUserId(),q.apartmentId());Apartment a=apartments.findById(q.apartmentId()).orElseThrow(()->new ResourceNotFoundException("Apartment not found"));Visitor v=visitors.save(new Visitor(q.visitorName().trim()));String code="VIS-"+UUID.randomUUID().toString().substring(0,12).toUpperCase(Locale.ROOT);var r=registrations.save(new VisitorRegistration(code,v,a,u,q.expectedArrival(),q.expectedDeparture()));return map(r);}
 @Transactional(readOnly=true) public List<VisitorRegistrationResponse> search(String email,String code,Long apartmentId){
  User u=user(email); boolean admin=access.isAdmin(u.getUserId()); boolean staff=access.isStaff(u.getUserId());
  List<Long> buildings=staff&&!admin?access.getAccessibleBuildingIds(u.getUserId()):List.of();
  if(staff&&!admin&&buildings.isEmpty())throw new ForbiddenException("No assigned building");
  String normalized=blank(code);
  Specification<VisitorRegistration> scope=(root,query,cb)->{
   List<Predicate> filters=new ArrayList<>();
   if(normalized!=null)filters.add(cb.equal(cb.lower(root.get("code")),normalized.toLowerCase(Locale.ROOT)));
   if(apartmentId!=null)filters.add(cb.equal(root.get("apartment").get("apartmentId"),apartmentId));
   if(!admin){
    if(staff)filters.add(root.get("apartment").get("building").get("buildingId").in(buildings));
    else filters.add(cb.equal(root.get("registeredBy").get("userId"),u.getUserId()));
   }
   return cb.and(filters.toArray(Predicate[]::new));
  };
  return registrations.findAll(scope,Sort.by(Sort.Direction.DESC,"expectedArrival")).stream().filter(r->visible(u,r)).map(this::map).toList();
 }
 private boolean visible(User u,VisitorRegistration r){
  if(access.isAdmin(u.getUserId())) return true;
  if(access.isStaff(u.getUserId())) return access.getAccessibleBuildingIds(u.getUserId()).contains(r.getApartment().getBuilding().getBuildingId());
  if(!r.getRegisteredBy().getUserId().equals(u.getUserId())) return false;
  try { access.requireApartmentAccess(u.getUserId(),r.getApartment().getApartmentId()); return true; }
  catch(ForbiddenException ex) { return false; }
 }
 @Transactional(readOnly=true) public VisitorRegistrationResponse get(String email,Long id){User u=user(email);var r=registrations.findDetailsById(id).orElseThrow(()->new ResourceNotFoundException("Registration not found"));checkVisible(u,r);return map(r);}
 @Transactional public VisitorRegistrationResponse status(String email,Long id,String status){
  User u=user(email);var r=loadForUpdate(id);checkVisible(u,r);
  if("APPROVED".equals(status)) access.requireBuildingManagerAccess(u.getUserId(),r.getApartment().getBuilding().getBuildingId());
  else if(!access.isAdmin(u.getUserId())&&!r.getRegisteredBy().getUserId().equals(u.getUserId())) throw new ForbiddenException("Only the registrant can cancel");
  if(!r.getStatus().equals("PENDING")||!List.of("APPROVED","CANCELLED").contains(status))throw new ConflictException("Invalid status transition");
  r.setStatus(status);return map(r);
 }
 @Transactional public VisitorRegistrationResponse event(String email,Long id,boolean checkout){
  User u=user(email);var r=loadForUpdate(id);
  if(!access.isStaff(u.getUserId())) throw new ForbiddenException("Staff access required");
  access.requireBuildingAccess(u.getUserId(),r.getApartment().getBuilding().getBuildingId());
  OffsetDateTime now=OffsetDateTime.now();
  if(checkout && !r.getStatus().equals("CHECKED_IN")) throw new ConflictException("Visitor is not checked in");
  if(!checkout && (!r.getStatus().equals("APPROVED") || now.isBefore(r.getExpectedArrival())
      || (r.getExpectedDeparture()!=null && now.isAfter(r.getExpectedDeparture())))) throw new ConflictException("Registration is not valid for entry");
  String type=checkout?"CHECK_OUT":"CHECK_IN";
  if(events.existsByRegistrationIdAndType(id,type))throw new ConflictException("Event already recorded");
  events.save(new VisitorCheckin(r,type,u));r.setStatus(checkout?"COMPLETED":"CHECKED_IN");return map(r);
 }
 private VisitorRegistration loadForUpdate(Long id){return registrations.findForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Registration not found"));}
 private VisitorRegistration load(Long id){return registrations.findDetailsById(id).orElseThrow(()->new ResourceNotFoundException("Registration not found"));} private void checkVisible(User u,VisitorRegistration r){if(!visible(u,r))throw new ForbiddenException("Access denied");} private VisitorRegistrationResponse map(VisitorRegistration r){return VisitorMapper.toResponse(r,events.findByRegistrationIdOrderByOccurredAtAsc(r.getId()));} private String blank(String s){return s==null||s.isBlank()?null:s.trim();}
}
