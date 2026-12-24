package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.adapters.in.web.security.TenantNoLogFilter;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;

@Configuration
@EnableMethodSecurity   // permite usar @PreAuthorize("hasRole('ADMIN')") nos controllers
public class SegurancaConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, TenantAtualPort tenantAtualPort) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())                                     // API com token, sem cookies
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(STATELESS)) // sem sessão no servidor
                .authorizeHttpRequests(autorizacao -> autorizacao
                        .requestMatchers(POST, "/auth/login").permitAll()
                        .requestMatchers(GET, "/actuator/health/**").permitAll()   // quem chama é o servidor, sem token
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(servidor -> servidor.jwt(jwt -> jwt.jwtAuthenticationConverter(perfilComoRole())))
                // depois do filtro que lê o token: põe o tenant em todas as linhas de log ([tenant=3])
                .addFilterAfter(new TenantNoLogFilter(tenantAtualPort), BearerTokenAuthenticationFilter.class)
                .build();
    }

    // Quem tem um perfil também tem os de baixo: o SUPER_ADMIN passa no hasRole('ADMIN'), e o ADMIN no de OPERADOR
    @Bean
    static RoleHierarchy hierarquiaDePerfis() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role("SUPER_ADMIN").implies("ADMIN")
                .role("ADMIN").implies("OPERADOR")
                .build();
    }

    @Bean
    SecretKey chaveJwt(@Value("${app.jwt.segredo}") String segredo) {
        return new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey chaveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chaveJwt));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey chaveJwt) {
        return NimbusJwtDecoder.withSecretKey(chaveJwt).build();
    }

    // Transforma a claim "perfil": "ADMIN" em ROLE_ADMIN, que é o que o hasRole('ADMIN') procura
    private JwtAuthenticationConverter perfilComoRole() {
        JwtGrantedAuthoritiesConverter conversor = new JwtGrantedAuthoritiesConverter();
        conversor.setAuthoritiesClaimName("perfil");
        conversor.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(conversor);
        return jwtAuthenticationConverter;
    }
}
