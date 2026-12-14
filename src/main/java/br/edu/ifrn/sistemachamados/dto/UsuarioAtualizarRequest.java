package br.edu.ifrn.sistemachamados.dto;

import br.edu.ifrn.sistemachamados.model.enums.TipoUsuario;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioAtualizarRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String nome,

        @NotBlank(message = "O email é obrigatório")
        @Email(message = "O email deve ser válido")
        @Size(max = 150, message = "O email deve ter no máximo 150 caracteres")
        String email,

        @NotBlank(message = "A matrícula é obrigatória")
        @Size(max = 20, message = "A matrícula deve ter no máximo 20 caracteres")
        String matricula,

        @NotNull(message = "O tipo é obrigatório")
        TipoUsuario tipo,

        // Opcional na atualização: quando omitida, mantém a senha atual
        @Size(min = 6, max = 100, message = "A senha deve ter entre 6 e 100 caracteres")
        String senha,

        // Obrigatório apenas para TECNICO (validado em isSetorCoerenteComTipo)
        Long setorId
) {

    @AssertTrue(message = "O setorId é obrigatório para TECNICO e não deve ser informado para SOLICITANTE ou ADMIN")
    public boolean isSetorCoerenteComTipo() {
        return tipo == null || (tipo == TipoUsuario.TECNICO) == (setorId != null);
    }
}
