package com.marko.talk2teach.security;

import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Turns a valid JWT into the logged-in {@link CurrentUser}.
 * Loads the user on every request, so a deactivated user is locked out at once (ADR-0006).
 */
@Component
@RequiredArgsConstructor
public class CurrentUserJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        User user = userRepository.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new DisabledException("User is missing or deactivated"));

        CurrentUser currentUser = new CurrentUser(user.getId(), user.getRole(), user.isMustChangePassword());
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
        return UsernamePasswordAuthenticationToken.authenticated(currentUser, null, authorities);
    }
}
