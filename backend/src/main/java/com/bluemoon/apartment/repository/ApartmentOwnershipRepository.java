package com.bluemoon.apartment.repository;

import com.bluemoon.apartment.entity.ApartmentOwnership;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApartmentOwnershipRepository extends JpaRepository<ApartmentOwnership, Long> {

    List<ApartmentOwnership> findByApartmentApartmentIdAndValidToIsNull(Long apartmentId);

    Page<ApartmentOwnership> findByApartmentApartmentIdAndValidToIsNull(Long apartmentId, Pageable pageable);

    List<ApartmentOwnership> findByApartmentApartmentId(Long apartmentId);

    Page<ApartmentOwnership> findByApartmentApartmentId(Long apartmentId, Pageable pageable);

    Page<ApartmentOwnership> findByResidentResidentId(Long residentId, Pageable pageable);

    List<ApartmentOwnership> findByResidentResidentIdAndValidToIsNull(Long residentId);

    List<ApartmentOwnership> findByResidentResidentId(Long residentId);
}
