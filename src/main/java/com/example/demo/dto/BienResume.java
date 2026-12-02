package com.example.demo.dto;

import com.example.demo.entity.Bien;

public record BienResume(
        Long id,
        String titre,
        String ville,
        String quartier,
        Integer prix) {

    public static BienResume from(Bien b) {
        if (b == null) return null;
        return new BienResume(b.getId(), b.getTitre(), b.getVille(), b.getQuartier(), b.getPrix());
    }
}
