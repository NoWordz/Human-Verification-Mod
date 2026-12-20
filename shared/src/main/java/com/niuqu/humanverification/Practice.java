package com.niuqu.humanverification;

import java.util.ArrayList;
import java.util.List;

/** Practice choices share the original challenge ID and progress. */
record Practice(int kind, Puzzle.Theme theme, String label) {
    static List<Practice> entries(int brand) {
        var entries = new ArrayList<Practice>();
        for (int k = 0; k < Challenge.COUNT; k++) {
            if (TrustBook.brand(k) != brand) continue;
            switch (k) {
                case 15 -> {
                    entries.add(new Practice(k, Puzzle.Theme.CAVE, "practiceCave"));
                    entries.add(new Practice(k, Puzzle.Theme.CLASSIC, "practiceEven"));
                }
                case 27 -> {
                    entries.add(new Practice(k, Puzzle.Theme.COPPER, "practiceCopper"));
                    entries.add(new Practice(k, Puzzle.Theme.CLASSIC, "practiceMoon"));
                }
                case 35 -> {
                    entries.add(new Practice(k, Puzzle.Theme.CLASSIC, "service35"));
                    entries.add(new Practice(k, Puzzle.Theme.WATERLOGGED, "wetCopper"));
                    entries.add(new Practice(k, Puzzle.Theme.VERTICAL, "creativity"));
                }
                default -> entries.add(new Practice(k, Puzzle.Theme.CLASSIC, "service" + k));
            }
        }
        return List.copyOf(entries);
    }
}
