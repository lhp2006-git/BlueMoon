package com.bluemoon.visitor.repository;
import com.bluemoon.visitor.entity.VisitorRegistration; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import java.util.*;
public interface VisitorRegistrationRepository extends JpaRepository<VisitorRegistration,Long>, JpaSpecificationExecutor<VisitorRegistration>{
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @Query("select r from VisitorRegistration r where r.id=:id") Optional<VisitorRegistration> findForUpdate(@Param("id") Long id);
 @EntityGraph(attributePaths={"visitor","apartment","apartment.building","registeredBy"})
 @Query("select r from VisitorRegistration r where r.id=:id") Optional<VisitorRegistration> findDetailsById(@Param("id") Long id);
}
