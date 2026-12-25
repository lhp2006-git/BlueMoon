package com.bluemoon.visitor.repository;
import com.bluemoon.visitor.entity.Visitor; import org.springframework.data.jpa.repository.JpaRepository;
public interface VisitorRepository extends JpaRepository<Visitor,Long>{}
