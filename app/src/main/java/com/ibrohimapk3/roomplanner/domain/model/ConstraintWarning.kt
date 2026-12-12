package com.ibrohimapk3.roomplanner.domain.model

enum class ConstraintType {
    OUT_OF_BOUNDS,
    FURNITURE_OVERLAP,
    ARCHITECTURAL_OVERLAP,
    DOOR_BLOCKED,
    WINDOW_BLOCKED
}

enum class ConstraintSeverity {
    WARNING,
    ERROR
}

data class ConstraintWarning(
    val id: String,
    val type: ConstraintType,
    val severity: ConstraintSeverity,
    val message: String,
    val affectedIds: Set<String>
)
