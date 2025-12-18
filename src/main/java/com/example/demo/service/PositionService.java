package com.example.demo.service;

import com.example.demo.circus.entity.Position;
import com.example.demo.repository.PositionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PositionService {

    @Autowired
    private PositionRepository positionRepository;

    // Получить все должности
    public List<Position> getAllPositions() {
        return positionRepository.findAll();
    }

    // Получить должность по ID
    public Optional<Position> getPositionById(Long id) {
        return positionRepository.findById(id);
    }

    // Сохранить новую должность
    public Position savePosition(Position position) {
        return positionRepository.save(position);
    }

    // Удалить должность
    public void deletePosition(Long id) {
        positionRepository.deleteById(id);
    }
}