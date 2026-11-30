package edu.hitsz.aircraftwar2026.dao;

import edu.hitsz.aircraftwar2026.config.GameConfig;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class ScoreRecord {

    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String playerName;
    private final int score;
    private final LocalDateTime recordTime;

    public ScoreRecord(String playerName, int score, LocalDateTime recordTime) {
        this.playerName = sanitizePlayerName(playerName);
        this.score = score;
        this.recordTime = recordTime;
    }

    public String getPlayerName() {
        return playerName;
    }

    public int getScore() {
        return score;
    }

    public LocalDateTime getRecordTime() {
        return recordTime;
    }

    public String getFormattedRecordTime() {
        return recordTime.format(TIME_FORMATTER);
    }

    String toStorageLine() {
        return playerName + "\t" + score + "\t" + getFormattedRecordTime();
    }

    static ScoreRecord fromStorageLine(String line) {
        String[] parts = line.split("\t", -1);
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid score record: " + line);
        }
        try {
            return new ScoreRecord(parts[0], Integer.parseInt(parts[1]), LocalDateTime.parse(parts[2], TIME_FORMATTER));
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid score record: " + line, e);
        }
    }

    private static String sanitizePlayerName(String playerName) {
        if (playerName == null || playerName.trim().isEmpty()) {
            return GameConfig.DEFAULT_PLAYER_NAME;
        }
        StringBuilder sanitized = new StringBuilder();
        for (int i = 0; i < playerName.length() && sanitized.length() < GameConfig.MAX_PLAYER_NAME_LENGTH; i++) {
            char ch = playerName.charAt(i);
            if (ch == '\t' || ch == '\r' || ch == '\n' || Character.isISOControl(ch)) {
                sanitized.append(' ');
            } else {
                sanitized.append(ch);
            }
        }
        String result = sanitized.toString().trim();
        if (result.isEmpty()) {
            return GameConfig.DEFAULT_PLAYER_NAME;
        }
        return result;
    }
}
