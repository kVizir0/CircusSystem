package com.example.demo.repository;

import com.example.demo.circus.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    Optional<User> findByStaffId(Long staffId);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.staff s LEFT JOIN FETCH s.position")
    List<User> findAllWithStaff();
}