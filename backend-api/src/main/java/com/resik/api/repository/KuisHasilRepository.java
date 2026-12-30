package com.resik.api.repository;

import com.resik.api.entity.KuisHasil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface KuisHasilRepository extends JpaRepository<KuisHasil, Long> {
    Optional<KuisHasil> findByUserIdAndTanggal(Long userId, LocalDate tanggal);
}
