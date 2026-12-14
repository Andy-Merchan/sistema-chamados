package br.edu.ifrn.sistemachamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InteracaoRequest(
        @NotBlank(message = "O texto é obrigatório")
        @Size(max = 2000, message = "O texto deve ter no máximo 2000 caracteres")
        String texto
) {
}
