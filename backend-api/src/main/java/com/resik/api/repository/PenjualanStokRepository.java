package com.resik.api.repository;

import com.resik.api.entity.PenjualanStok;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PenjualanStokRepository extends JpaRepository<PenjualanStok, Long> {
    @Query("SELECT p.kategori, SUM(p.berat), SUM(p.berat * p.hargaPerKg) FROM PenjualanStok p GROUP BY p.kategori")
    List<Object[]> totalPerKategori();

    List<PenjualanStok> findTop50ByOrderByCreatedAtDesc();
}
