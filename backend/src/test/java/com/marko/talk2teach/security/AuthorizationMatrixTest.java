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
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Authorization matrix (docs/08 section 3, docs/09 TC-SEC-01, TC-SEC-02).
 * Today only the URL rules of SecurityConfig exist. Each story that adds or rewrites
 * an endpoint adds its rows here: who may call it and who gets 403.
 */
@Transactional
class AuthorizationMatrixTest extends IntegrationTest {

    /** Every endpoint that needs a token. Ids in paths are dummies: the request is stopped before the controller. */
    private static final List<Endpoint> PROTECTED = List.of(
            new Endpoint(HttpMethod.GET, "/auth/me"),
            new Endpoint(HttpMethod.POST, "/auth/change-password"),
            new Endpoint(HttpMethod.POST, "/admin/teachers"),
            new Endpoint(HttpMethod.POST, "/admin/admins"),
            new Endpoint(HttpMethod.PATCH, "/admin/teachers/1"),
            new Endpoint(HttpMethod.GET, "/admin/users"),
            new Endpoint(HttpMethod.POST, "/admin/users/1/reset-password"),
            new Endpoint(HttpMethod.DELETE, "/admin/users/1"),
            new Endpoint(HttpMethod.POST, "/meetings/1"),
            new Endpoint(HttpMethod.GET, "/meetings/search"),
            new Endpoint(HttpMethod.PATCH, "/meetings/1/cancel"),
            new Endpoint(HttpMethod.GET, "/parent/1"),
            new Endpoint(HttpMethod.GET, "/parent/profile/1"),
            new Endpoint(HttpMethod.GET, "/parent/1/myMeetings"),
            new Endpoint(HttpMethod.PATCH, "/parent/1/update"),
            new Endpoint(HttpMethod.GET, "/teacher"),
            new Endpoint(HttpMethod.GET, "/teacher/1"),
            new Endpoint(HttpMethod.GET, "/teacher/profile/1"),
            new Endpoint(HttpMethod.GET, "/teacher/1/timeslots"),
            new Endpoint(HttpMethod.GET, "/teacher/1/meetings"),
            new Endpoint(HttpMethod.PATCH, "/teacher/1/update"),
            new Endpoint(HttpMethod.POST, "/timeslots/teacher/1"),
            new Endpoint(HttpMethod.GET, "/timeslots"),
            new Endpoint(HttpMethod.GET, "/timeslots/1"),
            new Endpoint(HttpMethod.GET, "/timeslots/1/available-slots"),
            new Endpoint(HttpMethod.DELETE, "/timeslots/1"));

    /** Endpoints anyone may call without a token. */
    private static final List<Endpoint> PUBLIC = List.of(
            new Endpoint(HttpMethod.POST, "/auth/register-parent"),
            new Endpoint(HttpMethod.POST, "/auth/login"));

    /** Endpoint + role that must get 403. */
    static Stream<Arguments> forbidden() {
        return Stream.of(
                Arguments.of(new Endpoint(HttpMethod.POST, "/admin/teachers"), Role.PARENT),
                Arguments.of(new Endpoint(HttpMethod.POST, "/admin/teachers"), Role.TEACHER),
                Arguments.of(new Endpoint(HttpMethod.POST, "/admin/admins"), Role.PARENT),
                Arguments.of(new Endpoint(HttpMethod.POST, "/admin/admins"), Role.TEACHER),
                Arguments.of(new Endpoint(HttpMethod.PATCH, "/admin/teachers/1"), Role.PARENT),
                Arguments.of(new Endpoint(HttpMethod.PATCH, "/admin/teachers/1"), Role.TEACHER),
                Arguments.of(new Endpoint(HttpMethod.GET, "/admin/users"), Role.PARENT),
                Arguments.of(new Endpoint(HttpMethod.POST, "/admin/users/1/reset-password"), Role.PARENT),
                Arguments.of(new Endpoint(HttpMethod.POST, "/admin/users/1/reset-password"), Role.TEACHER),
                Arguments.of(new Endpoint(HttpMethod.GET, "/admin/users"), Role.TEACHER),
                Arguments.of(new Endpoint(HttpMethod.DELETE, "/admin/users/1"), Role.PARENT),
                Arguments.of(new Endpoint(HttpMethod.DELETE, "/admin/users/1"), Role.TEACHER));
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
        mockMvc.perform(request(endpoint.method(), endpoint.path()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("forbidden")
    @DisplayName("TC-SEC-02: endpoint called with a wrong role returns 403")
    void endpoint_withWrongRole_returns403(Endpoint endpoint, Role role) throws Exception {
        User user = save(TestUsers.user(role));

        mockMvc.perform(request(endpoint.method(), endpoint.path())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("publicEndpoints")
    @DisplayName("Public endpoint without token is not rejected by security")
    void publicEndpoint_withoutToken_isNotRejected(Endpoint endpoint) throws Exception {
        int status = mockMvc.perform(request(endpoint.method(), endpoint.path()))
                .andReturn().getResponse().getStatus();

        // The endpoints are built in later stories, so today the answer may be 404 —
        // the point is that security lets the request through.
        assertThat(status).isNotIn(401, 403);
    }

    record Endpoint(HttpMethod method, String path) {
        @Override
        public String toString() {
            return method + " " + path;
        }
    }
}
