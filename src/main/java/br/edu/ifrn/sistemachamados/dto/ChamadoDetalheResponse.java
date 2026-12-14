package br.edu.ifrn.sistemachamados.dto;

import br.edu.ifrn.sistemachamados.model.enums.Prioridade;
import br.edu.ifrn.sistemachamados.model.enums.StatusChamado;

import java.time.LocalDateTime;
import java.util.List;

// Usado em GET /chamados/{id}: os mesmos dados do resumo + o histórico de interações
public record ChamadoDetalheResponse(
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
        String tecnicoNome,
        List<InteracaoResponse> interacoes
) {
}
