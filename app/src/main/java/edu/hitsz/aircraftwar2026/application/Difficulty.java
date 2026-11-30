package edu.hitsz.aircraftwar2026.application;

import edu.hitsz.aircraftwar2026.R;

public enum Difficulty {
    EASY("EASY", "简单模式", R.drawable.bg, "scores_easy"),
    NORMAL("NORMAL", "普通模式", R.drawable.bg2, "scores_normal"),
    HARD("HARD", "困难模式", R.drawable.bg3, "scores_hard");

    private final String code;
    private final String displayName;
    private final int backgroundResId;
    private final String tableKey;

    Difficulty(String code, String displayName, int backgroundResId, String tableKey) {
        this.code = code;
        this.displayName = displayName;
        this.backgroundResId = backgroundResId;
        this.tableKey = tableKey;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getBackgroundResId() {
        return backgroundResId;
    }

    public String getTableKey() {
        return tableKey;
    }

    public static Difficulty fromCode(String code) {
        if (code == null) {
            return EASY;
        }
        for (Difficulty d : values()) {
            if (d.code.equalsIgnoreCase(code.trim())) {
                return d;
            }
        }
        return EASY;
    }
}
