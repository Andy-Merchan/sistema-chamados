package br.edu.ifrn.sistemachamados.mapper;

import br.edu.ifrn.sistemachamados.dto.ChamadoDetalheResponse;
import br.edu.ifrn.sistemachamados.dto.ChamadoRequest;
import br.edu.ifrn.sistemachamados.dto.ChamadoResponse;
import br.edu.ifrn.sistemachamados.dto.ResolverChamadoRequest;
import br.edu.ifrn.sistemachamados.model.Chamado;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring", uses = InteracaoMapper.class)
public interface ChamadoMapper {

    @Mapping(target = "solicitanteId", source = "solicitante.id")
    @Mapping(target = "solicitanteNome", source = "solicitante.nome")
    @Mapping(target = "categoriaId", source = "categoria.id")
    @Mapping(target = "categoriaNome", source = "categoria.nome")
    @Mapping(target = "setorSigla", source = "categoria.setor.sigla")
    @Mapping(target = "tecnicoId", source = "tecnico.id")
    @Mapping(target = "tecnicoNome", source = "tecnico.nome")
    ChamadoResponse toResponse(Chamado chamado);

    List<ChamadoResponse> toResponseList(List<Chamado> chamados);

    @Mapping(target = "solicitanteId", source = "solicitante.id")
    @Mapping(target = "solicitanteNome", source = "solicitante.nome")
    @Mapping(target = "categoriaId", source = "categoria.id")
    @Mapping(target = "categoriaNome", source = "categoria.nome")
    @Mapping(target = "setorSigla", source = "categoria.setor.sigla")
    @Mapping(target = "tecnicoId", source = "tecnico.id")
    @Mapping(target = "tecnicoNome", source = "tecnico.nome")
    ChamadoDetalheResponse toDetalheResponse(Chamado chamado);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "dataAbertura", ignore = true)
    @Mapping(target = "dataFechamento", ignore = true)
    @Mapping(target = "solucao", ignore = true)
    @Mapping(target = "solicitante", ignore = true)
    @Mapping(target = "categoria", ignore = true)
    @Mapping(target = "tecnico", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    Chamado toEntity(ChamadoRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "titulo", ignore = true)
    @Mapping(target = "descricao", ignore = true)
    @Mapping(target = "local", ignore = true)
    @Mapping(target = "prioridade", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "dataAbertura", ignore = true)
    @Mapping(target = "dataFechamento", ignore = true)
    @Mapping(target = "solicitante", ignore = true)
    @Mapping(target = "categoria", ignore = true)
    @Mapping(target = "tecnico", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    void aplicarResolucao(ResolverChamadoRequest request, @MappingTarget Chamado chamado);
}
