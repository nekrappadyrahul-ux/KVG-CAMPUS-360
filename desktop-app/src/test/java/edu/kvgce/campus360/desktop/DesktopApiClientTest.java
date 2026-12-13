package edu.kvgce.campus360.desktop;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DesktopApiClientTest {

    @Test
    void startsUnauthenticatedAndRejectsProtectedCallsWithoutToken() {
        DesktopApiClient client = new DesktopApiClient("http://localhost:8080");
        assertFalse(client.isAuthenticated());
        assertNull(client.getUsername());
        assertThrows(IllegalStateException.class, client::getDashboardSummary);
    }
}
