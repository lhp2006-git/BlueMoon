package com.bluemoon.resident.service;

import com.bluemoon.apartment.dto.ApartmentResidentResponse;
import com.bluemoon.apartment.dto.OwnershipResponse;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentOwnershipRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.resident.dto.CreateResidentRequest;
import com.bluemoon.resident.dto.LinkResidentUserRequest;
import com.bluemoon.resident.dto.ResidentResponse;
import com.bluemoon.resident.dto.UpdateResidentRequest;
import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.entity.ResidentStatus;
import com.bluemoon.resident.mapper.ResidentMapper;
import com.bluemoon.resident.repository.ResidentRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class ResidentService {

    private static final LocalDate MIN_DATE_OF_BIRTH = LocalDate.of(1900, 1, 1);

    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final ApartmentOwnershipRepository ownershipRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final AccessControlService accessControlService;
    private final ResidentMapper residentMapper;
    private final ApartmentMapper apartmentMapper;

    public ResidentService(
            ResidentRepository residentRepository,
            UserRepository userRepository,
            ApartmentOwnershipRepository ownershipRepository,
            ApartmentResidentRepository apartmentResidentRepository,
            AccessControlService accessControlService,
            ResidentMapper residentMapper,
            ApartmentMapper apartmentMapper
    ) {
        this.residentRepository = residentRepository;
        this.userRepository = userRepository;
        this.ownershipRepository = ownershipRepository;
        this.apartmentResidentRepository = apartmentResidentRepository;
        this.accessControlService = accessControlService;
        this.residentMapper = residentMapper;
        this.apartmentMapper = apartmentMapper;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public PageResponse<ResidentResponse> listResidents(
            String keyword,
            ResidentStatus status,
            Boolean linkedToUser,
            Pageable pageable, String actorEmail
    ) {
        String normalizedKeyword = normalizeBlankToNull(keyword);
        User actor = findActor(actorEmail);
        Page<Resident> residents;
        if (accessControlService.isAdmin(actor.getUserId())) {
            residents = residentRepository.searchResidents(normalizedKeyword, status, linkedToUser, pageable);
        } else {
            var buildings = accessControlService.getAccessibleBuildingIds(actor.getUserId());
            if (buildings.isEmpty()) return PageResponse.from(Page.empty(pageable));
            var ids = residentRepository.findForBuildings(buildings).stream().map(Resident::getResidentId).toList();
            if (ids.isEmpty()) return PageResponse.from(Page.empty(pageable));
            residents = residentRepository.searchScoped(ids, normalizedKeyword, status, linkedToUser, pageable);
        }
        Page<ResidentResponse> page = residents.map(residentMapper::toResponse);
        return PageResponse.from(page);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResidentResponse createResident(CreateResidentRequest request, String actorEmail) {
        validateDateOfBirth(request.dateOfBirth());
        User actor = findActor(actorEmail);
        if (request.userId() != null && !accessControlService.isAdmin(actor.getUserId())) {
            throw new ForbiddenException("Only administrators can link user accounts");
        }
        User linkedUser = resolveUserForLink(request.userId(), null);

        Resident resident = Resident.create(
                linkedUser,
                request.fullName().trim(),
                normalizeBlankToNull(request.phone()),
                normalizeBlankToNull(request.email()),
                request.dateOfBirth()
        );
        return residentMapper.toResponse(residentRepository.save(resident));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ResidentResponse getResident(Long residentId, String actorEmail) {
        Resident resident = findResident(residentId);
        enforceResidentReadAccess(resident, actorEmail);
        return residentMapper.toResponse(resident);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResidentResponse updateResident(Long residentId, UpdateResidentRequest request, String actorEmail) {
        User actor = findActor(actorEmail);
        if (!accessControlService.canManageResident(actor.getUserId(), residentId)) throw new ForbiddenException("Resident access denied");
        Resident resident = findResident(residentId);
        Long currentUserId = resident.getUser() == null ? null : resident.getUser().getUserId();
        if (!accessControlService.isAdmin(actor.getUserId()) && !java.util.Objects.equals(currentUserId, request.userId())) {
            throw new ForbiddenException("Only administrators can change user links");
        }
        validateDateOfBirth(request.dateOfBirth());

        User linkedUser = resolveUserForLink(request.userId(), residentId);
        resident.setUser(linkedUser);
        resident.setFullName(request.fullName().trim());
        resident.setPhone(normalizeBlankToNull(request.phone()));
        resident.setEmail(normalizeBlankToNull(request.email()));
        resident.setDateOfBirth(request.dateOfBirth());
        if (request.status() != null) {
            resident.setStatus(request.status());
        }

        return residentMapper.toResponse(residentRepository.save(resident));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResidentResponse linkUser(Long residentId, LinkResidentUserRequest request, String actorEmail) {
        if (!accessControlService.isAdmin(findActor(actorEmail).getUserId())) throw new ForbiddenException("Administrator required");
        Resident resident = findResident(residentId);
        User linkedUser = resolveUserForLink(request.userId(), residentId);
        resident.setUser(linkedUser);
        return residentMapper.toResponse(residentRepository.save(resident));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PageResponse<OwnershipResponse> listResidentOwnershipHistory(
            Long residentId,
            String actorEmail,
            Pageable pageable
    ) {
        Resident resident = findResident(residentId);
        enforceResidentReadAccess(resident, actorEmail);
        Page<OwnershipResponse> page = ownershipRepository
                .findByResidentResidentId(residentId, pageable)
                .map(apartmentMapper::toOwnershipResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PageResponse<ApartmentResidentResponse> listResidentResidencyHistory(
            Long residentId,
            String actorEmail,
            Pageable pageable
    ) {
        Resident resident = findResident(residentId);
        enforceResidentReadAccess(resident, actorEmail);
        Page<ApartmentResidentResponse> page = apartmentResidentRepository
                .findByResidentResidentId(residentId, pageable)
                .map(apartmentMapper::toApartmentResidentResponse);
        return PageResponse.from(page);
    }

    private User resolveUserForLink(Long userId, Long excludeResidentId) {
        if (userId == null) {
            return null;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean alreadyLinked = (excludeResidentId == null)
                ? residentRepository.existsByUserUserId(userId)
                : residentRepository.existsByUserUserIdAndResidentIdNot(userId, excludeResidentId);
        if (alreadyLinked) {
            throw new ConflictException("User account is already linked to another resident profile");
        }
        return user;
    }

    private void enforceResidentReadAccess(Resident resident, String actorEmail) {
        User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        if (accessControlService.isAdmin(actor.getUserId()) || (accessControlService.isStaff(actor.getUserId())
                && accessControlService.canAccessResident(actor.getUserId(), resident.getResidentId()))) {
            return;
        }
        if (resident.getUser() == null || !resident.getUser().getUserId().equals(actor.getUserId())) {
            throw new ForbiddenException("Access denied for resident profile " + resident.getResidentId());
        }
    }

    private void validateDateOfBirth(LocalDate dateOfBirth) {
        if (dateOfBirth == null) {
            return;
        }
        if (dateOfBirth.isBefore(MIN_DATE_OF_BIRTH)) {
            throw new BadRequestException("Date of birth must not be earlier than 1900-01-01");
        }
        if (dateOfBirth.isAfter(LocalDate.now())) {
            throw new BadRequestException("Date of birth cannot be in the future");
        }
    }

    private Resident findResident(Long residentId) {
        return residentRepository.findById(residentId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));
    }

    private User findActor(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private String normalizeBlankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
