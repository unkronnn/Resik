package com.resik.api.repository;

import com.resik.api.entity.DompetTransaksi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DompetTransaksiRepository extends JpaRepository<DompetTransaksi, Long>, KunciDompetTransaksi {
    @Query("""
        SELECT dt FROM DompetTransaksi dt
        INNER JOIN dt.dompet d
        WHERE d.user.id = :userId
        ORDER BY dt.createdAt DESC
        """)
    List<DompetTransaksi> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("SELECT dt FROM DompetTransaksi dt JOIN FETCH dt.dompet d JOIN FETCH d.user ORDER BY dt.createdAt DESC LIMIT 100")
    List<DompetTransaksi> findMutasiTerbaru();

    @Query("SELECT dt FROM DompetTransaksi dt JOIN FETCH dt.dompet d JOIN FETCH d.user WHERE dt.statusPencairan IS NOT NULL AND dt.jenis = :jenis ORDER BY dt.createdAt DESC LIMIT 200")
    List<DompetTransaksi> findPermintaan(@Param("jenis") String jenis);

    @Query("SELECT COUNT(dt) FROM DompetTransaksi dt WHERE dt.dompet.user.id = :userId AND dt.jenis = 'DEPOSIT' AND dt.statusPencairan = 'MENUNGGU'")
    long countDepositMenunggu(@Param("userId") Long userId);

    boolean existsByBuktiId(java.util.UUID buktiId);

    /** Jumlah transfer yang masih menunggu atau baru saja dipakai tidak boleh muncul lagi untuk warga lain. */
    @Query("SELECT COUNT(dt) > 0 FROM DompetTransaksi dt WHERE dt.kodeUnik IS NOT NULL AND dt.jumlah = :jumlah AND (dt.statusPencairan = 'MENUNGGU' OR dt.createdAt > :sejak)")
    boolean jumlahTransferTerpakai(@Param("jumlah") java.math.BigDecimal jumlah, @Param("sejak") java.time.LocalDateTime sejak);

    java.util.Optional<DompetTransaksi> findByOrderId(String orderId);

    @Query("SELECT dt.id FROM DompetTransaksi dt WHERE dt.orderId = :orderId")
    java.util.Optional<Long> idDariOrder(@Param("orderId") String orderId);

    /** Pembayaran online yang hasilnya masih bisa berubah, termasuk yang dibatalkan warga tetapi tautannya masih hidup. */
    @Query("""
        SELECT dt.orderId FROM DompetTransaksi dt
        WHERE dt.metode = 'ONLINE' AND dt.urlBayar IS NOT NULL AND dt.createdAt < :sebelum
          AND (dt.statusPencairan = 'MENUNGGU' OR (dt.statusPencairan IN ('DIBATALKAN', 'KEDALUWARSA') AND dt.kedaluwarsaAt > :sejak))
        ORDER BY CASE WHEN dt.statusPencairan = 'MENUNGGU' THEN 0 ELSE 1 END, dt.id DESC
        LIMIT 200
        """)
    List<String> onlineBelumPasti(@Param("sebelum") java.time.LocalDateTime sebelum, @Param("sejak") java.time.LocalDateTime sejak);

    @Query("SELECT dt.id FROM DompetTransaksi dt WHERE dt.dompet.user.id = :userId AND dt.metode = 'TUNAI' AND dt.statusPencairan = 'MENUNGGU' AND dt.jumlah = :jumlah ORDER BY dt.id")
    List<Long> tunaiMenunggu(@Param("userId") Long userId, @Param("jumlah") java.math.BigDecimal jumlah);

    @Query("SELECT dt FROM DompetTransaksi dt JOIN FETCH dt.dompet d JOIN FETCH d.user JOIN FETCH dt.penerima WHERE dt.disetorAt IS NULL ORDER BY dt.penerima.nama, dt.penerima.id, dt.id DESC")
    List<DompetTransaksi> kasBelumDisetor();

    @Query("SELECT dt FROM DompetTransaksi dt JOIN FETCH dt.dompet d JOIN FETCH d.user WHERE dt.penerima.id = :petugasId AND dt.disetorAt IS NULL ORDER BY dt.id DESC")
    List<DompetTransaksi> kasBelumDisetorOleh(@Param("petugasId") Long petugasId);
}
