package com.resik.api.repository;

import com.resik.api.entity.ArtikelEdukasi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ArtikelEdukasiRepository extends JpaRepository<ArtikelEdukasi, Long> {
    List<ArtikelEdukasi> findByKategoriOrderByCreatedAtDesc(String kategori);
    List<ArtikelEdukasi> findAllByOrderByCreatedAtDesc();

    @Query("""
        SELECT a FROM ArtikelEdukasi a
        WHERE LOWER(a.judul) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(a.konten) LIKE LOWER(CONCAT('%', :q, '%'))
        ORDER BY a.createdAt DESC
        """)
    List<ArtikelEdukasi> searchByKeyword(@Param("q") String keyword);
}
