package solitaire.controller;

import java.io.File;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import javax.swing.Timer;
import solitaire.model.AutomatedGame;
import solitaire.model.ManualGame;
import solitaire.model.SolitaireModel;
import solitaire.view.SolitaireView;

public class SolitaireController {

	public static final String DEFAULT_RECORD_FILE = "recorded_game.txt";

	private SolitaireModel model;
	private final SolitaireView view;
	private int selectedRow = -1;
	private int selectedCol = -1;
	private Timer autoPlayTimer;
	private Timer replayTimer;
	private boolean isReplaying = false;

	public SolitaireController(SolitaireModel model, SolitaireView view) {
		this.model = model;
		this.view = view;
		this.view.setController(this);
	}

	public void handleBoardClick(int row, int col) {
		if (model instanceof AutomatedGame || isReplaying) {
			return;
		}

		if (model.getCell(row, col) == SolitaireModel.INVALID) {
			return;
		}

		if (selectedRow == -1 && selectedCol == -1) {
			if (model.getCell(row, col) == SolitaireModel.PEG) {
				selectedRow = row;
				selectedCol = col;
			}
		} else {
			if (model.makeMove(selectedRow, selectedCol, row, col)) {
				saveRecordingIfEnabled();
				if (model.isGameOver()) {
					view.gameOverMessage();
				}
			}
			selectedRow = -1;
			selectedCol = -1;
		}
		view.refreshBoard();
	}

	public void startNewGame(SolitaireModel.BoardType type, int size) {
		stopTimers();
		isReplaying = false;
		model = new ManualGame(type, size);
		view.setModel(model);
		selectedRow = -1;
		selectedCol = -1;
		saveRecordingIfEnabled();
		view.refreshBoard();
	}

	public void triggerRandomize() {
		if (isReplaying) {
			return;
		}
		if (model instanceof ManualGame) {
			((ManualGame) model).randomizeBoard();
			saveRecordingIfEnabled();
			view.refreshBoard();
			if (model.isGameOver()) {
				view.gameOverMessage();
			}
		}
	}

	public void triggerAutoplay() {
		if (isReplaying) {
			return;
		}
		if (model instanceof ManualGame) {
			model = new AutomatedGame(model);
			view.setModel(model);
		}

		saveRecordingIfEnabled();

		autoPlayTimer = new Timer(400, event -> {
			boolean moved = ((AutomatedGame) model).makeAutomatedMove();
			saveRecordingIfEnabled();
			view.refreshBoard();

			if (!moved || model.isGameOver()) {
				stopTimers();
				view.gameOverMessage();
			}
		});
		autoPlayTimer.start();
	}

	public void onRecordToggleChanged() {
		saveRecordingIfEnabled();
	}

	private void saveRecordingIfEnabled() {
		if (view.isRecordingEnabled() && !isReplaying) {
			writeRecordingToFile(new File(DEFAULT_RECORD_FILE));
		}
	}

	public void writeRecordingToFile(File file) {
		try (PrintWriter writer = new PrintWriter(file)) {
			writer.println("TYPE:" + model.getCurrentType().name());
			writer.println("SIZE:" + model.getBoardSize());
			for (String entry : model.getEventLog()) {
				writer.println(entry);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public void replayFromFile(File file) {
		stopTimers();
		List<String> recordedEvents = new ArrayList<>();
		SolitaireModel.BoardType loadedType = SolitaireModel.BoardType.ENGLISH;
		int loadedSize = 7;

		try (Scanner scanner = new Scanner(file)) {
			while (scanner.hasNextLine()) {
				String line = scanner.nextLine().trim();
				if (line.startsWith("TYPE:")) {
					loadedType = SolitaireModel.BoardType.valueOf(line.substring(5).trim());
				} else if (line.startsWith("SIZE:")) {
					loadedSize = Integer.parseInt(line.substring(5).trim());
				} else if (line.startsWith("MOVE:") || line.startsWith("RAND:")) {
					recordedEvents.add(line);
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			return;
		}

		isReplaying = true;
		model = new ManualGame(loadedType, loadedSize);
		view.setModel(model);
		view.refreshBoard();

		if (recordedEvents.isEmpty()) {
			isReplaying = false;
			view.replayFinishedMessage();
			return;
		}

		final int[] stepIndex = { 0 };
		replayTimer = new Timer(450, event -> {
			if (stepIndex[0] < recordedEvents.size()) {
				String action = recordedEvents.get(stepIndex[0]++);
				if (action.startsWith("MOVE:")) {
					String[] coords = action.substring(5).split(",");
					model.makeMove(Integer.parseInt(coords[0]), Integer.parseInt(coords[1]),
							Integer.parseInt(coords[2]), Integer.parseInt(coords[3]));
				} else if (action.startsWith("RAND:")) {
					model.applySerializedBoard(action.substring(5));
				}
				view.refreshBoard();
			} else {
				stopTimers();
				isReplaying = false;
				view.replayFinishedMessage();
			}
		});
		replayTimer.start();
	}

	private void stopTimers() {
		if (autoPlayTimer != null && autoPlayTimer.isRunning()) {
			autoPlayTimer.stop();
		}
		if (replayTimer != null && replayTimer.isRunning()) {
			replayTimer.stop();
		}
	}
}
