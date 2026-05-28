package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.db.HighScore
import com.example.model.BoardCell
import com.example.model.BonusType
import com.example.model.getBonusType
import com.example.model.letterScores
import com.example.viewmodel.ScrabbleUiState
import com.example.viewmodel.ScrabbleViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.R

sealed interface Screen {
    object Home : Screen
    object Game : Screen
    object HighScores : Screen
    object Dictionary : Screen
    object Rules : Screen
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrabbleApp(
    viewModel: ScrabbleViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "SCRABBLE",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        fontFamily = FontFamily.Serif
                    )
                },
                navigationIcon = {
                    if (currentScreen != Screen.Home) {
                        IconButton(
                            onClick = {
                                viewModel.recallAllTempTiles()
                                currentScreen = Screen.Home
                            },
                            modifier = Modifier.testTag("back_to_home_button")
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back to main menu")
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFF1B233A),
                    titleContentColor = Color(0xFFF7C35F),
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = Color(0xFF0F1524) // Cosmic navy background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            when (currentScreen) {
                is Screen.Home -> HomeScreen(
                    onStartGame = { currentScreen = Screen.Game },
                    onNavigateToScores = { currentScreen = Screen.HighScores },
                    onNavigateToDict = { currentScreen = Screen.Dictionary },
                    onNavigateToRules = { currentScreen = Screen.Rules }
                )
                is Screen.Game -> GameScreen(
                    viewModel = viewModel,
                    uiState = uiState,
                    onExit = { currentScreen = Screen.Home }
                )
                is Screen.HighScores -> HighScoresScreen(
                    scores = uiState.topScores,
                    onBack = { currentScreen = Screen.Home }
                )
                is Screen.Dictionary -> DictionaryScreen(
                    viewModel = viewModel,
                    onBack = { currentScreen = Screen.Home }
                )
                is Screen.Rules -> RulesScreen(
                    onBack = { currentScreen = Screen.Home }
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    onStartGame: () -> Unit,
    onNavigateToScores: () -> Unit,
    onNavigateToDict: () -> Unit,
    onNavigateToRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Visual Header Logo
        Image(
            painter = painterResource(id = R.drawable.app_logo),
            contentDescription = "App Logo",
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(16.dp))
                .shadow(8.dp),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Scrabble Word Arena",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            fontFamily = FontFamily.Serif
        )
        Text(
            text = "Intelligent Offline Word Battle",
            fontSize = 14.sp,
            color = Color(0xFF8A99AD),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 48.dp)
        )

        // Menu Actions
        MenuButton(
            text = "Play Match VS AI",
            icon = Icons.Default.PlayArrow,
            color = Color(0xFFE6A93C),
            textColor = Color(0xFF1B233A),
            onClick = onStartGame,
            tag = "start_game_button"
        )

        Spacer(modifier = Modifier.height(14.dp))

        MenuButton(
            text = "Dictionary Search",
            icon = Icons.Default.Search,
            color = Color(0xFF2D3C5C),
            textColor = Color.White,
            onClick = onNavigateToDict,
            tag = "dictionary_button"
        )

        Spacer(modifier = Modifier.height(14.dp))

        MenuButton(
            text = "High Scores Board",
            icon = Icons.Default.Star,
            color = Color(0xFF2D3C5C),
            textColor = Color.White,
            onClick = onNavigateToScores,
            tag = "high_scores_button"
        )

        Spacer(modifier = Modifier.height(14.dp))

        MenuButton(
            text = "Scrabble Rules & Bonuses",
            icon = Icons.Default.Info,
            color = Color(0xFF2D3C5C),
            textColor = Color.White,
            onClick = onNavigateToRules,
            tag = "rules_button"
        )
    }
}

@Composable
fun MenuButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    textColor: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(4.dp, RoundedCornerShape(12.dp))
            .testTag(tag),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = textColor
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun GameScreen(
    viewModel: ScrabbleViewModel,
    uiState: ScrabbleUiState,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedRackIndex by remember { mutableStateOf<Int?>(null) }
    var blankTilePlacementTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var isSwapDialogOpen by remember { mutableStateOf(false) }
    var isQuitConfirmOpen by remember { mutableStateOf(false) }

    // Screen dimensions calculation to auto-fit the board perfectly on vertical layouts
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    // Compute cell width dynamically so that exactly 15 cells span the width beautifully with minor padding
    val cellWidth = maxOf(20.dp, (screenWidth - 24.dp) / 15)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // A. Header Stats Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B233A))
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "You",
                            fontSize = 12.sp,
                            color = Color(0xFF8A99AD),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.playerScore} pts",
                            fontSize = 20.sp,
                            color = Color(0xFFFFF0CA),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "BAG TILES: ${uiState.bagSize}",
                            fontSize = 11.sp,
                            color = Color(0xFFF7C35F),
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (uiState.isPlayerTurn) Color(0xFF2E6F40) else Color(0xFFC75555))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (uiState.isPlayerTurn) "YOUR TURN" else "AI PROCESSING...",
                                fontSize = 10.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "AI Opponent",
                            fontSize = 12.sp,
                            color = Color(0xFF8A99AD),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.aiScore} pts",
                            fontSize = 20.sp,
                            color = Color(0xFFFFF0CA),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                
                // Status Logs Text Box
                Text(
                    text = uiState.lastMessage,
                    fontSize = 12.sp,
                    color = Color(0xFFCFD5DD),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0F1524))
                        .padding(8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // B. Dynamic 15x15 Board Grid
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1E1712)) // Mahogany wood frame color
                .border(3.dp, Color(0xFF2C221C), RoundedCornerShape(12.dp))
                .padding(3.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(15),
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = false
            ) {
                items(225) { index ->
                    val r = index / 15
                    val c = index % 15
                    val cell = uiState.board[index]

                    BoardCellComposable(
                        cell = cell,
                        size = cellWidth,
                        selected = false,
                        onClick = {
                            if (uiState.isPlayerTurn) {
                                val selectedIdx = selectedRackIndex
                                if (selectedIdx != null) {
                                    // User wants to place tile
                                    if (uiState.playerRack[selectedIdx] == ' ') {
                                        blankTilePlacementTarget = Pair(selectedIdx, index)
                                    } else {
                                        viewModel.placeTempTile(selectedIdx, index)
                                        selectedRackIndex = null
                                    }
                                } else if (cell.char != null && !cell.isLocked) {
                                    // User wants to recall tile
                                    viewModel.recallTempTile(index)
                                }
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // C. Tile Rack Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111728))
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "YOUR RACK TILES",
                    fontSize = 10.sp,
                    color = Color(0xFF8A99AD),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.playerRack.forEachIndexed { index, char ->
                        val isSelected = selectedRackIndex == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(42.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isSelected) Color(0xFFFFD066) else Color(
                                        0xFFE4BC84
                                    )
                                )
                                .border(
                                    2.dp,
                                    if (isSelected) Color(0xFFFFF0CA) else Color(0x60000000),
                                    RoundedCornerShape(6.dp)
                                )
                                .shadow(2.dp)
                                .clickable {
                                    if (uiState.isPlayerTurn) {
                                        selectedRackIndex = if (isSelected) null else index
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (char == ' ') " " else char.toString(),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2C1E0A)
                            )
                            // Letter score value text
                            val valScore = letterScores[char] ?: 0
                            Text(
                                text = if (valScore > 0) valScore.toString() else "0",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF2C1E0A),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(bottom = 2.dp, end = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // D. Action Bottom Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left block
            Row {
                IconButton(
                    onClick = { viewModel.recallAllTempTiles() },
                    modifier = Modifier
                        .background(Color(0xFF2D3C5C), RoundedCornerShape(8.dp))
                        .size(44.dp)
                        .testTag("return_tiles_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Recall placed letters", tint = Color.White)
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { isSwapDialogOpen = true },
                    modifier = Modifier
                        .background(Color(0xFF2D3C5C), RoundedCornerShape(8.dp))
                        .size(44.dp)
                        .testTag("swap_tiles_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Swap tiles", tint = Color.White)
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { viewModel.passTurn() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF384357)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("pass_turn_button")
                ) {
                    Text("Pass", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Submit Button
            Button(
                onClick = { viewModel.submitWord() },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE6A93C)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("submit_word_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color(0xFF1B233A))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Submit Word", color = Color(0xFF1B233A), fontWeight = FontWeight.Black)
            }
        }

        // Exit / Quit Button at Bottom
        TextButton(
            onClick = { isQuitConfirmOpen = true },
            modifier = Modifier.testTag("exit_game_button")
        ) {
            Text("Exit to Menu", color = Color(0xFFC75555), fontWeight = FontWeight.SemiBold)
        }
    }

    // E. Game Over Dialog State Handler
    if (uiState.isGameOver) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Game Match Finished!", fontWeight = FontWeight.Black) },
            text = {
                Column {
                    Text(uiState.winningMessage, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Final Scores:", fontWeight = FontWeight.Bold)
                    Text("Player Score: ${uiState.playerScore} pts")
                    Text("AI Opponent Score: ${uiState.aiScore} pts")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.startNewGame(false)
                        onExit()
                    },
                    modifier = Modifier.testTag("alert_quit_confirm_button")
                ) {
                    Text("Return to Menu")
                }
            }
        )
    }

    // F. Swap Tiles Dialog Composable
    if (blankTilePlacementTarget != null) {
        val target = blankTilePlacementTarget!!
        AlertDialog(
            onDismissRequest = { 
                blankTilePlacementTarget = null 
                selectedRackIndex = null
            },
            title = { Text("Pick a Letter", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Choose what letter this blank tile should represent (score is 0):")
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier.fillMaxWidth().height(200.dp)
                    ) {
                        items(26) { index ->
                            val letter = ('A' + index)
                            Box(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFE6A93C))
                                    .border(1.dp, Color(0xFF2C1905), RoundedCornerShape(4.dp))
                                    .clickable {
                                        viewModel.placeTempTile(target.first, target.second, letter)
                                        blankTilePlacementTarget = null
                                        selectedRackIndex = null
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter.toString(),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2C1905)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { 
                    blankTilePlacementTarget = null 
                    selectedRackIndex = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (isSwapDialogOpen) {
        val selectedSwapIndexes = remember { mutableStateListOf<Int>() }
        AlertDialog(
            onDismissRequest = { isSwapDialogOpen = false },
            title = { Text("Swap Letters", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select which tiles you want to return to the bag to draw new ones:")
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        uiState.playerRack.forEachIndexed { index, char ->
                            val isChosen = selectedSwapIndexes.contains(index)
                            Box(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isChosen) Color(0xFFFFD066) else Color(0xFFCCCCCC))
                                    .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                                    .clickable {
                                        if (isChosen) selectedSwapIndexes.remove(index) else selectedSwapIndexes.add(
                                            index
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (char == ' ') "_" else char.toString(),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { isSwapDialogOpen = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSwapDialogOpen = false
                        viewModel.swapSelectedTiles(selectedSwapIndexes.toList())
                    },
                    modifier = Modifier.testTag("confirm_swap_button")
                ) {
                    Text("Swap Selected (${selectedSwapIndexes.size})")
                }
            }
        )
    }

    // G. Exit Confirm Dialog
    if (isQuitConfirmOpen) {
        AlertDialog(
            onDismissRequest = { isQuitConfirmOpen = false },
            title = { Text("Quit Match?") },
            text = { Text("Are you sure you want to end this game? Your progressive state will be auto-saved so you can resume later!") },
            dismissButton = {
                TextButton(onClick = { isQuitConfirmOpen = false }) {
                    Text("No, Stay")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isQuitConfirmOpen = false
                        onExit()
                    },
                    modifier = Modifier.testTag("confirm_exit_button")
                ) {
                    Text("Yes, Save & Quit")
                }
            }
        )
    }
}

@Composable
fun BoardCellComposable(
    cell: BoardCell,
    size: androidx.compose.ui.unit.Dp,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Determine cell colors according to bonus
    val backColor = when (cell.bonusType) {
        BonusType.TW -> Color(0xFFD63434)   // Deep red
        BonusType.DW -> Color(0xFFF79292)   // Soft Pink
        BonusType.TL -> Color(0xFF1B6BD1)   // Royal Blue
        BonusType.DL -> Color(0xFF7CB8EC)   // Light sky-blue
        BonusType.START -> Color(0xFFECAE1D)// Soft Gold center star
        else -> Color(0xFF382F27)           // Normal cell wood grid background
    }

    val textColor = when {
        cell.char != null && cell.isLocked -> Color(0xFF18110A)   // Locked font color
        cell.char != null -> Color(0xFF18110A)                     // Temporary placed font color
        cell.bonusType == BonusType.NONE -> Color(0x30FFFFFF)
        else -> Color.White
    }

    val customTileBackground = when {
        cell.char != null && cell.isLocked -> Color(0xFFE4BC84) // Permanently placed wooden tile
        cell.char != null -> Color(0xFFFFD180)                  // Temporary placed letter (highlight yellow)
        else -> backColor
    }

    Box(
        modifier = modifier
            .size(size)
            .padding(1.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(customTileBackground)
            .shadow(if (cell.char != null) 1.dp else 0.dp)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (cell.char != null) {
            Text(
                text = cell.char.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = textColor,
                textAlign = TextAlign.Center
            )
            // Show tiny value indicator index in bottom end
            val letterVal = if (cell.isBlank) 0 else (letterScores[cell.char] ?: 0)
            if (letterVal > 0) {
                Text(
                    text = letterVal.toString(),
                    fontSize = 5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 0.dp, end = 0.dp)
                )
            }
        } else {
            // Show bonus initials DL, TL, DW, TW, ★
            Text(
                text = cell.bonusType.abbreviation,
                fontSize = 7.sp,
                fontWeight = FontWeight.Black,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun HighScoresScreen(
    scores: List<HighScore>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Top High Scores",
                fontSize = 24.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
            IconButton(onClick = onBack) {
                Icon(Icons.Default.Home, contentDescription = "Home menu", tint = Color(0xFFF7C35F))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (scores.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color(0x30FFFFFF)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No score records available yet. Finish playing a match to establish a leaderboard record!",
                        color = Color(0xFF8A99AD),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(scores) { score ->
                    ScoreCard(score)
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("scores_back_to_menu_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD6A03C))
        ) {
            Text("Back to Main Menu", color = Color(0xFF111728), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ScoreCard(score: HighScore, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B233A))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFECAE1D), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "vs AI Player",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                // Format timestamp
                val sdf = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault())
                val netDate = Date(score.date)
                Text(
                    text = sdf.format(netDate),
                    color = Color(0xFF8A99AD),
                    fontSize = 11.sp
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Player score: ${score.playerScore} pts",
                    color = if (score.playerScore > score.aiScore) Color(0xFF7AD685) else Color(0xFFCFD5DD),
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp
                )
                Text(
                    text = "AI score: ${score.aiScore} pts",
                    color = if (score.aiScore > score.playerScore) Color(0xFFDE7474) else Color(0xFFCFD5DD),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun DictionaryScreen(
    viewModel: ScrabbleViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var lookupResult by remember { mutableStateOf<Boolean?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dictionary Search",
                fontSize = 24.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
            IconButton(onClick = onBack) {
                Icon(Icons.Default.Home, contentDescription = "Home menu", tint = Color(0xFFF7C35F))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Check whether a word is valid in our official tournament Scrabble word bank (10,000+ words).",
            color = Color(0xFF8A99AD),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it.trim()
                lookupResult = null
            },
            label = { Text("Enter Word", color = Color(0xFFFFCC66)) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dict_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                focusedBorderColor = Color(0xFFFFCC66),
                unfocusedBorderColor = Color(0xFF4C5975)
            ),
            singleLine = true,
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = {
                        searchQuery = ""
                        lookupResult = null
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = Color.Gray)
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (searchQuery.isNotEmpty()) {
                    lookupResult = viewModel.lookupWordInUi(searchQuery)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("dict_check_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE6A93C)),
            enabled = searchQuery.isNotEmpty()
        ) {
            Text("Validate Word", color = Color(0xFF111728), fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Result Status box
        AnimatedVisibility(
            visible = lookupResult != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val result = lookupResult ?: false
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (result) Color(0xFF234B2F) else Color(0xFF5C2626)
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        if (result) Icons.Default.Check else Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = if (result) Color(0xFF7AD685) else Color(0xFFDE7474)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (result) "VALID WORD!" else "INVALID WORD!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (result) {
                            "'${searchQuery.uppercase()}' successfully matched in word bank. Playable in match!"
                        } else {
                            "'${searchQuery.uppercase()}' is not playable under Scrabble match rules."
                        },
                        color = Color(0xFFEBEEF2),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("dict_back_to_menu_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF32405C))
        ) {
            Text("Back to Main Menu", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun RulesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Scrabble Guidelines",
                fontSize = 24.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
            IconButton(onClick = onBack) {
                Icon(Icons.Default.Home, contentDescription = "Home menu", tint = Color(0xFFF7C35F))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            item {
                Text(
                    text = "Bonus Score Multipliers Grid",
                    color = Color(0xFFFFD066),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B233A))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        BonusLegendRow("TW (Triple Word)", "Multiplies total score value of the completed word by 3.", Color(0xFFD63434))
                        Spacer(modifier = Modifier.height(8.dp))
                        BonusLegendRow("DW (Double Word)", "Multiplies total score value of the completed word by 2.", Color(0xFFF79292))
                        Spacer(modifier = Modifier.height(8.dp))
                        BonusLegendRow("TL (Triple Letter)", "Multiplies value of the newly placed tile inside it by 3.", Color(0xFF1B6BD1))
                        Spacer(modifier = Modifier.height(8.dp))
                        BonusLegendRow("DL (Double Letter)", "Multiplies value of the newly placed tile inside it by 2.", Color(0xFF7CB8EC))
                        Spacer(modifier = Modifier.height(8.dp))
                        BonusLegendRow("★ Star (Center)", "Starting tile covers (row 8, col 8). Acts as a Double Word multiplier.", Color(0xFFECAE1D))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Core Gameplay Rules",
                    color = Color(0xFFFFD066),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B233A))
                ) {
                    Column(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth()
                    ) {
                        RulePoint("1. First Move Constraint", "The first word played in any game match must align horizontally or vertically, and must cross over the center star (row 8, col 8).")
                        RulePoint("2. Connection Rules", "All subsequent tiles placed on any turn must connect adjacent to at least one committed, locked board tile.")
                        RulePoint("3. Straight Line Alignment", "All tiles temporarily placed during a single turn must align together along a single straight horizontal row or vertical column.")
                        RulePoint("4. Word Verification", "Every single vertical or horizontal word segment created or extended by your moves must correspond to valid words inside our offline dictionary.")
                        RulePoint("5. Bingo Bonus!", "Playing all 7 tile letters from your rack on a single turn issues a massive immediate bonus of +50 points!")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("rules_back_to_menu_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD6A03C))
        ) {
            Text("Back to Main Menu", color = Color(0xFF111728), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BonusLegendRow(label: String, desc: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
            Text(desc, color = Color(0xFF8A99AD), fontSize = 11.sp)
        }
    }
}

@Composable
fun RulePoint(title: String, desc: String) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(title, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
        Text(desc, color = Color(0xFF8A99AD), fontSize = 11.sp)
    }
}

// Helpers for size extensions
fun Modifier.size(size: androidx.compose.ui.unit.Dp) = this.then(Modifier.width(size).height(size))
