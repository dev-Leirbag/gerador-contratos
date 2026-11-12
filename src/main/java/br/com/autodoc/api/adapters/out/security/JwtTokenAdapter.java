package br.com.autodoc.api.adapters.out.security;

import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.ports.out.GeradorTokenPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class JwtTokenAdapter implements GeradorTokenPort {

    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final long expiracaoMinutos;

    public JwtTokenAdapter(JwtEncoder jwtEncoder, Clock clock,
                           @Value("${app.jwt.expiracao-minutos}") long expiracaoMinutos) {
        this.jwtEncoder = jwtEncoder;
        this.clock = clock;
        this.expiracaoMinutos = expiracaoMinutos;
    }

    @Override
    public String gerar(Usuario usuario) {
        Instant agora = Instant.now(clock);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(usuario.getId().toString())
                .claim("tenantId", usuario.getTenantId())
                .claim("perfil", usuario.getPerfil().name())
                .issuedAt(agora)
                .expiresAt(agora.plus(expiracaoMinutos, ChronoUnit.MINUTES))
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
    }
}
