package com.resik.api.repository;

import com.resik.api.entity.Penjemputan;
import com.resik.api.entity.Penjemputan.PenjemputanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PenjemputanRepository extends JpaRepository<Penjemputan, Long> {
    @Query("SELECT p FROM Penjemputan p WHERE p.user.id = :userId ORDER BY p.id DESC")
    List<Penjemputan> findByUserId(@Param("userId") Long userId);

    @Query("SELECT COUNT(p) FROM Penjemputan p WHERE p.lokasi.id = :lokasiId AND p.tanggalJemput = :tanggal AND p.jenis = 'JEMPUT' AND p.status <> com.resik.api.entity.Penjemputan$PenjemputanStatus.DIBATALKAN")
    long countAktif(@Param("lokasiId") Long lokasiId, @Param("tanggal") LocalDate tanggal);
    List<Penjemputan> findByStatus(PenjemputanStatus status);
    List<Penjemputan> findByPetugasId(Long petugasId);
    Optional<Penjemputan> findByQrCode(String qrCode);
    Optional<Penjemputan> findByKunciSetoran(String kunciSetoran);

    @Query("SELECT p FROM Penjemputan p JOIN FETCH p.user LEFT JOIN FETCH p.petugas LEFT JOIN FETCH p.transaksi WHERE p.konfirmasi IS NOT NULL ORDER BY p.konfirmasiAt DESC")
    List<Penjemputan> findUlasan(org.springframework.data.domain.Pageable halaman);

    @Query("""
        SELECT p FROM Penjemputan p JOIN FETCH p.user LEFT JOIN FETCH p.petugas
        WHERE p.tanggalJemput = :tanggal AND p.pengingatAt IS NULL AND p.createdAt < :sebelum
          AND p.status IN (com.resik.api.entity.Penjemputan$PenjemputanStatus.MENUNGGU, com.resik.api.entity.Penjemputan$PenjemputanStatus.DIJADWALKAN)
        """)
    List<Penjemputan> findPerluDiingatkan(@Param("tanggal") LocalDate tanggal, @Param("sebelum") java.time.LocalDateTime sebelum);

    @Query("""
        SELECT DISTINCT p FROM Penjemputan p
        INNER JOIN FETCH p.user u
        LEFT JOIN FETCH p.petugas pt
        LEFT JOIN FETCH p.transaksi t
        LEFT JOIN FETCH p.detailList d
        LEFT JOIN FETCH d.sampah s
        ORDER BY p.id DESC
        """)
    List<Penjemputan> findAllWithRelations();

    @Query("""
        SELECT DISTINCT p FROM Penjemputan p
        INNER JOIN FETCH p.user u
        LEFT JOIN FETCH p.petugas pt
        LEFT JOIN FETCH p.transaksi t
        WHERE LOWER(p.alamat) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(COALESCE(p.catatan, '')) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(u.nama) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(CAST(p.status AS string)) LIKE LOWER(CONCAT('%', :q, '%'))
        ORDER BY p.id DESC
        """)
    List<Penjemputan> searchByKeyword(@Param("q") String keyword);

    @Query("""
        SELECT DISTINCT p FROM Penjemputan p
        INNER JOIN FETCH p.user u
        LEFT JOIN FETCH p.transaksi t
        WHERE p.tanggalJemput BETWEEN :startDate AND :endDate
        ORDER BY p.tanggalJemput DESC, p.id DESC
        """)
    List<Penjemputan> findByTanggalJemputBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    long countByTanggalJemputBetween(LocalDate startDate, LocalDate endDate);
}
