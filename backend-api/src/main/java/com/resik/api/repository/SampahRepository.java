package com.resik.api.repository;

import com.resik.api.entity.Sampah;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SampahRepository extends JpaRepository<Sampah, Long> {
    List<Sampah> findByIsActiveTrue();
    List<Sampah> findByKategori(String kategori);

    @Query("""
        SELECT s FROM Sampah s
        WHERE s.isActive = true
          AND (LOWER(s.nama) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(s.kategori) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(COALESCE(s.deskripsi, '')) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY s.kategori ASC, s.nama ASC
        """)
    List<Sampah> searchByKeyword(@Param("q") String keyword);
}
