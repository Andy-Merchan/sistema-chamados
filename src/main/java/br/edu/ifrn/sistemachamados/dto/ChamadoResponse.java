package br.edu.ifrn.sistemachamados.dto;

import br.edu.ifrn.sistemachamados.model.enums.Prioridade;
import br.edu.ifrn.sistemachamados.model.enums.StatusChamado;

import java.time.LocalDateTime;

// Resumo usado nas listagens e nas ações (assumir, resolver, cancelar): sem as interações
public record ChamadoResponse(
        Long id,
        String titulo,
        String descricao,
        String local,
        Prioridade prioridade,
        StatusChamado status,
        LocalDateTime dataAbertura,
        LocalDateTime dataFechamento,
        String solucao,
        Long solicitanteId,
        String solicitanteNome,
        Long categoriaId,
        String categoriaNome,
        String setorSigla,
        Long tecnicoId,
        String tecnicoNome
) {
}
