package com.marko.talk2teach.support;

import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.UserRepository;
import com.marko.talk2teach.security.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Base class for tests that start the whole application against PostgreSQL in Docker.
 * Docker must be running. Profile "test" is not "dev", so the dev seed is not loaded:
 * every test creates its own data with {@link TestUsers}.
 * All subclasses share one Spring context and one container.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
public abstract class IntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected JwtService jwtService;

    protected User save(User user) {
        return userRepository.saveAndFlush(user);
    }

    /** Value for the Authorization header: "Bearer &lt;token&gt;". */
    protected String bearer(User user) {
        return "Bearer " + jwtService.issue(user).token();
    }
}
