package br.com.autodoc.api.adapters.in.web;

import br.com.autodoc.api.application.domain.VersaoPdf;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Aceita a versão em minúsculas na URL (?versao=assinado). Sozinho, o Spring só aceitaria ASSINADO.
 * Um valor que não existe continua dando 400.
 */
@Component
public class VersaoPdfConverter implements Converter<String, VersaoPdf> {

    @Override
    public VersaoPdf convert(String versao) {
        return VersaoPdf.valueOf(versao.trim().toUpperCase(Locale.ROOT));
    }
}
