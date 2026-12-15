package br.edu.ifrn.sistemachamados.service;

import br.edu.ifrn.sistemachamados.dto.LoginRequest;
import br.edu.ifrn.sistemachamados.dto.LoginResponse;
import br.edu.ifrn.sistemachamados.dto.RegistroRequest;
import br.edu.ifrn.sistemachamados.dto.UsuarioResponse;
import br.edu.ifrn.sistemachamados.exception.RegraNegocioException;
import br.edu.ifrn.sistemachamados.mapper.UsuarioMapper;
import br.edu.ifrn.sistemachamados.model.Usuario;
import br.edu.ifrn.sistemachamados.model.enums.TipoUsuario;
import br.edu.ifrn.sistemachamados.repository.UsuarioRepository;
import br.edu.ifrn.sistemachamados.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        if (usuarioRepository.existsByEmail(request.email())) {
            throw new RegraNegocioException("Já existe um usuário com o email " + request.email());
        }

        Usuario usuario = usuarioMapper.toEntity(request);
        // Registro público cria sempre um SOLICITANTE ativo e sem setor
        usuario.setTipo(TipoUsuario.SOLICITANTE);
        usuario.setAtivo(true);
        usuario.setSetor(null);
        usuario.setSenha(passwordEncoder.encode(request.senha()));

        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    public LoginResponse login(LoginRequest request) {
        Authentication autenticacao = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.senha())
        );

        Usuario usuario = (Usuario) autenticacao.getPrincipal();
        String token = jwtService.gerarToken(usuario);
        return new LoginResponse(token, "Bearer", jwtService.extrairExpiracao(token));
    }
}
