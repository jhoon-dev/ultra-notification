package com.isdow.apps.ultranoti;
final class KeywordMatcher {
    private KeywordMatcher() {}
    static boolean matches(String keyword, CharSequence... fields) {
        if (keyword == null || keyword.trim().isEmpty()) return true;
        for (String key : keyword.trim().split("\\s+")) {
            for (CharSequence field : fields) {
                if (field != null && field.toString().contains(key)) return true;
            }
        }
        return false;
    }
}
