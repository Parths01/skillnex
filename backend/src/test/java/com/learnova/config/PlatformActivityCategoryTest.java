package com.learnova.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlatformActivityCategoryTest {
    @Test void mapsNewLearningMutationsWithoutRecordingIdentifiersOrContent() {
        assertEquals("Material publications", PlatformActivityFilter.category("PUT", "/api/material-publications/teacher/123"));
        assertEquals("Assignments", PlatformActivityFilter.category("POST", "/api/assignments/456/submit"));
        assertEquals("Class announcements", PlatformActivityFilter.category("PUT", "/api/class-announcements/789/withdraw"));
        assertEquals("Teaching plans", PlatformActivityFilter.category("DELETE", "/api/teacher/plans/321"));
        assertNull(PlatformActivityFilter.category("GET", "/api/assignments/456/submissions"));
        assertNull(PlatformActivityFilter.category("POST", "/api/private-resource"));
    }
}
