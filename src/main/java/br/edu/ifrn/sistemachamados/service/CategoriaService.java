package br.edu.ifrn.sistemachamados.service;

import br.edu.ifrn.sistemachamados.dto.CategoriaFiltro;
import br.edu.ifrn.sistemachamados.dto.CategoriaRequest;
import br.edu.ifrn.sistemachamados.dto.CategoriaResponse;
import br.edu.ifrn.sistemachamados.dto.PaginaResponse;
import br.edu.ifrn.sistemachamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.sistemachamados.exception.RegraNegocioException;
import br.edu.ifrn.sistemachamados.mapper.CategoriaMapper;
import br.edu.ifrn.sistemachamados.model.Categoria;
import br.edu.ifrn.sistemachamados.repository.CategoriaRepository;
import br.edu.ifrn.sistemachamados.repository.CategoriaSpecifications;
import br.edu.ifrn.sistemachamados.repository.ChamadoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ChamadoRepository chamadoRepository;
    private final SetorService setorService;
    private final CategoriaMapper categoriaMapper;

    @Transactional
    public CategoriaResponse criar(CategoriaRequest request) {
        Categoria categoria = categoriaMapper.toEntity(request);
        categoria.setSetor(setorService.buscarEntidade(request.setorId()));
        return categoriaMapper.toResponse(categoriaRepository.save(categoria));
    }

    public PaginaResponse<CategoriaResponse> listar(CategoriaFiltro filtro, Pageable pageable) {
        return PaginaResponse.de(categoriaRepository.findAll(CategoriaSpecifications.comFiltro(filtro), pageable)
                .map(categoriaMapper::toResponse));
    }

    public PaginaResponse<CategoriaResponse> listarPorSetor(Long setorId, Pageable pageable) {
        // Garante 404 para setor inexistente em vez de uma lista vazia
        setorService.buscarEntidade(setorId);
        return PaginaResponse.de(categoriaRepository.findBySetorId(setorId, pageable)
                .map(categoriaMapper::toResponse));
    }

    public CategoriaResponse buscarPorId(Long id) {
        return categoriaMapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public CategoriaResponse atualizar(Long id, CategoriaRequest request) {
        Categoria categoria = buscarEntidade(id);
        categoriaMapper.atualizarEntidade(request, categoria);
        categoria.setSetor(setorService.buscarEntidade(request.setorId()));
        return categoriaMapper.toResponse(categoria);
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscarEntidade(id);
        // Regra 8
        if (chamadoRepository.existsByCategoriaId(id)) {
            throw new RegraNegocioException("Não é possível excluir uma categoria que possui chamados vinculados");
        }
        categoriaRepository.delete(categoria);
    }

    public Categoria buscarEntidade(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada: " + id));
    }
}
