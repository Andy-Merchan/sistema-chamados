package br.edu.ifrn.sistemachamados.config;

import br.edu.ifrn.sistemachamados.model.Usuario;
import br.edu.ifrn.sistemachamados.model.enums.TipoUsuario;
import br.edu.ifrn.sistemachamados.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Cria o usuário ADMIN inicial caso ainda não exista no banco (credenciais documentadas no README)
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeedConfig implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin.email:admin@ifrn.edu.br}")
    private String adminEmail;

    @Value("${app.seed.admin.senha:admin123}")
    private String adminSenha;

    @Override
    public void run(String... args) {
        if (usuarioRepository.existsByEmail(adminEmail)) {
            return;
        }

        Usuario admin = new Usuario();
        admin.setNome("Administrador IFRN");
        admin.setEmail(adminEmail);
        admin.setSenha(passwordEncoder.encode(adminSenha));
        admin.setMatricula("0000001");
        admin.setTipo(TipoUsuario.ADMIN);
        admin.setAtivo(true);
        admin.setSetor(null);

        usuarioRepository.save(admin);
        log.info("Usuário ADMIN inicial criado: {}", adminEmail);
    }
}
