package com.resik.api.repository;

import com.resik.api.entity.Masyarakat;
import com.resik.api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, KunciUser {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    Optional<User> findFirstByEmailIgnoreCaseOrderByIdAsc(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByUsername(String username);

    Optional<User> findByTelpLogin(String telpLogin);

    Optional<User> findByGoogleSub(String googleSub);

    @Query("SELECT COUNT(a) FROM Admin a WHERE a.aktif = true")
    long countAdminAktif();

    @Query("SELECT a FROM Admin a WHERE a.aktif = true")
    List<com.resik.api.entity.Admin> findAdminAktif();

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
