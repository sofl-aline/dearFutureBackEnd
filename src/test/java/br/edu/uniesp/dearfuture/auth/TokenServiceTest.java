package br.edu.uniesp.dearfuture.auth;

import br.edu.uniesp.dearfuture.internal.auth.dto.TokenResponse;
import br.edu.uniesp.dearfuture.internal.auth.service.TokenService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TokenServiceTest {
    @Test
    void issuesTokenWithExpectedIdentityAndExpiration() {
        JwtEncoder encoder = mock(JwtEncoder.class);
        Instant now = Instant.parse("2030-01-01T12:00:00Z");
        UUID userId = UUID.randomUUID();
        TokenService service = new TokenService(encoder, Clock.fixed(now, ZoneOffset.UTC),
                "dearfuture", "dearfuture-api", 900);
        Jwt encoded = Jwt.withTokenValue("token-fixture")
                .header("alg", "RS256").subject(userId.toString())
                .issuedAt(now).expiresAt(now.plusSeconds(900)).build();
        when(encoder.encode(any(JwtEncoderParameters.class))).thenReturn(encoded);

        TokenResponse response = service.issue(userId);

        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(encoder).encode(captor.capture());
        JwtEncoderParameters parameters = captor.getValue();
        assertThat(parameters.getJwsHeader().getAlgorithm().getName()).isEqualTo("RS256");
        assertThat(parameters.getClaims().getClaimAsString("iss")).isEqualTo("dearfuture");
        assertThat(parameters.getClaims().getSubject()).isEqualTo(userId.toString());
        assertThat(parameters.getClaims().getAudience()).containsExactly("dearfuture-api");
        assertThat(parameters.getClaims().getIssuedAt()).isEqualTo(now);
        assertThat(parameters.getClaims().getExpiresAt()).isEqualTo(now.plusSeconds(900));
        assertThat(response).isEqualTo(new TokenResponse("token-fixture", "Bearer", 900));
    }
}
