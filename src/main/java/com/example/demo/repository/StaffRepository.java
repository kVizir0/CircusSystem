package com.example.demo.repository;

import com.example.demo.circus.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StaffRepository extends JpaRepository<Staff, Long> {

    // Сотрудники без учетной записи
    List<Staff> findByUserIsNull();

    // Сотрудники с определенными должностями и без учетной записи
    @Query("SELECT s FROM Staff s LEFT JOIN s.user u WHERE u IS NULL AND s.position.name IN :positions")
    List<Staff> findByUserIsNullAndPositionNameIn(@Param("positions") List<String> positions);

    // Все сотрудники, которые могут получить учетную запись
    @Query("SELECT s FROM Staff s LEFT JOIN s.user u WHERE u IS NULL " +
            "AND s.position.name IN ('Администратор', 'Менеджер по подбору персонала', 'Менеджер-планировщик') " +
            "ORDER BY s.lastName, s.firstName")
    List<Staff> findEligibleForUserAccount();
}