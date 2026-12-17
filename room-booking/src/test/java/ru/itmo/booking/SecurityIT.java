package ru.itmo.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Проверки разграничения доступа. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIT {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private ResultActions post_(String url, String token, Object body) throws Exception {
        var request = post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(request);
    }

    private String login(String email, String password) throws Exception {
        String body = post_("/api/auth/login", null, Map.of("email", email, "password", password))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    private String newUser() throws Exception {
        String email = UUID.randomUUID() + "@test.local";
        post_("/api/auth/register", null, Map.of("email", email, "password", "user-password-123"))
                .andExpect(status().isCreated());
        return login(email, "user-password-123");
    }

    private long newRoom() throws Exception {
        String body = post_("/api/rooms", login("admin@test.local", "admin-password-123"),
                Map.of("name", UUID.randomUUID().toString(), "capacity", 4))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private long book(String token) throws Exception {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        String body = post_("/api/bookings", token, Map.of("roomId", newRoom(),
                "startTime", start.toString(), "endTime", start.plus(1, ChronoUnit.HOURS).toString()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    @Test
    void anonymousIsRejected() throws Exception {
        mvc.perform(get("/api/rooms")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/bookings/1/cancel")).andExpect(status().isUnauthorized());
    }

    @Test
    void forgedTokenIsRejected() throws Exception {
        String token = newUser();
        String[] parts = token.split("\\.");
        String unsigned = "eyJhbGciOiJub25lIn0." + parts[1] + ".";
        mvc.perform(get("/api/rooms").header("Authorization", bearer(unsigned))).andExpect(status().isUnauthorized());
        String tampered = parts[0] + "." + parts[1] + "." + new StringBuilder(parts[2]).reverse();
        mvc.perform(get("/api/rooms").header("Authorization", bearer(tampered))).andExpect(status().isUnauthorized());
    }

    @Test
    void userCannotManageRooms() throws Exception {
        String user = newUser();
        post_("/api/rooms", user, Map.of("name", "x", "capacity", 1)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/rooms/1").header("Authorization", bearer(user))).andExpect(status().isForbidden());
    }

    @Test
    void userCannotReadOrCancelForeignBooking() throws Exception {
        String owner = newUser();
        String attacker = newUser();
        long id = book(owner);
        mvc.perform(get("/api/bookings/" + id).header("Authorization", bearer(attacker)))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/bookings/" + id + "/cancel").header("Authorization", bearer(attacker)))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/bookings/" + id + "/cancel").header("Authorization", bearer(owner)))
                .andExpect(status().isOk());
    }

    @Test
    void searchNeverLeaksForeignBookings() throws Exception {
        String owner = newUser();
        book(owner);
        mvc.perform(get("/api/bookings").param("ownerEmail", "admin@test.local")
                        .header("Authorization", bearer(newUser())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void adminCanCancelAnyBooking() throws Exception {
        long id = book(newUser());
        mvc.perform(patch("/api/bookings/" + id + "/cancel")
                        .header("Authorization", bearer(login("admin@test.local", "admin-password-123"))))
                .andExpect(status().isOk());
    }

    @Test
    void passwordGuessingIsThrottled() throws Exception {
        var wrong = Map.of("email", "victim@test.local", "password", "wrong-password-1");
        for (int i = 0; i < 5; i++) {
            post_("/api/auth/login", null, wrong).andExpect(status().isUnauthorized());
        }
        post_("/api/auth/login", null, wrong).andExpect(status().isTooManyRequests());
    }
}
