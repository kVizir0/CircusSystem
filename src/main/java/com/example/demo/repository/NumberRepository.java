package com.example.demo.repository;

import com.example.demo.circus.entity.Number;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NumberRepository extends JpaRepository<Number, Long> {

    List<Number> findByNameContainingIgnoreCase(String name);

    @Query("SELECT n FROM Number n ORDER BY n.name")
    List<Number> findAllOrderedByName();

    @Query("SELECT n FROM Number n LEFT JOIN FETCH n.performers WHERE n.id = :id")
    Number findByIdWithPerformers(@Param("id") Long id);

    @Query("SELECT DISTINCT n FROM Number n LEFT JOIN FETCH n.performers ORDER BY n.name")
    List<Number> findAllWithPerformers();

    @Query("SELECT DISTINCT n FROM Number n LEFT JOIN FETCH n.performers p WHERE p IS NOT NULL ORDER BY n.name")
    List<Number> findAllWithNonEmptyPerformers();
}