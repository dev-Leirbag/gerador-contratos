package br.com.autodoc.api.adapters.out.security;

import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.domain.Usuario;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtTokenAdapterTest {

    SecretKey chave = new SecretKeySpec(
            "segredo-apenas-para-testes-com-mais-de-32-caracteres".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

    // "Agora" congelado (sem os milissegundos, que o JWT não guarda)
    Instant agora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    Clock clock = Clock.fixed(agora, ZoneOffset.UTC);

    JwtTokenAdapter adapter = new JwtTokenAdapter(new NimbusJwtEncoder(new ImmutableSecret<>(chave)), clock, 60);

    @Test
    void oTokenCarregaQuemEDeQualEmpresaEQualOPerfil() {
        Usuario usuario = new Usuario(15L, "Ana", "ana@teste.com", "hash", Perfil.ADMIN, 3L);

        String token = adapter.gerar(usuario);

        // decodifica com a mesma chave: se a assinatura não bater, o decode lança exceção
        Jwt jwt = NimbusJwtDecoder.withSecretKey(chave).build().decode(token);
        assertEquals("15", jwt.getSubject());
        assertEquals(3L, ((Number) jwt.getClaim("tenantId")).longValue());
        assertEquals("ADMIN", jwt.getClaimAsString("perfil"));
        assertEquals(agora, jwt.getIssuedAt());
        assertEquals(agora.plus(Duration.ofMinutes(60)), jwt.getExpiresAt());
    }
}
