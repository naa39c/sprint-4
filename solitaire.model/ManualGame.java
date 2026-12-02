package solitaire.model;

import java.util.Random;

public class ManualGame extends SolitaireModel {

	public ManualGame(BoardType type, int size) {
		super(type, size);
	}

	// Scrambles the pegs and empty spots randomly and logs the exact snapshot
	public void randomizeBoard() {
		Random rand = new Random();
		for (int r = 0; r < boardSize; r++) {
			for (int c = 0; c < boardSize; c++) {
				if (gameBoard[r][c] != INVALID) {
					gameBoard[r][c] = rand.nextBoolean() ? PEG : EMPTY;
				}
			}
		}
		// Ensure there's an empty hole so the game doesn't always end immediately
		gameBoard[boardSize / 2][boardSize / 2] = EMPTY;

		eventLog.add("RAND:" + serializeBoard());
	}
}
