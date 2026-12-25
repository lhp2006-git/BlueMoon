package com.bluemoon.building.service;

import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.building.dto.AssignBuildingStaffRequest;
import com.bluemoon.building.dto.BuildingResponse;
import com.bluemoon.building.dto.BuildingStaffResponse;
import com.bluemoon.building.dto.BuildingStatisticsResponse;
import com.bluemoon.building.dto.CreateBuildingRequest;
import com.bluemoon.building.dto.UpdateBuildingRequest;
import com.bluemoon.building.entity.Building;
import com.bluemoon.building.entity.BuildingStatus;
import com.bluemoon.building.entity.BuildingUserRole;
import com.bluemoon.building.entity.BuildingUserRoleId;
import com.bluemoon.building.mapper.BuildingMapper;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.Role;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.RoleRepository;
import com.bluemoon.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class BuildingService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final Set<String> ALLOWED_STAFF_ROLES = Set.of(
            AccessControlService.ROLE_MANAGER,
            AccessControlService.ROLE_ACCOUNTANT
    );

    private final BuildingRepository buildingRepository;
    private final BuildingUserRoleRepository buildingUserRoleRepository;
    private final ApartmentRepository apartmentRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AccessControlService accessControlService;
    private final BuildingMapper buildingMapper;

    public BuildingService(
            BuildingRepository buildingRepository,
            BuildingUserRoleRepository buildingUserRoleRepository,
            ApartmentRepository apartmentRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            AccessControlService accessControlService,
            BuildingMapper buildingMapper
    ) {
        this.buildingRepository = buildingRepository;
        this.buildingUserRoleRepository = buildingUserRoleRepository;
        this.apartmentRepository = apartmentRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.accessControlService = accessControlService;
        this.buildingMapper = buildingMapper;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public PageResponse<BuildingResponse> listBuildings(String actorEmail, Pageable pageable) {
        return listBuildings(null, null, actorEmail, pageable);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public PageResponse<BuildingResponse> listBuildings(
            String keyword,
            BuildingStatus status,
            String actorEmail,
            Pageable pageable
    ) {
        User actor = findUserByEmail(actorEmail);
        String normalizedKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        Page<Building> page;
        if (accessControlService.isAdmin(actor.getUserId())) {
            page = buildingRepository.searchBuildings(normalizedKeyword, status, pageable);
        } else {
            List<Long> assignedBuildingIds = buildingUserRoleRepository.findByIdUserId(actor.getUserId())
                    .stream()
                    .map(bur -> bur.getBuilding().getBuildingId())
                    .distinct()
                    .toList();

            if (assignedBuildingIds.isEmpty()) {
                return new PageResponse<>(List.of(), pageable.getPageNumber(), pageable.getPageSize(), 0, 0, true, true);
            }

            page = buildingRepository.searchBuildingsByIds(assignedBuildingIds, normalizedKeyword, status, pageable);
        }

        List<Long> buildingIds = page.getContent().stream().map(Building::getBuildingId).toList();
        Map<Long, BuildingStatisticsResponse> statsByBuildingId = fetchStatisticsMap(buildingIds);

        Page<BuildingResponse> mapped = page.map(
                b -> buildingMapper.toResponse(b, statsByBuildingId.get(b.getBuildingId()))
        );
        return PageResponse.from(mapped);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public BuildingResponse getBuilding(Long buildingId, String actorEmail) {
        User actor = findUserByEmail(actorEmail);
        accessControlService.requireBuildingAccess(actor.getUserId(), buildingId);

        Building building = findBuildingOrThrow(buildingId);
        BuildingStatisticsResponse stats = fetchStatisticsMap(List.of(buildingId))
                .getOrDefault(buildingId, BuildingStatisticsResponse.empty(buildingId));
        return buildingMapper.toResponse(building, stats);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public BuildingStatisticsResponse getBuildingStatistics(Long buildingId, String actorEmail) {
        User actor = findUserByEmail(actorEmail);
        accessControlService.requireBuildingAccess(actor.getUserId(), buildingId);
        findBuildingOrThrow(buildingId);

        return fetchStatisticsMap(List.of(buildingId))
                .getOrDefault(buildingId, BuildingStatisticsResponse.empty(buildingId));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public BuildingResponse createBuilding(CreateBuildingRequest request) {
        String code = request.buildingCode().trim();
        if (buildingRepository.existsByBuildingCodeIgnoreCase(code)) {
            throw new ConflictException("Building code already exists: " + code);
        }

        Building building = Building.create(
                code,
                request.buildingName().trim(),
                request.address().trim()
        );
        return buildingMapper.toResponse(buildingRepository.save(building));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public BuildingResponse updateBuilding(Long buildingId, UpdateBuildingRequest request, String actorEmail) {
        User actor = findUserByEmail(actorEmail);
        accessControlService.requireBuildingAccess(actor.getUserId(), buildingId);

        Building building = findBuildingOrThrow(buildingId);
        String newCode = request.buildingCode().trim();
        if (!building.getBuildingCode().equalsIgnoreCase(newCode)
                && buildingRepository.existsByBuildingCodeIgnoreCase(newCode)) {
            throw new ConflictException("Building code already exists: " + newCode);
        }

        building.setBuildingCode(newCode);
        building.setBuildingName(request.buildingName().trim());
        building.setAddress(request.address().trim());
        building.setStatus(request.status());
        Building saved = buildingRepository.save(building);
        BuildingStatisticsResponse stats = fetchStatisticsMap(List.of(buildingId))
                .getOrDefault(buildingId, BuildingStatisticsResponse.empty(buildingId));
        return buildingMapper.toResponse(saved, stats);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public BuildingStaffResponse assignStaff(Long buildingId, AssignBuildingStaffRequest request) {
        if (!ALLOWED_STAFF_ROLES.contains(request.roleCode())) {
            throw new BadRequestException("Only MANAGER and ACCOUNTANT roles can be assigned to a building");
        }
        Building building = findBuildingOrThrow(buildingId);
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Role role = roleRepository.findByRoleCode(request.roleCode())
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + request.roleCode()));

        BuildingUserRoleId id = new BuildingUserRoleId(building.getBuildingId(), user.getUserId(), role.getRoleId());
        if (buildingUserRoleRepository.existsById(id)) {
            throw new ConflictException("Staff role already assigned for this building");
        }

        BuildingUserRole saved = buildingUserRoleRepository.save(new BuildingUserRole(building, user, role));
        return toStaffResponse(saved);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public List<BuildingStaffResponse> listStaff(Long buildingId, String actorEmail) {
        User actor = findUserByEmail(actorEmail);
        accessControlService.requireBuildingAccess(actor.getUserId(), buildingId);
        findBuildingOrThrow(buildingId);

        return buildingUserRoleRepository.findByIdBuildingId(buildingId)
                .stream()
                .map(this::toStaffResponse)
                .toList();
    }

    private Map<Long, BuildingStatisticsResponse> fetchStatisticsMap(Collection<Long> buildingIds) {
        Map<Long, BuildingStatisticsResponse> result = new HashMap<>();
        if (buildingIds == null || buildingIds.isEmpty()) {
            return result;
        }
        List<ApartmentRepository.BuildingStatsProjection> rows =
                apartmentRepository.findBuildingStatisticsByBuildingIds(buildingIds);
        for (ApartmentRepository.BuildingStatsProjection row : rows) {
            int floors = row.getNumberOfFloors() != null ? row.getNumberOfFloors() : 0;
            long total = row.getTotalApartments() != null ? row.getTotalApartments() : 0L;
            long occupied = row.getOccupiedApartments() != null ? row.getOccupiedApartments() : 0L;
            long vacant = row.getVacantApartments() != null ? row.getVacantApartments() : 0L;
            long maintenance = row.getMaintenanceApartments() != null ? row.getMaintenanceApartments() : 0L;
            BigDecimal rate = computeOccupancyRate(occupied, total);
            result.put(
                    row.getBuildingId(),
                    new BuildingStatisticsResponse(
                            row.getBuildingId(),
                            floors,
                            total,
                            occupied,
                            vacant,
                            maintenance,
                            rate
                    )
            );
        }
        return result;
    }

    private BigDecimal computeOccupancyRate(long occupied, long total) {
        if (total <= 0L) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(occupied)
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private Building findBuildingOrThrow(Long buildingId) {
        return buildingRepository.findById(buildingId)
                .orElseThrow(() -> new ResourceNotFoundException("Building not found"));
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private BuildingStaffResponse toStaffResponse(BuildingUserRole bur) {
        return new BuildingStaffResponse(
                bur.getBuilding().getBuildingId(),
                bur.getUser().getUserId(),
                bur.getUser().getEmail(),
                bur.getUser().getFullName(),
                bur.getRole().getRoleCode(),
                bur.getAssignedAt()
        );
    }
}
