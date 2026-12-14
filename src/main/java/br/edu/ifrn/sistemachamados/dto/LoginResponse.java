package br.edu.ifrn.sistemachamados.dto;

import java.time.Instant;

public record LoginResponse(String token, String tipo, Instant expiraEm) {
}
