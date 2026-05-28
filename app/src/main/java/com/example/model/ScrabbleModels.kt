package com.example.model

enum class BonusType(val abbreviation: String, val displayName: String) {
    NONE("", "Normal"),
    DL("DL", "Double Letter"),
    TL("TL", "Triple Letter"),
    DW("DW", "Double Word"),
    TW("TW", "Triple Word"),
    START("★", "Start")
}

data class Tile(
    val letter: Char,
    val score: Int
)

data class BoardCell(
    val row: Int,
    val col: Int,
    val char: Char? = null,
    val isLocked: Boolean = false, // True if permanently submitted
    val isBlank: Boolean = false, // True if the tile placed is a blank tile representing another char
    val bonusType: BonusType = BonusType.NONE
)

fun getBonusType(r: Int, c: Int): BonusType {
    if (r == 7 && c == 7) return BonusType.START
    
    // Triple Word (TW) - corners and mid-edges
    val twPoints = listOf(0, 7, 14)
    if (r in twPoints && c in twPoints) {
        if (!(r == 7 && c == 7)) return BonusType.TW
    }
    
    // Double Word (DW) - diagonal segments
    if (r == c || r + c == 14) {
        if (r in 1..4 || r in 10..13) return BonusType.DW
    }
    
    // Triple Letter (TL)
    val tlCoordinates = listOf(
        Pair(1, 5), Pair(1, 9),
        Pair(5, 1), Pair(5, 5), Pair(5, 9), Pair(5, 13),
        Pair(9, 1), Pair(9, 5), Pair(9, 9), Pair(9, 13),
        Pair(13, 5), Pair(13, 9)
    )
    if (Pair(r, c) in tlCoordinates) return BonusType.TL
    
    // Double Letter (DL)
    val dlCoordinates = listOf(
        Pair(0, 3), Pair(0, 11),
        Pair(2, 6), Pair(2, 8),
        Pair(3, 0), Pair(3, 7), Pair(3, 14),
        Pair(6, 2), Pair(6, 6), Pair(6, 8), Pair(6, 12),
        Pair(7, 3), Pair(7, 11),
        Pair(8, 2), Pair(8, 6), Pair(8, 8), Pair(8, 12),
        Pair(11, 0), Pair(11, 7), Pair(11, 14),
        Pair(12, 6), Pair(12, 8),
        Pair(14, 3), Pair(14, 11)
    )
    if (Pair(r, c) in dlCoordinates) return BonusType.DL
    
    return BonusType.NONE
}

// Letter scores as standard in Scrabble
val letterScores = mapOf(
    'A' to 1, 'B' to 3, 'C' to 3, 'D' to 2, 'E' to 1, 'F' to 4, 'G' to 2, 'H' to 4,
    'I' to 1, 'J' to 8, 'K' to 5, 'L' to 1, 'M' to 3, 'N' to 1, 'O' to 1, 'P' to 3,
    'Q' to 10, 'R' to 1, 'S' to 1, 'T' to 1, 'U' to 1, 'V' to 4, 'W' to 4, 'X' to 8,
    'Y' to 4, 'Z' to 10, ' ' to 0 // Blank tile is 0 points
)

// Initial bag distribution
val tileDistribution = mapOf(
    'A' to 9, 'B' to 2, 'C' to 2, 'D' to 4, 'E' to 12, 'F' to 2, 'G' to 3, 'H' to 2,
    'I' to 9, 'J' to 1, 'K' to 1, 'L' to 4, 'M' to 2, 'N' to 6, 'O' to 8, 'P' to 2,
    'Q' to 1, 'R' to 6, 'S' to 4, 'T' to 6, 'U' to 4, 'V' to 2, 'W' to 2, 'X' to 1,
    'Y' to 2, 'Z' to 1, ' ' to 2
)
