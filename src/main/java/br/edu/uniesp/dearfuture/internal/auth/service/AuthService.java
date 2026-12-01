package br.edu.uniesp.dearfuture.internal.auth.service;

import br.edu.uniesp.dearfuture.internal.auth.dto.LoginRequest;
import br.edu.uniesp.dearfuture.internal.auth.dto.RegisterRequest;
import br.edu.uniesp.dearfuture.internal.auth.dto.TokenResponse;
import br.edu.uniesp.dearfuture.internal.auth.dto.UserResponse;
import br.edu.uniesp.dearfuture.internal.auth.entity.User;
import br.edu.uniesp.dearfuture.internal.auth.repository.UserRepository;
import br.edu.uniesp.dearfuture.shared.exception.ApiException;
import br.edu.uniesp.dearfuture.shared.exception.ApiException.Code;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authentication;
    private final TokenService tokens;
    private final Clock clock;

    public AuthService(UserRepository users, PasswordEncoder encoder,
            AuthenticationManager authentication, TokenService tokens, Clock clock) {
        this.users = users;
        this.encoder = encoder;
        this.authentication = authentication;
        this.tokens = tokens;
        this.clock = clock;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (users.existsByEmail(request.email())) {
            throw duplicateEmail();
        }
        User user = new User(UUID.randomUUID(), request.name(), request.email(),
                encoder.encode(request.password()), clock.instant());
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateEmail(exception)) {
                throw duplicateEmail();
            }
            throw exception;
        }
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        try {
            authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                    request.email(), request.password()));
        } catch (AuthenticationException exception) {
            throw new ApiException(Code.INVALID_CREDENTIALS, "E-mail ou senha inválidos.");
        }
        User user = users.findByEmail(request.email()).orElseThrow(() ->
                new ApiException(Code.INVALID_CREDENTIALS, "E-mail ou senha inválidos."));
        return tokens.issue(user.getId());
    }

    @Transactional(readOnly = true)
    public UserResponse me(UUID userId) {
        return users.findById(userId).map(UserResponse::from).orElseThrow(() ->
                new ApiException(Code.UNAUTHENTICATED, "Usuário não encontrado."));
    }

    private boolean isDuplicateEmail(Throwable exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                if (constraintName != null
                        && constraintName.toLowerCase(Locale.ROOT).contains("uk_users_email")) {
                    return true;
                }
            }
            cause = cause.getCause();
        }
        return false;
    }

    private ApiException duplicateEmail() {
        return new ApiException(Code.EMAIL_ALREADY_REGISTERED, "E-mail já cadastrado.");
    }
}
