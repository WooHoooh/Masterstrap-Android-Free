package com.masterstrap.rbx;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Game presets. The upstream snapshot only shipped the menu entries and assets; the
 * flag sets here are independent, documented profiles built from the upstream README
 * (FPS Boost / low-texture guidance) so every preset applies real flags.
 */
public final class GamePresets {

    public static final class Game {
        public final String id;
        public final int nameRes;
        public final int badgeRes;
        public final int descRes;
        public final int thumbnailRes;
        public final Map<String, Object> flags;

        Game(String id, int nameRes, int badgeRes, int descRes, int thumbnailRes,
             Map<String, Object> flags) {
            this.id = id;
            this.nameRes = nameRes;
            this.badgeRes = badgeRes;
            this.descRes = descRes;
            this.thumbnailRes = thumbnailRes;
            this.flags = flags;
        }
    }

    private static final Game ALL_GAME = new Game(
            "allgame",
            R.string.game_allgame_name,
            R.string.game_allgame_badge,
            R.string.game_allgame_desc,
            R.drawable.game_allgame,
            FlagPresets.fpsBoost());

    private static final Game RIVALS = new Game(
            "rivals",
            R.string.game_rivals_name,
            R.string.game_rivals_badge,
            R.string.game_rivals_desc,
            R.drawable.game_rivals,
            rivalsFlags());

    private GamePresets() {
    }

    public static Map<String, Object> rivalsFlags() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(FlagPresets.TEX_ON, FlagPresets.T);
        m.put(FlagPresets.TEX_LEVEL, 1);
        m.put(FlagPresets.SKIP_MIPS, 12);
        m.put(FlagPresets.MIN_MIP_RES, 64);
        m.put(FlagPresets.MSAA, 1);
        m.put(FlagPresets.FRM, 1);
        m.put(FlagPresets.GUI_BLUR, 0);
        return m;
    }

    public static Game[] games() {
        return new Game[]{ALL_GAME, RIVALS};
    }

    public static boolean isActive(FlagStore store, Game game) {
        return FlagPresets.matchesAll(store, game.flags);
    }

    public static void apply(FlagStore store, Game game) {
        FlagPresets.apply(store, game.flags);
    }

    public static void clear(FlagStore store, Game game) {
        FlagPresets.clear(store, game.flags);
    }
}
