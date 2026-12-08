package com.example.demo.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Réponse paginée stable pour le front-end :
 * { content: [...], page: 0, size: 12, totalElements: 40, totalPages: 4 }
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
