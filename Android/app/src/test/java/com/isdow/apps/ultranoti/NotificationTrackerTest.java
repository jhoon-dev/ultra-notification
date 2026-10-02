package com.isdow.apps.ultranoti;
import org.junit.Test;
import static org.junit.Assert.*;
public class NotificationTrackerTest {
    @Test public void ignoresIdenticalUpdatesButAcceptsChangedContent() {
        NotificationTracker tracker = new NotificationTracker();
        assertTrue(tracker.hasChanged("app|1", "title", "body", null));
        tracker.record("app|1", new StringBuilder("title"), "body", null);
        assertFalse(tracker.hasChanged("app|1", "title", new StringBuilder("body"), null));
        assertTrue(tracker.hasChanged("app|1", "title", "new body", null));
        assertTrue(tracker.hasChanged("app|2", "title", "body", null));
    }
    @Test public void removedNotificationCanAlertAgain() {
        NotificationTracker tracker = new NotificationTracker();
        tracker.record("app|1", "title");
        tracker.remove("app|1");
        assertTrue(tracker.hasChanged("app|1", "title"));
    }
}
