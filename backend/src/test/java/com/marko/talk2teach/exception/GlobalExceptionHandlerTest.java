package com.marko.talk2teach.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks the JSON error format of docs/05 section 2 for every kind of exception.
 * Uses a small test controller, so no database and no Spring context are needed.
 */
class GlobalExceptionHandlerTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-12-14T13:02:11Z"), ZoneId.of("Europe/Kyiv"));

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler(FIXED_CLOCK))
                .build();
    }

    @Test
    @DisplayName("ApiException returns its code, HTTP status and message")
    void apiException_returnsCodeStatusAndMessage() throws Exception {
        mockMvc.perform(get("/test/api-exception"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").value("2026-12-14T15:02:11"))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("SLOT_NOT_AVAILABLE"))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Time slot 812 is no longer available"))
                .andExpect(jsonPath("$.path").value("/test/api-exception"))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    @DisplayName("Invalid request body returns VALIDATION_FAILED with a field map")
    void invalidBody_returnsValidationFailedWithFieldErrors() throws Exception {
        mockMvc.perform(post("/test/validated")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    @DisplayName("Broken JSON returns VALIDATION_FAILED")
    void brokenJson_returnsValidationFailed() throws Exception {
        mockMvc.perform(post("/test/validated")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    @DisplayName("Wrong type in the URL returns VALIDATION_FAILED")
    void wrongPathVariableType_returnsValidationFailed() throws Exception {
        mockMvc.perform(get("/test/number/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    @DisplayName("Unsupported HTTP method keeps status 405 and returns BAD_REQUEST")
    void wrongHttpMethod_returns405WithBadRequestCode() throws Exception {
        mockMvc.perform(delete("/test/api-exception"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    @DisplayName("Unknown URL returns NOT_FOUND")
    void unknownUrl_returnsNotFound() throws Exception {
        mockMvc.perform(get("/test/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Optimistic lock conflict on a slot returns SLOT_NOT_AVAILABLE (BR-21)")
    void optimisticLock_returnsSlotNotAvailable() throws Exception {
        mockMvc.perform(get("/test/optimistic-lock"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLOT_NOT_AVAILABLE"));
    }

    @Test
    @DisplayName("Violation of ux_meetings_slot_planned returns SLOT_NOT_AVAILABLE (BR-21)")
    void plannedMeetingIndexViolation_returnsSlotNotAvailable() throws Exception {
        mockMvc.perform(get("/test/slot-index"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLOT_NOT_AVAILABLE"));
    }

    @Test
    @DisplayName("Unexpected exception returns INTERNAL_ERROR without internal details")
    void unexpectedException_returnsInternalErrorWithoutDetails() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Unexpected server error"))
                .andExpect(content().string(not(containsString("secret detail"))));
    }

    // ===== Test controller =====

    record ValidatedRequest(@NotBlank String name) {
    }

    @RestController
    static class TestController {

        @GetMapping("/test/api-exception")
        void apiException() {
            throw new ApiException(ErrorCode.SLOT_NOT_AVAILABLE, "Time slot 812 is no longer available");
        }

        @PostMapping("/test/validated")
        void validated(@Valid @RequestBody ValidatedRequest request) {
        }

        @GetMapping("/test/number/{id}")
        void number(@PathVariable Long id) {
        }

        @GetMapping("/test/optimistic-lock")
        void optimisticLock() {
            throw new ObjectOptimisticLockingFailureException(Object.class, 1L);
        }

        @GetMapping("/test/slot-index")
        void slotIndex() {
            throw new DataIntegrityViolationException("could not execute statement",
                    new SQLException("duplicate key value violates unique constraint \"ux_meetings_slot_planned\""));
        }

        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("secret detail");
        }
    }
}
