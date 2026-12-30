package com.resik.api.repository;

import com.resik.api.entity.Transaksi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransaksiRepository extends JpaRepository<Transaksi, Long> {
    @Query("""
        SELECT t FROM Transaksi t
        INNER JOIN FETCH t.penjemputan p
        INNER JOIN FETCH p.user u
        WHERE u.id = :userId
        ORDER BY t.tanggal DESC
        """)
    List<Transaksi> findByPenjemputanUserId(@Param("userId") Long userId);

    @Query("""
        SELECT t FROM Transaksi t
        INNER JOIN FETCH t.penjemputan p
        INNER JOIN FETCH p.user u
        ORDER BY t.tanggal DESC
        """)
    List<Transaksi> findAllWithPenjemputan();

    @Query("""
        SELECT t FROM Transaksi t
        INNER JOIN FETCH t.penjemputan p
        INNER JOIN FETCH p.user u
        WHERE t.tanggal BETWEEN :start AND :end
        ORDER BY t.tanggal DESC
        """)
    List<Transaksi> findByTanggalBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("""
        SELECT COUNT(t), COALESCE(SUM(CASE WHEN t.ditagih = TRUE THEN t.totalHarga ELSE 0 END), 0)
        FROM Transaksi t
        WHERE t.status = com.resik.api.entity.Transaksi$TransaksiStatus.BERHASIL
        """)
    Object[] aggregateBerhasilTotals();

    @Query("""
        SELECT COUNT(t), COALESCE(SUM(CASE WHEN t.ditagih = TRUE THEN t.totalHarga ELSE 0 END), 0)
        FROM Transaksi t
        WHERE t.status = com.resik.api.entity.Transaksi$TransaksiStatus.BERHASIL
          AND t.tanggal BETWEEN :start AND :end
        """)
    Object[] aggregateBerhasilTotalsBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("""
        SELECT COALESCE(SUM(d.beratAktual), 0)
        FROM DetailPenjemputan d
        INNER JOIN d.penjemputan p
        INNER JOIN p.transaksi t
        WHERE t.status = com.resik.api.entity.Transaksi$TransaksiStatus.BERHASIL
        """)
    BigDecimal sumBeratAktualBerhasil();

    @Query("""
        SELECT COALESCE(SUM(d.beratAktual), 0)
        FROM DetailPenjemputan d
        INNER JOIN d.penjemputan p
        INNER JOIN p.transaksi t
        WHERE t.status = com.resik.api.entity.Transaksi$TransaksiStatus.BERHASIL
          AND t.tanggal BETWEEN :start AND :end
        """)
    BigDecimal sumBeratAktualBerhasilBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("""
        SELECT s.kategori, COALESCE(SUM(d.beratAktual), 0), COALESCE(SUM(d.subtotal), 0)
        FROM DetailPenjemputan d
        INNER JOIN d.sampah s
        INNER JOIN d.penjemputan p
        INNER JOIN p.transaksi t
        WHERE t.status = com.resik.api.entity.Transaksi$TransaksiStatus.BERHASIL
        GROUP BY s.kategori
        ORDER BY s.kategori ASC
        """)
    List<Object[]> aggregateByKategori();

    /** Peringkat warga pada satu periode: [userId, nama, total nilai setoran]. */
    @Query("""
        SELECT u.id, u.nama, SUM(t.totalHarga)
        FROM Transaksi t
        INNER JOIN t.penjemputan p
        INNER JOIN p.user u
        WHERE t.status = com.resik.api.entity.Transaksi$TransaksiStatus.BERHASIL
          AND t.tanggal >= :sejak
          AND u.aktif = true
        GROUP BY u.id, u.nama
        ORDER BY SUM(t.totalHarga) DESC, u.id ASC
        LIMIT 100
        """)
    List<Object[]> peringkatSejak(@Param("sejak") LocalDateTime sejak);

    /** Performa unit bank sampah: [lokasiId, jumlah setoran, total kg, total nilai]. */
    @Query("""
        SELECT l.id, COUNT(DISTINCT p.id), COALESCE(SUM(d.beratAktual), 0), COALESCE(SUM(d.subtotal), 0)
        FROM DetailPenjemputan d
        INNER JOIN d.penjemputan p
        INNER JOIN p.lokasi l
        INNER JOIN p.transaksi t
        WHERE t.status = com.resik.api.entity.Transaksi$TransaksiStatus.BERHASIL
          AND t.tanggal >= :sejak
        GROUP BY l.id
        """)
    List<Object[]> performaUnitSejak(@Param("sejak") LocalDateTime sejak);

    @Query("""
        SELECT s.kategori, COALESCE(SUM(d.beratAktual), 0), COALESCE(SUM(d.subtotal), 0)
        FROM DetailPenjemputan d
        INNER JOIN d.sampah s
        INNER JOIN d.penjemputan p
        INNER JOIN p.transaksi t
        WHERE t.status = com.resik.api.entity.Transaksi$TransaksiStatus.BERHASIL
          AND t.tanggal BETWEEN :start AND :end
        GROUP BY s.kategori
        ORDER BY s.kategori ASC
        """)
    List<Object[]> aggregateByKategoriBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
