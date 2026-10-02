package com.isdow.apps.ultranoti;
import org.junit.Test;
import static org.junit.Assert.*;
public class KeywordMatcherTest {
    @Test public void missingFieldsDoNotMatchLiteralNull() {
        assertFalse(KeywordMatcher.matches("null", null, null, null));
        assertTrue(KeywordMatcher.matches("null", null, "literal null", null));
    }
    @Test public void handlesStyledTitleAndMultipleKeywords() {
        assertTrue(KeywordMatcher.matches("urgent payment", new StringBuilder("urgent alert"), null));
        assertTrue(KeywordMatcher.matches("urgent\t payment", null, "payment received"));
        assertFalse(KeywordMatcher.matches("urgent", "ordinary", "message"));
    }
    @Test public void emptyFilterAcceptsAnyNotification() {
        assertTrue(KeywordMatcher.matches(null, (CharSequence) null));
        assertTrue(KeywordMatcher.matches("  ", (CharSequence) null));
    }
}
