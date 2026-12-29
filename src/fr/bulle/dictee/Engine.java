package fr.bulle.dictee;

import java.nio.charset.StandardCharsets;
import org.json.*;

final class Engine {
    static { System.loadLibrary("bulle"); }
    static native byte[] decode(String model, String vad, short[] samples, int length);

    static String transcript(byte[] bytes) throws JSONException {
        if (bytes == null) throw new IllegalStateException("TinyASR");
        StringBuilder text = new StringBuilder();
        for (String line : new String(bytes, StandardCharsets.UTF_8).split("\n")) {
            if (line.isEmpty()) continue;
            JSONArray words = new JSONArray(line);
            for (int i=0; i<words.length(); i++) {
                JSONObject word = words.getJSONObject(i);
                if (text.length() > 0 && !word.optBoolean("join", false)) text.append(' ');
                text.append(word.getString("text"));
            }
        }
        return text.toString().trim();
    }
}
