package edu.kvgce.campus360.web;

import static org.assertj.core.api.Assertions.assertThat;

import edu.kvgce.campus360.web.client.BackendApiClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class KvgCampusWebApplicationTest {

    @Autowired
    private BackendApiClient apiClient;

    @Test
    void contextLoadsAndClientStartsUnauthenticated() {
        assertThat(apiClient).isNotNull();
        assertThat(apiClient.isAuthenticated()).isFalse();
    }
}
