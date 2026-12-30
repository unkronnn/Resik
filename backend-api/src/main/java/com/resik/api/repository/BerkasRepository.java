package com.resik.api.repository;

import com.resik.api.entity.Berkas;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BerkasRepository extends JpaRepository<Berkas, UUID> {
    boolean existsByIdAndPemilikId(UUID id, Long pemilikId);
}
