package tn.bdn.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class OpenApiConfigTest {
    @Test
    void documentsBearerAuthenticationAndApiDetails() {
        var openApi = new OpenApiConfig().bloodDonationOpenApi();

        assertEquals("RéseauDon API", openApi.getInfo().getTitle());
        assertEquals("API for the Tunisian blood donation and emergency coordination network",
                openApi.getInfo().getDescription());
        assertEquals("bearer", openApi.getComponents().getSecuritySchemes()
                .get("bearerAuth").getScheme());
        assertEquals("JWT", openApi.getComponents().getSecuritySchemes()
                .get("bearerAuth").getBearerFormat());
        assertEquals(java.util.List.of(), openApi.getSecurity().get(0).get("bearerAuth"));
    }
}
