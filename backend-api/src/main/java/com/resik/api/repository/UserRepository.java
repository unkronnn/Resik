package com.resik.api.repository;

import com.resik.api.entity.Masyarakat;
import com.resik.api.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT m FROM Masyarakat m
        ORDER BY COALESCE(m.poinReward, 0) DESC, m.id ASC
        """)
    List<Masyarakat> findLeaderboardOrderByPoinDesc();

    @Query("""
        SELECT u FROM User u
        WHERE LOWER(u.nama) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :q, '%'))
        ORDER BY u.nama ASC
        """)
    List<User> searchByKeyword(@Param("q") String keyword);
}
