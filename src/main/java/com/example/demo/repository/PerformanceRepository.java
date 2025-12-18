package com.example.demo.repository;

import com.example.demo.circus.entity.Performance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PerformanceRepository extends JpaRepository<Performance, Long> {

    List<Performance> findByNameContainingIgnoreCase(String name);

    @Query("SELECT p FROM Performance p ORDER BY p.name")
    List<Performance> findAllOrderedByName();

    @Query("SELECT p FROM Performance p LEFT JOIN FETCH p.numbers WHERE p.id = :id")
    Performance findByIdWithNumbers(@Param("id") Long id);

    @Query("SELECT DISTINCT p FROM Performance p LEFT JOIN FETCH p.numbers ORDER BY p.name")
    List<Performance> findAllWithNumbers();
}