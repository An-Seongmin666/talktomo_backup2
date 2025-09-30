package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.CodeEntity;
import net.datasa.b1102.talktomo.domain.entity.CodeID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodeRepository extends JpaRepository<CodeEntity, CodeID> {
}