package br.com.autodoc.api.infra.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * TEMPORÁRIO: libera todas as rotas, só no profile dev.
 * Será apagado na task de JWT, quando a segurança de verdade entrar.
 */
@Configuration
@Profile("dev")
public class SegurancaTemporariaConfig {

    @Bean
    SecurityFilterChain liberarTudo(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(autorizacao -> autorizacao.anyRequest().permitAll())
                .build();
    }
}
