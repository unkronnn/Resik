package com.resik.api.repository;

import com.resik.api.entity.DompetTransaksi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DompetTransaksiRepository extends JpaRepository<DompetTransaksi, Long> {
    @Query("""
        SELECT dt FROM DompetTransaksi dt
        INNER JOIN dt.dompet d
        WHERE d.user.id = :userId
        ORDER BY dt.createdAt DESC
        """)
    List<DompetTransaksi> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);
}
