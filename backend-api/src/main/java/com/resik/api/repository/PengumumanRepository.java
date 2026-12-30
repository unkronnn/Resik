package com.resik.api.repository;

import com.resik.api.entity.Pengumuman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PengumumanRepository extends JpaRepository<Pengumuman, Long> {

    List<Pengumuman> findTop50ByOrderByIdDesc();

    /** Satu perintah untuk semua penerima, supaya ribuan warga tidak berarti ribuan simpanan satu per satu. */
    @Modifying
    @Query(nativeQuery = true, value = """
        INSERT INTO notifikasi (user_id, judul, pesan, status, created_at)
        SELECT id, :judul, :isi, 'TERKIRIM', LOCALTIMESTAMP FROM users WHERE is_active AND role IN (:peran)
        """)
    int kirimKe(@Param("judul") String judul, @Param("isi") String isi, @Param("peran") Collection<String> peran);
}
