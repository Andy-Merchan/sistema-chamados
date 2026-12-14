package br.edu.ifrn.sistemachamados.mapper;

import br.edu.ifrn.sistemachamados.dto.InteracaoRequest;
import br.edu.ifrn.sistemachamados.dto.InteracaoResponse;
import br.edu.ifrn.sistemachamados.model.Interacao;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface InteracaoMapper {

    @Mapping(target = "autorId", source = "autor.id")
    @Mapping(target = "autorNome", source = "autor.nome")
    InteracaoResponse toResponse(Interacao interacao);

    List<InteracaoResponse> toResponseList(List<Interacao> interacoes);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataHora", ignore = true)
    @Mapping(target = "chamado", ignore = true)
    @Mapping(target = "autor", ignore = true)
    Interacao toEntity(InteracaoRequest request);
}
