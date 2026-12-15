package br.edu.ifrn.sistemachamados.service;

import br.edu.ifrn.sistemachamados.dto.PaginaResponse;
import br.edu.ifrn.sistemachamados.dto.UsuarioAtualizarRequest;
import br.edu.ifrn.sistemachamados.dto.UsuarioFiltro;
import br.edu.ifrn.sistemachamados.dto.UsuarioRequest;
import br.edu.ifrn.sistemachamados.dto.UsuarioResponse;
import br.edu.ifrn.sistemachamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.sistemachamados.exception.RegraNegocioException;
import br.edu.ifrn.sistemachamados.mapper.UsuarioMapper;
import br.edu.ifrn.sistemachamados.model.Usuario;
import br.edu.ifrn.sistemachamados.model.enums.TipoUsuario;
import br.edu.ifrn.sistemachamados.repository.UsuarioRepository;
import br.edu.ifrn.sistemachamados.repository.UsuarioSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SetorService setorService;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UsuarioResponse criar(UsuarioRequest request) {
        if (usuarioRepository.existsByEmail(request.email())) {
            throw new RegraNegocioException("Já existe um usuário com o email " + request.email());
        }
        Usuario usuario = usuarioMapper.toEntity(request);
        usuario.setSenha(passwordEncoder.encode(request.senha()));
        usuario.setAtivo(true);
        // A coerência entre tipo e setorId já foi validada no DTO; aqui só falta garantir que o setor existe (404)
        usuario.setSetor(request.setorId() != null ? setorService.buscarEntidade(request.setorId()) : null);
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    public PaginaResponse<UsuarioResponse> listar(UsuarioFiltro filtro, Pageable pageable) {
        return PaginaResponse.de(usuarioRepository.findAll(UsuarioSpecifications.comFiltro(filtro), pageable)
                .map(usuarioMapper::toResponse));
    }

    public UsuarioResponse buscarPorId(Long id) {
        return usuarioMapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioAtualizarRequest request) {
        Usuario usuario = buscarEntidade(id);
        if (usuarioRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new RegraNegocioException("Já existe um usuário com o email " + request.email());
        }
        usuarioMapper.atualizarEntidade(request, usuario);
        if (StringUtils.hasText(request.senha())) {
            usuario.setSenha(passwordEncoder.encode(request.senha()));
        }
        usuario.setSetor(request.setorId() != null ? setorService.buscarEntidade(request.setorId()) : null);
        return usuarioMapper.toResponse(usuario);
    }

    @Transactional
    public UsuarioResponse desativar(Long id) {
        Usuario usuario = buscarEntidade(id);
        if (usuario.getTipo() == TipoUsuario.ADMIN) {
            throw new RegraNegocioException("Não é possível desativar um usuário ADMIN");
        }
        usuario.setAtivo(false);
        return usuarioMapper.toResponse(usuario);
    }

    public Usuario buscarEntidade(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));
    }
}
