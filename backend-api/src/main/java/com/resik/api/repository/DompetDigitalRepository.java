package com.resik.api.repository;

import com.resik.api.entity.DompetDigital;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface DompetDigitalRepository extends JpaRepository<DompetDigital, Long> {
    Optional<DompetDigital> findByUserId(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DompetDigital d WHERE d.user.id = :userId")
    Optional<DompetDigital> findByUserIdForUpdate(@Param("userId") Long userId);
}
