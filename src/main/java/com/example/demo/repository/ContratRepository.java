package com.example.demo.repository;

import com.example.demo.entity.Contrat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ContratRepository extends JpaRepository<Contrat, Long> {

    Optional<Contrat> findByBienId(Long bienId);

    boolean existsByBienId(Long bienId);
}
