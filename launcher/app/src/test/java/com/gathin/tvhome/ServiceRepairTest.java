package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ServiceRepairTest {
    private static final String OURS = "com.gathin.tvhome/com.gathin.tvhome.TvAccessibilityService";
    private static final String OURS_SHORT = "com.gathin.tvhome/.TvAccessibilityService";
    private static final String OTHER = "com.example.reader/.ReaderService", THIRD = "org.example.keys/org.example.keys.Keys";

    @Test
    public void addsTheServiceToAnEmptyList() {
        assertEquals(OURS, ServiceRepair.with(""));
        assertEquals("", ServiceRepair.without(""));
    }

    @Test
    public void otherAppsServicesStayAsTheyAre() {
        assertEquals(OTHER + ":" + THIRD + ":" + OURS, ServiceRepair.with(OTHER + ":" + THIRD));
        assertEquals(OTHER + ":" + THIRD, ServiceRepair.without(OTHER + ":" + OURS + ":" + THIRD));
    }

    @Test
    public void bothWaysOfWritingOurNameCount() {
        assertEquals("", ServiceRepair.without(OURS_SHORT));
        assertEquals(OTHER + ":" + OURS, ServiceRepair.with(OURS_SHORT + ":" + OTHER));
        assertEquals(OURS, ServiceRepair.with(OURS));
    }

    @Test
    public void theNameIsTheRealOne() {
        assertEquals(TvAccessibilityService.class.getName(), ServiceRepair.SERVICE.split("/")[1]);
    }
}
