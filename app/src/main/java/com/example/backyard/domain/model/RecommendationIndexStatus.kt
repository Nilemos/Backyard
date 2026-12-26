package com.example.backyard.domain.model

data class RecommendationIndexStatus(
    val isIndexing: Boolean = false,
    val processed: Int = 0,
    val total: Int = 0,
)
