package br.edu.ifrn.sistemachamados.mapper;

import br.edu.ifrn.sistemachamados.dto.SetorRequest;
import br.edu.ifrn.sistemachamados.dto.SetorResponse;
import br.edu.ifrn.sistemachamados.model.Setor;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SetorMapper {

    SetorResponse toResponse(Setor setor);

    List<SetorResponse> toResponseList(List<Setor> setores);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categorias", ignore = true)
    @Mapping(target = "tecnicos", ignore = true)
    Setor toEntity(SetorRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categorias", ignore = true)
    @Mapping(target = "tecnicos", ignore = true)
    void atualizarEntidade(SetorRequest request, @MappingTarget Setor setor);
}
