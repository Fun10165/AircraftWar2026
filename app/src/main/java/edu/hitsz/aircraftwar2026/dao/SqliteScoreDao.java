package edu.hitsz.aircraftwar2026.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import edu.hitsz.aircraftwar2026.application.Difficulty;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * SQLite implementation of ScoreDao, reusing the exact ScoreDao interface from desktop AircraftWar.
 */
public class SqliteScoreDao implements ScoreDao {

    private final RankDbHelper dbHelper;

    public SqliteScoreDao(Context context) {
        this.dbHelper = new RankDbHelper(context.getApplicationContext());
    }

    @Override
    public List<ScoreRecord> getAllScores(Difficulty difficulty) {
        Difficulty safeDiff = difficulty != null ? difficulty : Difficulty.EASY;
        List<ScoreRecord> results = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                RankDbHelper.TABLE_RANK,
                new String[]{RankDbHelper.COL_NAME, RankDbHelper.COL_SCORE, RankDbHelper.COL_TIME},
                RankDbHelper.COL_DIFFICULTY + "=?",
                new String[]{safeDiff.getCode()},
                null, null,
                RankDbHelper.COL_SCORE + " DESC, " + RankDbHelper.COL_ID + " ASC")) {
            while (cursor.moveToNext()) {
                String name = cursor.getString(0);
                int score = cursor.getInt(1);
                String timeStr = cursor.getString(2);
                LocalDateTime dt;
                try {
                    dt = LocalDateTime.parse(timeStr, ScoreRecord.TIME_FORMATTER);
                } catch (Exception e) {
                    dt = LocalDateTime.now();
                }
                results.add(new ScoreRecord(name, score, dt));
            }
        }
        return results;
    }

    @Override
    public void addScore(Difficulty difficulty, ScoreRecord scoreRecord) {
        if (scoreRecord == null) {
            return;
        }
        Difficulty safeDiff = difficulty != null ? difficulty : Difficulty.EASY;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(RankDbHelper.COL_DIFFICULTY, safeDiff.getCode());
        values.put(RankDbHelper.COL_NAME, scoreRecord.getPlayerName());
        values.put(RankDbHelper.COL_SCORE, scoreRecord.getScore());
        values.put(RankDbHelper.COL_TIME, scoreRecord.getFormattedRecordTime());
        db.insert(RankDbHelper.TABLE_RANK, null, values);
    }

    @Override
    public void deleteScore(Difficulty difficulty, int sortedIndex) {
        if (sortedIndex < 0) {
            return;
        }
        Difficulty safeDiff = difficulty != null ? difficulty : Difficulty.EASY;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long targetId = -1L;
        try (Cursor cursor = db.query(
                RankDbHelper.TABLE_RANK,
                new String[]{RankDbHelper.COL_ID},
                RankDbHelper.COL_DIFFICULTY + "=?",
                new String[]{safeDiff.getCode()},
                null, null,
                RankDbHelper.COL_SCORE + " DESC, " + RankDbHelper.COL_ID + " ASC")) {
            if (cursor.moveToPosition(sortedIndex)) {
                targetId = cursor.getLong(0);
            }
        }
        if (targetId >= 0) {
            db.delete(RankDbHelper.TABLE_RANK, RankDbHelper.COL_ID + "=?", new String[]{String.valueOf(targetId)});
        }
    }

    public int getBestScore(Difficulty difficulty) {
        List<ScoreRecord> list = getAllScores(difficulty);
        return list.isEmpty() ? 0 : list.get(0).getScore();
    }
}
