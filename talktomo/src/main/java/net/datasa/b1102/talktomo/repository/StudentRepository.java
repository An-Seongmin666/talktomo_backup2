package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.StudentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<StudentEntity, String> {
}
