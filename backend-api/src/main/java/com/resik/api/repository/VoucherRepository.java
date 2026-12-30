package com.resik.api.repository;

import com.resik.api.entity.Voucher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long>, KunciVoucher {
    List<Voucher> findByAktifTrueOrderByPoinAsc();

}
