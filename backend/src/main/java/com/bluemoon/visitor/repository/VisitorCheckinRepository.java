package com.bluemoon.visitor.repository;
import com.bluemoon.visitor.entity.VisitorCheckin; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface VisitorCheckinRepository extends JpaRepository<VisitorCheckin,Long>{ List<VisitorCheckin> findByRegistrationIdOrderByOccurredAtAsc(Long id); boolean existsByRegistrationIdAndType(Long id,String type); }
