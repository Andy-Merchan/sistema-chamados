package br.edu.ifrn.sistemachamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResolverChamadoRequest(
        // Regra 4: a solução é obrigatória
        @NotBlank(message = "A solução é obrigatória")
        @Size(max = 2000, message = "A solução deve ter no máximo 2000 caracteres")
        String solucao
) {
}
