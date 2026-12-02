package com.example.demo.repository;

import com.example.demo.entity.Paiement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {

    List<Paiement> findByLocationIdOrderByDatePaiementDesc(Long locationId);
}
