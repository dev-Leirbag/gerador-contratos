package br.com.autodoc.api.application.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class HashTest {

    @Test
    void calculaOSha256Conhecido() {
        // o valor publicado para "abc" (dá para conferir com: printf abc | sha256sum)
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Hash.sha256("abc".getBytes()));
    }

    @Test
    void umaLetraDiferenteMudaOHash() {
        assertNotEquals(Hash.sha256("abc".getBytes()), Hash.sha256("abd".getBytes()));
    }
}
