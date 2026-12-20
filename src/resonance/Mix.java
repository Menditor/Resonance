package resonance;

public enum Mix {
    BYPASS(0,0), STEP(1,.75f), BLOCK(.93f,1), AMBIENT(.78f,.75f),
    PLAYER(.57f,.6f), MOB(.17f,.32f), VOICE(.49f,.72f);
    final float send, shade;
    Mix(float send,float shade) { this.send=send; this.shade=shade; }
    public static Mix select(String category, String id) {
        return switch(category) {
            case "hostile", "neutral" -> MOB;
            case "weather", "ambient" -> AMBIENT;
            case "block", "blocks", "player", "players" ->
                id.endsWith(".step") || id.endsWith(".fall") || id.contains("swim")
                    ? STEP : id.startsWith("block.") || category.startsWith("block") ? BLOCK : PLAYER;
            case "record", "records" -> id.startsWith("block.note_block.") ? BLOCK : BYPASS;
            default -> BYPASS;
        };
    }
    public static float material(String id, boolean opaque) {
        if (id.contains("wool") || id.contains("carpet") || id.contains("moss_block")) return .12f;
        if (id.contains("leaves") || id.contains("snow") || id.contains("hay_block")) return .23f;
        if (id.contains("sand") && !id.contains("sandstone") || id.contains("dirt") || id.contains("grass_block")) return .36f;
        if (id.contains("planks") || id.contains("_wood") || id.contains("_log") || id.contains("bamboo") || id.contains("door")) return .55f;
        if (id.contains("glass") || id.contains("iron_block") || id.contains("quartz")) return .91f;
        return opaque ? .84f : 0;
    }
}
