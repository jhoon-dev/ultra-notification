package com.isdow.apps.ultranoti;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AlarmVolumeTest {
    @Test
    public void convertsSliderLevelToPlayerVolume() {
        assertEquals(0f, AlarmVolume.fraction(0, 10), 0.0001f);
        assertEquals(0.5f, AlarmVolume.fraction(5, 10), 0.0001f);
        assertEquals(1f, AlarmVolume.fraction(10, 10), 0.0001f);
    }

    @Test
    public void clampsInvalidOrOutOfRangeValues() {
        assertEquals(0f, AlarmVolume.fraction(-1, 10), 0.0001f);
        assertEquals(1f, AlarmVolume.fraction(20, 10), 0.0001f);
        assertEquals(0f, AlarmVolume.fraction(5, 0), 0.0001f);
    }
}
