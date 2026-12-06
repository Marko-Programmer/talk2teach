package com.marko.talk2teach.security;

import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.support.IntegrationTest;
import com.marko.talk2teach.support.TestUsers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Authorization matrix (docs/08 section 3, docs/09 TC-SEC-01, TC-SEC-02).
 * Roles come from SecurityConfig (/admin/**) and @PreAuthorize on the controllers.
 * Each story that adds or rewrites an endpoint adds its rows here: who may call it and who gets 403.
 */
@Transactional
class AuthorizationMatrixTest extends IntegrationTest {

    private static final Endpoint PARENTS_ME = new Endpoint(HttpMethod.GET, "/parents/me");
    private static final Endpoint PARENTS_ME_UPDATE = new Endpoint(HttpMethod.PATCH, "/parents/me");
    private static final Endpoint PARENTS_ME_MEETINGS = new Endpoint(HttpMethod.GET, "/parents/me/meetings");
    private static final Endpoint TEACHERS = new Endpoint(HttpMethod.GET, "/teachers");
    private static final Endpoint TEACHER_BY_ID = new Endpoint(HttpMethod.GET, "/teachers/1");
    private static final Endpoint AVAILABLE_SLOTS = new Endpoint(HttpMethod.GET, "/teachers/1/available-slots");
    private static final Endpoint TEACHERS_ME = new Endpoint(HttpMethod.GET, "/teachers/me");
    private static final Endpoint TEACHERS_ME_UPDATE = new Endpoint(HttpMethod.PATCH, "/teachers/me");
    private static final Endpoint TEACHERS_ME_MEETINGS = new Endpoint(HttpMethod.GET, "/teachers/me/meetings");
    private static final Endpoint TEACHERS_ME_SLOTS = new Endpoint(HttpMethod.GET, "/teachers/me/slots");
    private static final Endpoint TEACHERS_ME_SLOT_CREATE = new Endpoint(HttpMethod.POST, "/teachers/me/slots");
    private static final Endpoint TEACHERS_ME_SLOT_DELETE = new Endpoint(HttpMethod.DELETE, "/teachers/me/slots/1");
    /** Role checks run after the body is read, so this one needs a valid body to reach 403. */
    private static final Endpoint MEETING_CREATE =
            new Endpoint(HttpMethod.POST, "/meetings", "{\"timeSlotId\": 1, \"childId\": 1}");
    private static final Endpoint MEETING_CANCEL = new Endpoint(HttpMethod.POST, "/meetings/1/cancel");
    private static final Endpoint ADMIN_TEACHER_CREATE = new Endpoint(HttpMethod.POST, "/admin/teachers");
    private static final Endpoint ADMIN_ADMIN_CREATE = new Endpoint(HttpMethod.POST, "/admin/admins");
    private static final Endpoint ADMIN_TEACHER_UPDATE = new Endpoint(HttpMethod.PATCH, "/admin/teachers/1");
    private static final Endpoint ADMIN_USERS = new Endpoint(HttpMethod.GET, "/admin/users");
    private static final Endpoint ADMIN_RESET_PASSWORD = new Endpoint(HttpMethod.POST, "/admin/users/1/reset-password");
    private static final Endpoint ADMIN_USER_DELETE = new Endpoint(HttpMethod.DELETE, "/admin/users/1");
    private static final Endpoint ADMIN_MEETINGS = new Endpoint(HttpMethod.GET, "/admin/meetings");

    /** Every endpoint that needs a token. Ids in paths are dummies: the request is stopped before the controller. */
    private static final List<Endpoint> PROTECTED = List.of(
            new Endpoint(HttpMethod.GET, "/auth/me"),
            new Endpoint(HttpMethod.POST, "/auth/change-password"),
            PARENTS_ME, PARENTS_ME_UPDATE, PARENTS_ME_MEETINGS,
            TEACHERS, TEACHER_BY_ID, AVAILABLE_SLOTS,
            TEACHERS_ME, TEACHERS_ME_UPDATE, TEACHERS_ME_MEETINGS,
            TEACHERS_ME_SLOTS, TEACHERS_ME_SLOT_CREATE, TEACHERS_ME_SLOT_DELETE,
            MEETING_CREATE, MEETING_CANCEL,
            ADMIN_TEACHER_CREATE, ADMIN_ADMIN_CREATE, ADMIN_TEACHER_UPDATE, ADMIN_USERS,
            ADMIN_RESET_PASSWORD, ADMIN_USER_DELETE, ADMIN_MEETINGS);

    /** Endpoints anyone may call without a token. */
    private static final List<Endpoint> PUBLIC = List.of(
            new Endpoint(HttpMethod.POST, "/auth/register-parent"),
            new Endpoint(HttpMethod.POST, "/auth/login"));

    /** Endpoint + role that must get 403 (docs/08 section 3). Cancel is open to all roles: ownership gives 404. */
    static Stream<Arguments> forbidden() {
        return Stream.of(
                denied(PARENTS_ME, Role.TEACHER, Role.ADMIN),
                denied(PARENTS_ME_UPDATE, Role.TEACHER, Role.ADMIN),
                denied(PARENTS_ME_MEETINGS, Role.TEACHER, Role.ADMIN),
                denied(TEACHERS, Role.TEACHER),
                denied(TEACHER_BY_ID, Role.TEACHER),
                denied(AVAILABLE_SLOTS, Role.TEACHER, Role.ADMIN),
                denied(TEACHERS_ME, Role.PARENT, Role.ADMIN),
                denied(TEACHERS_ME_UPDATE, Role.PARENT, Role.ADMIN),
                denied(TEACHERS_ME_MEETINGS, Role.PARENT, Role.ADMIN),
                denied(TEACHERS_ME_SLOTS, Role.PARENT, Role.ADMIN),
                denied(TEACHERS_ME_SLOT_CREATE, Role.PARENT, Role.ADMIN),
                denied(TEACHERS_ME_SLOT_DELETE, Role.PARENT, Role.ADMIN),
                denied(MEETING_CREATE, Role.TEACHER, Role.ADMIN),
                denied(ADMIN_TEACHER_CREATE, Role.PARENT, Role.TEACHER),
                denied(ADMIN_ADMIN_CREATE, Role.PARENT, Role.TEACHER),
                denied(ADMIN_TEACHER_UPDATE, Role.PARENT, Role.TEACHER),
                denied(ADMIN_USERS, Role.PARENT, Role.TEACHER),
                denied(ADMIN_RESET_PASSWORD, Role.PARENT, Role.TEACHER),
                denied(ADMIN_USER_DELETE, Role.PARENT, Role.TEACHER),
                denied(ADMIN_MEETINGS, Role.PARENT, Role.TEACHER)
        ).flatMap(rows -> rows);
    }

    private static Stream<Arguments> denied(Endpoint endpoint, Role... roles) {
        return Stream.of(roles).map(role -> Arguments.of(endpoint, role));
    }

    static Stream<Endpoint> protectedEndpoints() {
        return PROTECTED.stream();
    }

    static Stream<Endpoint> publicEndpoints() {
        return PUBLIC.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("protectedEndpoints")
    @DisplayName("TC-SEC-01: protected endpoint without token returns 401")
    void protectedEndpoint_withoutToken_returns401(Endpoint endpoint) throws Exception {
        mockMvc.perform(call(endpoint))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("forbidden")
    @DisplayName("TC-SEC-02: endpoint called with a wrong role returns 403")
    void endpoint_withWrongRole_returns403(Endpoint endpoint, Role role) throws Exception {
        User user = save(TestUsers.user(role));

        mockMvc.perform(call(endpoint).header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("publicEndpoints")
    @DisplayName("Public endpoint without token is not rejected by security")
    void publicEndpoint_withoutToken_isNotRejected(Endpoint endpoint) throws Exception {
        int status = mockMvc.perform(call(endpoint))
                .andReturn().getResponse().getStatus();

        // The body is empty, so 400 is fine —
        // the point is that security lets the request through.
        assertThat(status).isNotIn(401, 403);
    }

    private static MockHttpServletRequestBuilder call(Endpoint endpoint) {
        return request(endpoint.method(), endpoint.path())
                .contentType(MediaType.APPLICATION_JSON)
                .content(endpoint.body());
    }

    record Endpoint(HttpMethod method, String path, String body) {
        Endpoint(HttpMethod method, String path) {
            this(method, path, "{}");
        }

        @Override
        public String toString() {
            return method + " " + path;
        }
    }
}
