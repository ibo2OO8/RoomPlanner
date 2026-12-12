package com.ibrohimapk3.roomplanner.domain.model

enum class ArchitecturalElementType(
    val displayName: String,
    val requiresWallAttachment: Boolean
) {
    DOOR("Дверь", true),
    WINDOW("Окно", true),
    PARTITION("Перегородка", false),
    COLUMN("Колонна", false),
    OBSTACLE("Препятствие", false),
    INNER_WALL("Внутренняя стена", false)
}

enum class DoorSwingDirection(val displayName: String) {
    LEFT_INWARD("Внутрь влево"),
    RIGHT_INWARD("Внутрь вправо"),
    LEFT_OUTWARD("Наружу влево"),
    RIGHT_OUTWARD("Наружу вправо")
}

/**
 * Архитектурный элемент помещения (в метрах).
 * Двери и окна привязываются к конкретной стене через [wallId] и нормализованное смещение [wallOffsetRatio] (0..1).
 */
data class ArchitecturalElement(
    val id: String,
    val type: ArchitecturalElementType,
    val name: String = type.displayName,
    val x: Double,
    val y: Double,
    val width: Double,
    val depth: Double,
    val rotation: Double = 0.0,
    val wallId: String? = null,
    val wallOffsetRatio: Double? = null,
    val swingDirection: DoorSwingDirection = DoorSwingDirection.LEFT_INWARD
)
