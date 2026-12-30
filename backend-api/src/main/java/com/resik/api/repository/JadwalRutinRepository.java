package com.resik.api.repository;

import com.resik.api.entity.JadwalRutin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface JadwalRutinRepository extends JpaRepository<JadwalRutin, Long>, KunciJadwalRutin {

    List<JadwalRutin> findByUserIdOrderByIdDesc(Long userId);

    long countByUserId(Long userId);

    @Query("SELECT j.id FROM JadwalRutin j WHERE j.aktif = true AND j.berikutnya <= :batas ORDER BY j.berikutnya, j.id")
    List<Long> findJatuhTempo(@Param("batas") LocalDate batas);

}
