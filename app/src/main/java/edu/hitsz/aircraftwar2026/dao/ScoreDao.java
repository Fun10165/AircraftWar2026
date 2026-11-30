package edu.hitsz.aircraftwar2026.dao;

import edu.hitsz.aircraftwar2026.application.Difficulty;

import java.util.List;

public interface ScoreDao {

    List<ScoreRecord> getAllScores(Difficulty difficulty);

    void addScore(Difficulty difficulty, ScoreRecord scoreRecord);

    void deleteScore(Difficulty difficulty, int sortedIndex);
}
