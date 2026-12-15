package br.edu.ifrn.sistemachamados.service;

import br.edu.ifrn.sistemachamados.dto.ChamadoDetalheResponse;
import br.edu.ifrn.sistemachamados.dto.ChamadoFiltro;
import br.edu.ifrn.sistemachamados.dto.ChamadoRequest;
import br.edu.ifrn.sistemachamados.dto.ChamadoResponse;
import br.edu.ifrn.sistemachamados.dto.InteracaoRequest;
import br.edu.ifrn.sistemachamados.dto.InteracaoResponse;
import br.edu.ifrn.sistemachamados.dto.PaginaResponse;
import br.edu.ifrn.sistemachamados.dto.ResolverChamadoRequest;
import br.edu.ifrn.sistemachamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.sistemachamados.exception.RegraNegocioException;
import br.edu.ifrn.sistemachamados.mapper.ChamadoMapper;
import br.edu.ifrn.sistemachamados.mapper.InteracaoMapper;
import br.edu.ifrn.sistemachamados.model.Chamado;
import br.edu.ifrn.sistemachamados.model.Interacao;
import br.edu.ifrn.sistemachamados.model.Usuario;
import br.edu.ifrn.sistemachamados.model.enums.Prioridade;
import br.edu.ifrn.sistemachamados.model.enums.StatusChamado;
import br.edu.ifrn.sistemachamados.model.enums.TipoUsuario;
import br.edu.ifrn.sistemachamados.repository.ChamadoRepository;
import br.edu.ifrn.sistemachamados.repository.ChamadoSpecifications;
import br.edu.ifrn.sistemachamados.repository.InteracaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// Concentra as regras de negócio 1 a 7 e o ciclo de vida do chamado:
// ABERTO -> EM_ATENDIMENTO -> RESOLVIDO e ABERTO -> CANCELADO
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChamadoService {

    private final ChamadoRepository chamadoRepository;
    private final InteracaoRepository interacaoRepository;
    private final UsuarioService usuarioService;
    private final CategoriaService categoriaService;
    private final ChamadoMapper chamadoMapper;
    private final InteracaoMapper interacaoMapper;

    @Transactional
    public ChamadoResponse abrir(ChamadoRequest request, Usuario usuarioAutenticado) {
        Usuario solicitante = usuarioService.buscarEntidade(usuarioAutenticado.getId());
        // Regra 2
        if (solicitante.getTipo() != TipoUsuario.SOLICITANTE) {
            throw new AccessDeniedException("Apenas usuários do tipo SOLICITANTE podem abrir chamados");
        }

        Chamado chamado = chamadoMapper.toEntity(request);
        chamado.setCategoria(categoriaService.buscarEntidade(request.categoriaId()));
        chamado.setSolicitante(solicitante);
        // Regra 1: valores definidos pelo sistema, não pelo cliente
        chamado.setStatus(StatusChamado.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());
        if (chamado.getPrioridade() == null) {
            chamado.setPrioridade(Prioridade.MEDIA);
        }
        return chamadoMapper.toResponse(chamadoRepository.save(chamado));
    }

    public PaginaResponse<ChamadoResponse> listar(ChamadoFiltro filtro,
                                                  Pageable pageable,
                                                  Usuario usuarioAutenticado) {
        Usuario usuario = usuarioService.buscarEntidade(usuarioAutenticado.getId());
        ChamadoFiltro filtroEfetivo = aplicarRestricaoDePerfil(filtro, usuario);
        return PaginaResponse.de(chamadoRepository.findAll(ChamadoSpecifications.comFiltro(filtroEfetivo), pageable)
                .map(chamadoMapper::toResponse));
    }

    public PaginaResponse<ChamadoResponse> listarPorUsuario(Long usuarioId, StatusChamado status, Pageable pageable) {
        // Garante 404 para usuário inexistente em vez de uma lista vazia
        usuarioService.buscarEntidade(usuarioId);
        return PaginaResponse.de(chamadoRepository
                .findAll(ChamadoSpecifications.doUsuario(usuarioId, status), pageable)
                .map(chamadoMapper::toResponse));
    }

    public ChamadoDetalheResponse buscarPorId(Long id, Usuario usuarioAutenticado) {
        Chamado chamado = buscarEntidade(id);
        Usuario usuario = usuarioService.buscarEntidade(usuarioAutenticado.getId());

        if (usuario.getTipo() == TipoUsuario.SOLICITANTE
                && !chamado.getSolicitante().getId().equals(usuario.getId())) {
            throw new AccessDeniedException("Você não tem permissão para consultar este chamado");
        }
        if (usuario.getTipo() == TipoUsuario.TECNICO
                && !chamado.getCategoria().getSetor().getId().equals(usuario.getSetor().getId())) {
            throw new AccessDeniedException("O técnico só pode consultar chamados do seu setor");
        }
        return chamadoMapper.toDetalheResponse(chamado);
    }

    @Transactional
    public ChamadoResponse assumir(Long id, Usuario usuarioAutenticado) {
        Chamado chamado = buscarEntidade(id);
        Usuario tecnico = usuarioService.buscarEntidade(usuarioAutenticado.getId());

        // Regra 3 e autorização por setor
        if (tecnico.getTipo() != TipoUsuario.TECNICO) {
            throw new AccessDeniedException("Apenas usuários do tipo TECNICO podem assumir chamados");
        }
        Long setorDoChamado = chamado.getCategoria().getSetor().getId();
        if (!setorDoChamado.equals(tecnico.getSetor().getId())) {
            throw new AccessDeniedException("O técnico só pode assumir chamados de categorias do seu setor");
        }
        validarNaoFinalizado(chamado);
        if (chamado.getStatus() != StatusChamado.ABERTO) {
            throw new RegraNegocioException("Apenas chamados com status ABERTO podem ser assumidos");
        }

        chamado.setTecnico(tecnico);
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        // Entidade gerenciada: as alterações são gravadas no commit da transação
        return chamadoMapper.toResponse(chamado);
    }

    @Transactional
    public ChamadoResponse resolver(Long id, ResolverChamadoRequest request, Usuario usuarioAutenticado) {
        Chamado chamado = buscarEntidade(id);
        Usuario tecnico = usuarioService.buscarEntidade(usuarioAutenticado.getId());

        // Regra 4 e autorização por setor/técnico atribuído (solução obrigatória validada no DTO com @NotBlank)
        if (tecnico.getTipo() != TipoUsuario.TECNICO) {
            throw new AccessDeniedException("Apenas usuários do tipo TECNICO podem resolver chamados");
        }
        Long setorDoChamado = chamado.getCategoria().getSetor().getId();
        if (!setorDoChamado.equals(tecnico.getSetor().getId())) {
            throw new AccessDeniedException("O técnico não pode encerrar chamados de outro setor");
        }
        validarNaoFinalizado(chamado);
        if (chamado.getStatus() != StatusChamado.EM_ATENDIMENTO) {
            throw new RegraNegocioException("Apenas chamados com status EM_ATENDIMENTO podem ser resolvidos");
        }
        if (!chamado.getTecnico().getId().equals(tecnico.getId())) {
            throw new AccessDeniedException("Somente o técnico atribuído pode resolver o chamado");
        }

        chamadoMapper.aplicarResolucao(request, chamado);
        chamado.setStatus(StatusChamado.RESOLVIDO);
        chamado.setDataFechamento(LocalDateTime.now());
        return chamadoMapper.toResponse(chamado);
    }

    @Transactional
    public ChamadoResponse cancelar(Long id, Usuario usuarioAutenticado) {
        Chamado chamado = buscarEntidade(id);
        Usuario solicitante = usuarioService.buscarEntidade(usuarioAutenticado.getId());

        // Regra 5 e verificação de dono do recurso
        if (!chamado.getSolicitante().getId().equals(solicitante.getId())) {
            throw new AccessDeniedException("Somente o próprio solicitante pode cancelar o chamado");
        }
        validarNaoFinalizado(chamado);
        if (chamado.getStatus() != StatusChamado.ABERTO) {
            throw new RegraNegocioException("Apenas chamados com status ABERTO podem ser cancelados");
        }

        chamado.setStatus(StatusChamado.CANCELADO);
        return chamadoMapper.toResponse(chamado);
    }

    @Transactional
    public InteracaoResponse registrarInteracao(Long chamadoId, InteracaoRequest request, Usuario usuarioAutenticado) {
        Chamado chamado = buscarEntidade(chamadoId);
        Usuario autor = usuarioService.buscarEntidade(usuarioAutenticado.getId());

        // Regra 7: verificação de dono/participante do recurso
        if (!participaDoChamado(autor, chamado)) {
            throw new AccessDeniedException(
                    "Apenas o solicitante e o técnico atribuído podem registrar interações no chamado");
        }
        // Regra 6
        validarNaoFinalizado(chamado);

        Interacao interacao = interacaoMapper.toEntity(request);
        interacao.setDataHora(LocalDateTime.now());
        interacao.setChamado(chamado);
        interacao.setAutor(autor);
        return interacaoMapper.toResponse(interacaoRepository.save(interacao));
    }

    private ChamadoFiltro aplicarRestricaoDePerfil(ChamadoFiltro filtro, Usuario usuario) {
        if (usuario.getTipo() == TipoUsuario.SOLICITANTE) {
            return new ChamadoFiltro(
                    filtro.status(),
                    filtro.prioridade(),
                    filtro.setorId(),
                    filtro.categoriaId(),
                    usuario.getId(),
                    filtro.tecnicoId(),
                    filtro.dataInicio(),
                    filtro.dataFim()
            );
        }
        if (usuario.getTipo() == TipoUsuario.TECNICO) {
            return new ChamadoFiltro(
                    filtro.status(),
                    filtro.prioridade(),
                    usuario.getSetor().getId(),
                    filtro.categoriaId(),
                    filtro.solicitanteId(),
                    filtro.tecnicoId(),
                    filtro.dataInicio(),
                    filtro.dataFim()
            );
        }
        return filtro;
    }

    public Chamado buscarEntidade(Long id) {
        return chamadoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado não encontrado: " + id));
    }

    // Regra 6: chamados RESOLVIDO ou CANCELADO não aceitam alterações nem novas interações
    private void validarNaoFinalizado(Chamado chamado) {
        StatusChamado status = chamado.getStatus();
        if (status == StatusChamado.RESOLVIDO || status == StatusChamado.CANCELADO) {
            throw new RegraNegocioException("Chamado com status " + status + " não aceita alterações");
        }
    }

    private boolean participaDoChamado(Usuario usuario, Chamado chamado) {
        boolean ehSolicitante = chamado.getSolicitante().getId().equals(usuario.getId());
        boolean ehTecnico = chamado.getTecnico() != null && chamado.getTecnico().getId().equals(usuario.getId());
        return ehSolicitante || ehTecnico;
    }
}
