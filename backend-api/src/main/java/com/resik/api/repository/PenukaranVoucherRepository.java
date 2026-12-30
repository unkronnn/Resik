package com.resik.api.repository;

import com.resik.api.entity.PenukaranVoucher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PenukaranVoucherRepository extends JpaRepository<PenukaranVoucher, Long> {
    @Query("SELECT p FROM PenukaranVoucher p JOIN FETCH p.voucher JOIN FETCH p.user WHERE p.user.id = :userId ORDER BY p.createdAt DESC")
    List<PenukaranVoucher> findMilik(@Param("userId") Long userId);

    @Query("SELECT p FROM PenukaranVoucher p JOIN FETCH p.voucher JOIN FETCH p.user ORDER BY p.createdAt DESC")
    List<PenukaranVoucher> findSemua();

    boolean existsByVoucherId(Long voucherId);
}
