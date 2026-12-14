package br.edu.ifrn.sistemachamados.dto;

import br.edu.ifrn.sistemachamados.model.enums.TipoUsuario;

// A senha nunca aparece em nenhuma resposta da API
public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String matricula,
        TipoUsuario tipo,
        Long setorId,
        String setorSigla,
        Boolean ativo
) {
}
