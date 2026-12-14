-- Adiciona suporte a autenticação (senha BCrypt, perfil ADMIN e flag ativo para desativação)
-- As migrations anteriores (V1 a V3) permanecem intactas.

ALTER TABLE usuario
    ADD COLUMN senha VARCHAR(255),
    ADD COLUMN ativo BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE usuario
    DROP CONSTRAINT ck_usuario_tipo,
    ADD CONSTRAINT ck_usuario_tipo CHECK (tipo IN ('ADMIN', 'SOLICITANTE', 'TECNICO'));

-- Senha inicial de desenvolvimento para os usuários existentes (V2/V3): 123456
UPDATE usuario
SET senha = '$2a$10$w/U.W0NdBHIGLjoV/gcWqeeiKOEYf3iiujKwvgRG8NU1UHHj5IoXW'
WHERE senha IS NULL;

ALTER TABLE usuario
    ALTER COLUMN senha SET NOT NULL;
