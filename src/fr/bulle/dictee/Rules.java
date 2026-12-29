package fr.bulle.dictee;

// Pure functions, also tested outside Android.
final class Rules {
    static boolean samsung(String component) {
        if (component == null || !component.contains("/")) return false;
        String p = component.substring(0, component.indexOf('/'));
        return p.equals("com.samsung.android.honeyboard") || p.equals("com.sec.android.inputmethod");
    }

    static boolean allow(String ime, int height, int minHeight, boolean unlocked,
                         boolean enabled, boolean hasMic, int inputType) {
        // Only TYPE_CLASS_TEXT. Reject password, visible password and web password.
        int variant = inputType & 0xff0;
        return samsung(ime) && height >= minHeight && unlocked && enabled && hasMic
                && (inputType & 15) == 1 && variant != 0x80 && variant != 0x90 && variant != 0xe0;
    }

    static String spacing(String text, String before, String after) {
        if (!before.isEmpty() && Character.isLetterOrDigit(before.codePointBefore(before.length())))
            text = " " + text;
        else if (!before.isEmpty() && ".,!?;:…)»".contains(before)) text = " " + text;
        if (!after.isEmpty() && Character.isLetterOrDigit(after.codePointAt(0))) text += " ";
        return text;
    }
}
