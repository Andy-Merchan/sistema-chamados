package br.edu.ifrn.sistemachamados.dto;

import java.time.LocalDateTime;

public record InteracaoResponse(Long id, String texto, LocalDateTime dataHora, Long autorId, String autorNome) {
}
