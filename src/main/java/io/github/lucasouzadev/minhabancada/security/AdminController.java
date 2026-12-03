package io.github.lucasouzadev.minhabancada.security;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Deixa o painel do front conferir a chave de admin antes de mostrar as telas de edição. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    /** Só chega aqui com a chave certa: o {@link AdminKeyFilter} responde 401 (ou 503) antes. */
    @PostMapping("/check")
    public ResponseEntity<Void> check() {
        return ResponseEntity.noContent().build();
    }
}
