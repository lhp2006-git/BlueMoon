package com.bluemoon.visitor.controller;
import com.bluemoon.common.api.ApiResponse; import com.bluemoon.visitor.dto.*; import com.bluemoon.visitor.service.VisitorRegistrationService; import jakarta.validation.Valid; import org.springframework.web.bind.annotation.*; import java.security.Principal; import java.util.List;
@RestController @RequestMapping("/api/visitor-registrations") public class VisitorRegistrationController {private final VisitorRegistrationService service;public VisitorRegistrationController(VisitorRegistrationService s){service=s;}
 @PostMapping public ApiResponse<VisitorRegistrationResponse> create(Principal p,@Valid @RequestBody CreateVisitorRegistrationRequest q){return ApiResponse.ok(service.create(p.getName(),q));}
 @GetMapping public ApiResponse<List<VisitorRegistrationResponse>> search(Principal p,@RequestParam(required=false) String code,@RequestParam(required=false) Long apartmentId){return ApiResponse.ok(service.search(p.getName(),code,apartmentId));}
 @GetMapping("/{id}") public ApiResponse<VisitorRegistrationResponse> get(Principal p,@PathVariable Long id){return ApiResponse.ok(service.get(p.getName(),id));}
 @PatchMapping("/{id}/status") public ApiResponse<VisitorRegistrationResponse> status(Principal p,@PathVariable Long id,@Valid @RequestBody UpdateVisitorStatusRequest q){return ApiResponse.ok(service.status(p.getName(),id,q.status()));}
 @PostMapping("/{id}/check-in") public ApiResponse<VisitorRegistrationResponse> checkin(Principal p,@PathVariable Long id){return ApiResponse.ok(service.event(p.getName(),id,false));}
 @PostMapping("/{id}/check-out") public ApiResponse<VisitorRegistrationResponse> checkout(Principal p,@PathVariable Long id){return ApiResponse.ok(service.event(p.getName(),id,true));}
}
