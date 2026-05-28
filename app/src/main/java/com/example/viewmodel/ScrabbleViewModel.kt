package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.db.GameSession
import com.example.db.HighScore
import com.example.db.ScrabbleDatabase
import com.example.db.ScrabbleRepository
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Random

data class ScrabbleUiState(
    val board: List<BoardCell> = emptyList(),
    val playerRack: List<Char> = emptyList(),
    val isPlayerTurn: Boolean = true,
    val playerScore: Int = 0,
    val aiScore: Int = 0,
    val bagSize: Int = 0,
    val lastMessage: String = "Welcome to Scrabble! Drag or tap tiles to place them on the board.",
    val isDictionaryLoaded: Boolean = false,
    val isGameOver: Boolean = false,
    val winningMessage: String = "",
    val topScores: List<HighScore> = emptyList()
)

class ScrabbleViewModel(application: Application) : AndroidViewModel(application) {

    // Database Setup
    private val database = ScrabbleDatabase.getDatabase(application)
    private val repository = ScrabbleRepository(database.dao)

    // UI state
    private val _uiState = MutableStateFlow(ScrabbleUiState())
    val uiState: StateFlow<ScrabbleUiState> = _uiState.asStateFlow()

    // Game engine state
    private val boardCells = MutableList(225) { index ->
        val r = index / 15
        val c = index % 15
        BoardCell(r, c, null, false, false, getBonusType(r, c))
    }
    
    private val playerRack = mutableListOf<Char>()
    private val aiRack = mutableListOf<Char>()
    private val tileBag = mutableListOf<Char>()
    private var isFirstMove = true
    private var isPlayerTurn = true
    private var playerScore = 0
    private var aiScore = 0
    private var lastActionMessage = "Drag tiles to place them, Tap files to return them."
    private var dictionary = HashSet<String>()
    
    // Tracks temporary placements on the board
    // Key: target BoardCell index, Value: letter character placed, and whether it was from a blank tile
    data class TempPlacement(val char: Char, val isBlankRepresenting: Char? = null)
    private val tempPlacements = mutableMapOf<Int, TempPlacement>()
    
    private val random = Random()
    private var aiPassCount = 0

    init {
        // Load Dictionary & Database content
        loadDictionary()
        observeHighScores()
        startNewGame(loadSavedIfExists = true)
    }

    private fun observeHighScores() {
        viewModelScope.launch {
            repository.topScores.collect { scores ->
                _uiState.value = _uiState.value.copy(topScores = scores)
            }
        }
    }

    private fun loadDictionary() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val assetManager = getApplication<Application>().assets
                val words = HashSet<String>()
                assetManager.open("WordBank.txt").bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        words.add(line.trim().lowercase())
                    }
                }
                dictionary = words
                _uiState.value = _uiState.value.copy(isDictionaryLoaded = true)
            } catch (e: Exception) {
                lastActionMessage = "Error loading dictionary: ${e.localizedMessage}"
                updateUiState()
            }
        }
    }

    fun startNewGame(loadSavedIfExists: Boolean = false) {
        viewModelScope.launch {
            if (loadSavedIfExists) {
                val savedSession = repository.getActiveSession()
                if (savedSession != null) {
                    restoreGameSession(savedSession)
                    return@launch
                }
            }
            
            // Generate clean game
            resetEngineState()
            dealInitialTiles()
            saveCurrentGameSession()
            updateUiState()
        }
    }

    private fun resetEngineState() {
        tileBag.clear()
        // Initialize standard 100 tiles
        tileDistribution.forEach { (char, count) ->
            repeat(count) { tileBag.add(char) }
        }
        tileBag.shuffle()

        boardCells.forEachIndexed { index, _ ->
            val r = index / 15
            val c = index % 15
            boardCells[index] = BoardCell(r, c, null, false, false, getBonusType(r, c))
        }

        playerRack.clear()
        aiRack.clear()
        tempPlacements.clear()
        isFirstMove = true
        isPlayerTurn = true
        playerScore = 0
        aiScore = 0
        aiPassCount = 0
        lastActionMessage = "New game started! You have the first turn."
        
        _uiState.value = _uiState.value.copy(isGameOver = false, winningMessage = "")
    }

    private fun dealInitialTiles() {
        drawTiles(playerRack, 7)
        drawTiles(aiRack, 7)
    }

    private fun drawTiles(rack: MutableList<Char>, count: Int) {
        val toDraw = minOf(count, tileBag.size)
        repeat(toDraw) {
            if (tileBag.isNotEmpty()) {
                rack.add(tileBag.removeAt(0))
            }
        }
    }

    private fun updateUiState() {
        val displayBoard = boardCells.mapIndexed { index, cell ->
            val temp = tempPlacements[index]
            if (temp != null) {
                cell.copy(char = temp.char, isLocked = false, isBlank = temp.isBlankRepresenting != null)
            } else {
                cell
            }
        }
        
        _uiState.value = _uiState.value.copy(
            board = displayBoard,
            playerRack = playerRack.toList(),
            isPlayerTurn = isPlayerTurn,
            playerScore = playerScore,
            aiScore = aiScore,
            bagSize = tileBag.size,
            lastMessage = lastActionMessage
        )
    }

    /**
     * Places a tile temporarily from the player's rack onto the board.
     */
    fun placeTempTile(rackIndex: Int, boardIndex: Int, blankChoiceChar: Char? = null) {
        if (!isPlayerTurn || _uiState.value.isGameOver) return
        if (boardIndex !in 0..224) return

        val cell = boardCells[boardIndex]
        if (cell.char != null || tempPlacements.containsKey(boardIndex)) {
            lastActionMessage = "Cell is already occupied!"
            updateUiState()
            return
        }

        if (rackIndex !in playerRack.indices) return
        val letter = playerRack[rackIndex]
        
        // Handle Blank Tile selection
        val letterToUse = if (letter == ' ') {
            blankChoiceChar ?: 'A' // Default to A if not picked
        } else {
            letter
        }

        playerRack.removeAt(rackIndex)
        tempPlacements[boardIndex] = TempPlacement(
            char = letterToUse,
            isBlankRepresenting = if (letter == ' ') letterToUse else null
        )

        lastActionMessage = "Placed '${letterToUse}' temporarily."
        updateUiState()
    }

    /**
     * Recalls a temporarily placed tile back to the player's rack.
     */
    fun recallTempTile(boardIndex: Int) {
        if (!isPlayerTurn) return
        val placement = tempPlacements.remove(boardIndex) ?: return

        // Return core character (space ' ' if blank representation, otherwise letter)
        val originalChar = if (placement.isBlankRepresenting != null) ' ' else placement.char
        playerRack.add(originalChar)

        lastActionMessage = "Recalled tile."
        updateUiState()
    }

    /**
     * Recalls all temporarily placed tiles back to player's rack.
     */
    fun recallAllTempTiles() {
        if (tempPlacements.isEmpty()) return
        tempPlacements.forEach { (_, placement) ->
            val originalChar = if (placement.isBlankRepresenting != null) ' ' else placement.char
            playerRack.add(originalChar)
        }
        tempPlacements.clear()
        lastActionMessage = "Recalled all temporary tiles."
        updateUiState()
    }

    /**
     * Swaps selected tiles from player's rack for new random ones. Passes turn.
     */
    fun swapSelectedTiles(indices: List<Int>) {
        if (!isPlayerTurn || _uiState.value.isGameOver) return
        if (indices.isEmpty()) {
            lastActionMessage = "Select tiles to swap!"
            updateUiState()
            return
        }

        // Return placed tiles first
        recallAllTempTiles()

        val swappedLetters = mutableListOf<Char>()
        // Sort indices descending to remove cleanly without shifting indexes
        indices.sortedDescending().forEach { idx ->
            if (idx in playerRack.indices) {
                swappedLetters.add(playerRack.removeAt(idx))
            }
        }

        // Draw new tiles
        drawTiles(playerRack, swappedLetters.size)

        // Return clean swapped letters to the main bag and shuffle
        tileBag.addAll(swappedLetters)
        tileBag.shuffle()

        lastActionMessage = "Swapped ${swappedLetters.size} tiles. Turn passed to AI."
        endPlayerTurn()
    }

    /**
     * Passes the player's turn to the AI. Recalls any active board placements.
     */
    fun passTurn() {
        if (!isPlayerTurn || _uiState.value.isGameOver) return
        recallAllTempTiles()
        lastActionMessage = "You passed your turn."
        endPlayerTurn()
    }

    private fun endPlayerTurn() {
        isPlayerTurn = false
        updateUiState()
        saveCurrentGameSession()
        
        // AI makes its turn
        executeAiTurn()
    }

    /**
     * Validates and submits temporarily placed tiles.
     */
    fun submitWord() {
        if (!isPlayerTurn || tempPlacements.isEmpty() || _uiState.value.isGameOver) {
            lastActionMessage = "Place some tiles first!"
            updateUiState()
            return
        }

        val placements = tempPlacements.toMap()
        
        // 1. Coordinates list
        val coordinates = placements.keys.map { Pair(it / 15, it % 15) }
        val rows = coordinates.map { it.first }.distinct()
        val cols = coordinates.map { it.second }.distinct()

        // 2. Center check for first turn
        if (isFirstMove) {
            val containsCenter = coordinates.any { it.first == 7 && it.second == 7 }
            if (!containsCenter) {
                lastActionMessage = "The first move must cover the center star (row 8, col 8)."
                updateUiState()
                return
            }
        }

        // 3. Colinearity check (must be placed in a single row or single column)
        if (rows.size > 1 && cols.size > 1) {
            lastActionMessage = "All placed letters must be in a single straight row or column!"
            updateUiState()
            return
        }

        // Determine direction
        val isHorizontal = rows.size == 1
        val constantIndex = if (isHorizontal) rows[0] else cols[0]
        val variableIndices = if (isHorizontal) cols.sorted() else rows.sorted()

        // Check if there are empty gaps between temporarily placed tiles that don't have locked tiles
        val minIdx = variableIndices.first()
        val maxIdx = variableIndices.last()
        for (i in minIdx..maxIdx) {
            val r = if (isHorizontal) constantIndex else i
            val c = if (isHorizontal) i else constantIndex
            val cellIdx = r * 15 + c
            val isTempPlaced = tempPlacements.containsKey(cellIdx)
            val isLockedPlaced = boardCells[cellIdx].char != null
            if (!isTempPlaced && !isLockedPlaced) {
                lastActionMessage = "Your placed letters must be continuous and connected without empty gaps!"
                updateUiState()
                return
            }
        }

        // 4. Connection check: Placed tiles must be adjacent to at least one locked tile (excluding first move)
        if (!isFirstMove) {
            var hasConnection = false
            for (idx in tempPlacements.keys) {
                val r = idx / 15
                val c = idx % 15
                val adjacentOffsets = listOf(Pair(-1, 0), Pair(1, 0), Pair(0, -1), Pair(0, 1))
                for (offset in adjacentOffsets) {
                    val adjR = r + offset.first
                    val adjC = c + offset.second
                    if (adjR in 0..14 && adjC in 0..14) {
                        val adjIndex = adjR * 15 + adjC
                        // If it sits next to an already locked board tile (not in our current temporary map)
                        if (boardCells[adjIndex].char != null && !tempPlacements.containsKey(adjIndex)) {
                            hasConnection = true
                            break
                        }
                    }
                }
                if (hasConnection) break
            }

            if (!hasConnection) {
                lastActionMessage = "New tiles must link to existing letters on the board."
                updateUiState()
                return
            }
        }

        // 5. Gather all newly formed words (the main primary word and any crosswords)
        val formedWordsWithPlacements = collectAllFormedWords(boardCells, placements, isHorizontal, constantIndex, minIdx, maxIdx, isFirstMove)
        if (formedWordsWithPlacements.isEmpty()) {
            lastActionMessage = "Placements do not form any words!"
            updateUiState()
            return
        }

        // 6. Word dictionary validation
        val invalidWord = formedWordsWithPlacements.firstOrNull { !dictionary.contains(it.word.lowercase()) }
        if (invalidWord != null) {
            lastActionMessage = "Word '${invalidWord.word.uppercase()}' is not in the dictionary!"
            updateUiState()
            return
        }

        // 7. Calculate total points earned this turn
        val points = calculateScore(boardCells, placements, formedWordsWithPlacements)
        playerScore += points

        // Lock temporary tiles into the board permanantly
        placements.forEach { (index, placement) ->
            boardCells[index] = boardCells[index].copy(char = placement.char, isLocked = true, isBlank = placement.isBlankRepresenting != null)
        }
        tempPlacements.clear()
        
        // Draw replacement tiles
        drawTiles(playerRack, 7 - playerRack.size)

        lastActionMessage = "You played: ${formedWordsWithPlacements.joinToString { it.word.uppercase() }} for $points points!"
        isFirstMove = false
        
        // Check game over
        if (playerRack.isEmpty() && tileBag.isEmpty()) {
            endGame()
            return
        }

        endPlayerTurn()
    }

    // Helper representing a word formed on the board with cells referenced
    data class FormedWord(val word: String, val cells: List<Int>)

    private fun collectAllFormedWords(
        boardCells: List<BoardCell>,
        temp: Map<Int, TempPlacement>,
        isHorizontal: Boolean,
        constIdx: Int,
        minVarIdx: Int,
        maxVarIdx: Int,
        isFirstMove: Boolean
    ): List<FormedWord> {
        val results = mutableListOf<FormedWord>()

        // A. Primary Word extraction: Gather entire continuous segment spanning from left to right or top to bottom
        var startVar = minVarIdx
        while (startVar > 0) {
            val r = if (isHorizontal) constIdx else startVar - 1
            val c = if (isHorizontal) startVar - 1 else constIdx
            val cellIdx = r * 15 + c
            if (boardCells[cellIdx].char != null || temp.containsKey(cellIdx)) {
                startVar--
            } else {
                break
            }
        }

        var endVar = maxVarIdx
        while (endVar < 14) {
            val r = if (isHorizontal) constIdx else endVar + 1
            val c = if (isHorizontal) endVar + 1 else constIdx
            val cellIdx = r * 15 + c
            if (boardCells[cellIdx].char != null || temp.containsKey(cellIdx)) {
                endVar++
            } else {
                break
            }
        }

        val primaryCells = mutableListOf<Int>()
        val primaryWordBuilder = StringBuilder()
        for (v in startVar..endVar) {
            val r = if (isHorizontal) constIdx else v
            val c = if (isHorizontal) v else constIdx
            val cellIdx = r * 15 + c
            primaryCells.add(cellIdx)
            val char = temp[cellIdx]?.char ?: boardCells[cellIdx].char ?: ' '
            primaryWordBuilder.append(char)
        }

        if (primaryWordBuilder.length > 1 || (isFirstMove && primaryWordBuilder.length == 1)) {
            results.add(FormedWord(primaryWordBuilder.toString(), primaryCells))
        }

        // B. Secondary crosswords extraction: For each newly placed tile, check perpendicular continuous segments
        temp.keys.forEach { index ->
            val tempPlacedR = index / 15
            val tempPlacedC = index % 15

            // Scan in opposite direction of main word
            val scanHorizontal = !isHorizontal
            val secondaryConstIdx = if (scanHorizontal) tempPlacedR else tempPlacedC
            val secondaryVarIdx = if (scanHorizontal) tempPlacedC else tempPlacedR

            var secStart = secondaryVarIdx
            while (secStart > 0) {
                val r = if (scanHorizontal) secondaryConstIdx else secStart - 1
                val c = if (scanHorizontal) secStart - 1 else secondaryConstIdx
                val cellIdx = r * 15 + c
                // Exclude current index because we are scanning locked board cells or other current placements
                if (boardCells[cellIdx].char != null || temp.containsKey(cellIdx)) {
                    secStart--
                } else {
                    break
                }
            }

            var secEnd = secondaryVarIdx
            while (secEnd < 14) {
                val r = if (scanHorizontal) secondaryConstIdx else secEnd + 1
                val c = if (scanHorizontal) secEnd + 1 else secondaryConstIdx
                val cellIdx = r * 15 + c
                if (boardCells[cellIdx].char != null || temp.containsKey(cellIdx)) {
                    secEnd++
                } else {
                    break
                }
            }

            if (secStart != secEnd) {
                val crosswordCells = mutableListOf<Int>()
                val crosswordBuilder = StringBuilder()
                for (v in secStart..secEnd) {
                    val r = if (scanHorizontal) secondaryConstIdx else v
                    val c = if (scanHorizontal) v else secondaryConstIdx
                    val cellIdx = r * 15 + c
                    crosswordCells.add(cellIdx)
                    val char = temp[cellIdx]?.char ?: boardCells[cellIdx].char ?: ' '
                    crosswordBuilder.append(char)
                }
                results.add(FormedWord(crosswordBuilder.toString(), crosswordCells))
            }
        }

        return results
    }

    private fun calculateScore(
        boardCells: List<BoardCell>,
        temp: Map<Int, TempPlacement>,
        formedWords: List<FormedWord>
    ): Int {
        var total = 0
        formedWords.forEach { formed ->
            var wordScore = 0
            var wordMultiplier = 1
            
            formed.cells.forEach { cellIdx ->
                val tempPlacement = temp[cellIdx]
                val char = tempPlacement?.char ?: boardCells[cellIdx].char ?: ' '
                val isBlankTile = tempPlacement?.isBlankRepresenting != null || boardCells[cellIdx].isBlank
                val baseLetterVal = if (isBlankTile) 0 else (letterScores[char] ?: 0)
                val cell = boardCells[cellIdx]

                // Apply premium bonuses ONLY for newly placed tiles (present in temp)
                if (temp.containsKey(cellIdx) && !cell.isLocked) {
                    when (cell.bonusType) {
                        BonusType.DL -> {
                            wordScore += baseLetterVal * 2
                        }
                        BonusType.TL -> {
                            wordScore += baseLetterVal * 3
                        }
                        BonusType.DW, BonusType.START -> {
                            wordScore += baseLetterVal
                            wordMultiplier *= 2
                        }
                        BonusType.TW -> {
                            wordScore += baseLetterVal
                            wordMultiplier *= 3
                        }
                        else -> {
                            wordScore += baseLetterVal
                        }
                    }
                } else {
                    // Already permanently committed tile, ignore its initial premium on adjacent placements
                    wordScore += baseLetterVal
                }
            }
            total += wordScore * wordMultiplier
        }

        // Bingo bonus: +50 if all 7 rack tiles are played!
        if (temp.size == 7) {
            total += 50
        }

        return total
    }

    /**
     * Executes the AI turn in a background coroutine to keep the UI perfectly responsive.
     */
    private fun executeAiTurn() {
        val boardSnapshot = boardCells.toList()
        val aiRackSnapshot = aiRack.toList()
        val tileBagSnapshot = tileBag.toList()
        val isFirstMoveSnapshot = isFirstMove

        viewModelScope.launch(Dispatchers.Default) {
            // Give a human-like delay
            kotlinx.coroutines.delay(1000)

            val aiMove = findOptimalMoveForAi(
                boardCells = boardSnapshot,
                aiRack = aiRackSnapshot,
                tileBag = tileBagSnapshot,
                isFirstMove = isFirstMoveSnapshot
            )
            
            withContext(Dispatchers.Main) {
                if (aiMove != null) {
                    // Commit optimal AI word
                    aiMove.placements.forEach { (index, placement) ->
                        boardCells[index] = boardCells[index].copy(char = placement.char, isLocked = true, isBlank = placement.isBlankRepresenting != null)
                    }

                    // Remove used tiles from AI rack
                    aiMove.lettersUsedFromRack.forEach { char ->
                        aiRack.remove(char)
                    }

                    aiScore += aiMove.score
                    aiPassCount = 0
                    lastActionMessage = "AI played '${aiMove.word.uppercase()}' for ${aiMove.score} points!"
                    isFirstMove = false
                } else {
                    // AI has no valid moves: Swapping tiles is much better than a passive PASS!
                    if (tileBag.isNotEmpty()) {
                        val swapCount = minOf(3, aiRack.size)
                        val swapped = mutableListOf<Char>()
                        repeat(swapCount) {
                            swapped.add(aiRack.removeAt(random.nextInt(aiRack.size)))
                        }
                        drawTiles(aiRack, swapCount)
                        tileBag.addAll(swapped)
                        tileBag.shuffle()
                        
                        lastActionMessage = "AI couldn't find a word and swapped ${swapCount} tiles."
                    } else {
                        aiPassCount++
                        lastActionMessage = "AI had to pass its turn."
                    }
                }

                // Make sure AI fills its rack back to 7
                drawTiles(aiRack, 7 - aiRack.size)

                // Check end game
                if ((aiRack.isEmpty() && tileBag.isEmpty()) || aiPassCount >= 3) {
                    endGame()
                    return@withContext
                }

                isPlayerTurn = true
                updateUiState()
                saveCurrentGameSession()
            }
        }
    }

    // Class to represent computed optimal AI placement options
    private data class AiOptimalMove(
        val word: String,
        val placements: Map<Int, TempPlacement>,
        val lettersUsedFromRack: List<Char>,
        val score: Int
    )

    private fun findOptimalMoveForAi(
        boardCells: List<BoardCell>,
        aiRack: List<Char>,
        tileBag: List<Char>,
        isFirstMove: Boolean
    ): AiOptimalMove? {
        val possibleMoves = mutableListOf<AiOptimalMove>()
        
        val rackLetters = aiRack.toMutableList()
        val rackCounts = IntArray(27)
        for (c in rackLetters) {
            if (c == ' ') rackCounts[26]++ else rackCounts[c - 'A']++
        }

        val dictUpper = dictionary.map { it.uppercase() }
        val anchorCells = boardCells.filter { it.char != null }

        if (anchorCells.isEmpty()) {
            for (wordUpper in dictUpper) {
                var blanks = rackCounts[26]
                val neededCounts = IntArray(26)
                for (i in 0 until wordUpper.length) {
                    neededCounts[wordUpper[i] - 'A']++
                }
                var canSpell = true
                for (i in 0 until 26) {
                    val diff = neededCounts[i] - rackCounts[i]
                    if (diff > 0) {
                        blanks -= diff
                        if (blanks < 0) { canSpell = false; break; }
                    }
                }
                
                if (canSpell) {
                    val len = wordUpper.length
                    if (len in 2..7) {
                        for (startC in (7 - len + 1)..7) {
                            if (startC >= 0 && startC + len <= 15) {
                                val tempPlacementsMap = mutableMapOf<Int, TempPlacement>()
                                val tempRack = rackCounts.clone()
                                var tempBlanks = rackCounts[26]
                                for (i in 0 until len) {
                                    val cellC = startC + i
                                    val cellIndex = 7 * 15 + cellC
                                    val letter = wordUpper[i]
                                    val isBlankUsed = tempRack[letter - 'A'] <= 0
                                    if (!isBlankUsed) {
                                        tempRack[letter - 'A']--
                                    } else {
                                        tempBlanks--
                                    }
                                    tempPlacementsMap[cellIndex] = TempPlacement(
                                        char = letter,
                                        isBlankRepresenting = if (isBlankUsed) letter else null
                                    )
                                }
                                
                                val formed = collectAllFormedWords(boardCells, tempPlacementsMap, true, 7, startC, startC + len - 1, isFirstMove)
                                if (formed.isNotEmpty() && formed.all { dictionary.contains(it.word.lowercase()) }) {
                                    val score = calculateScore(boardCells, tempPlacementsMap, formed)
                                    val usedFromRack = computeRackLettersUsed(wordUpper, rackLetters)
                                    possibleMoves.add(
                                        AiOptimalMove(
                                            word = wordUpper,
                                            placements = tempPlacementsMap.toMap(),
                                            lettersUsedFromRack = usedFromRack,
                                            score = score
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            for (anchor in anchorCells) {
                val anchorR = anchor.row
                val anchorC = anchor.col
                val anchorChar = anchor.char!!

                for (wordUpper in dictUpper) {
                    var idx = -1
                    while (true) {
                        idx = wordUpper.indexOf(anchorChar, idx + 1)
                        if (idx == -1) break
                        val intersectionIndex = idx
                        
                        val alignments = listOf(true, false)
                        for (isHorizontal in alignments) {
                            val startR = if (isHorizontal) anchorR else anchorR - intersectionIndex
                            val startC = if (isHorizontal) anchorC - intersectionIndex else anchorC
                            val len = wordUpper.length

                            if (startR in 0..14 && startC in 0..14 &&
                                (isHorizontal && startC + len <= 15 || !isHorizontal && startR + len <= 15)
                            ) {
                                var isValidPlacement = true
                                var newTilesCount = 0
                                val neededCounts = IntArray(26)
                                
                                for (i in 0 until len) {
                                    val currentR = if (isHorizontal) startR else startR + i
                                    val currentC = if (isHorizontal) startC + i else startC
                                    val cellIdx = currentR * 15 + currentC
                                    val existingChar = boardCells[cellIdx].char
                                    val wordChar = wordUpper[i]

                                    if (existingChar != null) {
                                        if (existingChar != wordChar) {
                                            isValidPlacement = false
                                            break
                                        }
                                    } else {
                                        newTilesCount++
                                        neededCounts[wordChar - 'A']++
                                    }
                                }

                                if (isValidPlacement && newTilesCount > 0) {
                                    var blanks = rackCounts[26]
                                    var canSpell = true
                                    for (i in 0 until 26) {
                                        val diff = neededCounts[i] - rackCounts[i]
                                        if (diff > 0) {
                                            blanks -= diff
                                            if (blanks < 0) { canSpell = false; break; }
                                        }
                                    }

                                    if (canSpell) {
                                        val tempMap = mutableMapOf<Int, TempPlacement>()
                                        val tileLettersForUsed = StringBuilder()
                                        
                                        var tempBlanks = rackCounts[26]
                                        val tempRack = rackCounts.clone()
                                        
                                        for (i in 0 until len) {
                                            val currentR = if (isHorizontal) startR else startR + i
                                            val currentC = if (isHorizontal) startC + i else startC
                                            val cellIdx = currentR * 15 + currentC
                                            val existingChar = boardCells[cellIdx].char
                                            val wordChar = wordUpper[i]
                                            
                                            if (existingChar == null) {
                                                val isBlankUsed = tempRack[wordChar - 'A'] <= 0
                                                if (!isBlankUsed) {
                                                    tempRack[wordChar - 'A']--
                                                } else {
                                                    tempBlanks--
                                                }
                                                
                                                tileLettersForUsed.append(wordChar)
                                                tempMap[cellIdx] = TempPlacement(
                                                    char = wordChar,
                                                    isBlankRepresenting = if (isBlankUsed) wordChar else null
                                                )
                                            }
                                        }
                                        
                                        val minVar = if (isHorizontal) startC else startR
                                        val maxVar = minVar + len - 1
                                        val constIdx = if (isHorizontal) startR else startC
                                        
                                        val formed = collectAllFormedWords(boardCells, tempMap, isHorizontal, constIdx, minVar, maxVar, isFirstMove)
                                        
                                        if (formed.isNotEmpty() && formed.all { dictionary.contains(it.word.lowercase()) }) {
                                            val score = calculateScore(boardCells, tempMap, formed)
                                            val usedFromRack = computeRackLettersUsed(tileLettersForUsed.toString(), rackLetters)
                                            
                                            possibleMoves.add(
                                                AiOptimalMove(
                                                    word = wordUpper,
                                                    placements = tempMap.toMap(),
                                                    lettersUsedFromRack = usedFromRack,
                                                    score = score
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return possibleMoves.maxByOrNull { it.score }
    }

    private fun computeRackLettersUsed(charsNeeded: String, rack: List<Char>): List<Char> {
        val tempRack = rack.toMutableList()
        val used = mutableListOf<Char>()
        charsNeeded.forEach { char ->
            if (tempRack.contains(char)) {
                tempRack.remove(char)
                used.add(char)
            } else if (tempRack.contains(' ')) {
                tempRack.remove(' ')
                used.add(' ')
            }
        }
        return used
    }

    private fun endGame() {
        val finalWinnerMsg = when {
            playerScore > aiScore -> "Congratulations! You won the match!"
            aiScore > playerScore -> "AI wins the match! Better luck next time."
            else -> "It's a tie match!"
        }

        _uiState.value = _uiState.value.copy(
            isGameOver = true,
            winningMessage = finalWinnerMsg,
            lastMessage = "Game Over! Final scores - Player: $playerScore | AI: $aiScore"
        )

        // Clear active restoring session, save High Score
        viewModelScope.launch {
            repository.clearActiveSession()
            repository.insertHighScore(
                HighScore(
                    playerName = "Player",
                    playerScore = playerScore,
                    aiScore = aiScore
                )
            )
        }
    }

    private fun saveCurrentGameSession() {
        val boardCellsSnapshot = boardCells.toList()
        val playerRackSnapshot = playerRack.toList()
        val aiRackSnapshot = aiRack.toList()
        val tileBagSnapshot = tileBag.toList()
        val pScore = playerScore
        val aScore = aiScore
        val pTurn = isPlayerTurn
        val fMove = isFirstMove
        val actionMessage = lastActionMessage

        viewModelScope.launch(Dispatchers.IO) {
            // Serialize grid state into simple comma-separated string format
            val boardState = boardCellsSnapshot.map { cell -> cell.char ?: '.' }.joinToString(",")
            val boardPlaced = boardCellsSnapshot.map { cell -> 
                if (cell.isLocked) {
                    if (cell.isBlank) '2' else '1'
                } else '0' 
            }.joinToString(",")
            val pRack = playerRackSnapshot.joinToString(",")
            val aRack = aiRackSnapshot.joinToString(",")
            val bag = tileBagSnapshot.joinToString(",")

            val session = GameSession(
                boardStateJson = boardState,
                boardPlacedJson = boardPlaced,
                playerRack = pRack,
                aiRack = aRack,
                playerScore = pScore,
                aiScore = aScore,
                tileBag = bag,
                isPlayerTurn = pTurn,
                isFirstMove = fMove,
                lastActionMessage = actionMessage
            )
            repository.saveSession(session)
        }
    }

    private fun restoreGameSession(session: GameSession) {
        try {
            playerScore = session.playerScore
            aiScore = session.aiScore
            isPlayerTurn = session.isPlayerTurn
            isFirstMove = session.isFirstMove
            lastActionMessage = session.lastActionMessage

            playerRack.clear()
            if (session.playerRack.isNotEmpty()) {
                playerRack.addAll(session.playerRack.split(",").map { it[0] })
            }

            aiRack.clear()
            if (session.aiRack.isNotEmpty()) {
                aiRack.addAll(session.aiRack.split(",").map { it[0] })
            }

            tileBag.clear()
            if (session.tileBag.isNotEmpty()) {
                tileBag.addAll(session.tileBag.split(",").map { it[0] })
            }

            val cellsList = session.boardStateJson.split(",")
            val placementList = session.boardPlacedJson.split(",")
            
            boardCells.forEachIndexed { i, _ ->
                val charChar = cellsList[i][0]
                val charOpt = if (charChar == '.') null else charChar
                val lockedChar = placementList[i][0]
                val isLocked = lockedChar == '1' || lockedChar == '2'
                val isBlank = lockedChar == '2'
                val r = i / 15
                val c = i % 15
                boardCells[i] = BoardCell(r, c, charOpt, isLocked, isBlank, getBonusType(r, c))
            }

            updateUiState()
        } catch (e: Exception) {
            e.printStackTrace()
            // Reset state if load parse fails
            resetEngineState()
            dealInitialTiles()
            updateUiState()
        }
    }

    fun lookupWordInUi(word: String): Boolean {
        return dictionary.contains(word.trim().lowercase())
    }
}
