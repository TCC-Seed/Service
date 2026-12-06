# Argon2 para senhas

Embora `SecurityConfig` já configurasse BCrypt, o requisito explícito escolheu Argon2 para as senhas persistidas. O encoder existente foi substituído para alinhar a implementação à decisão do produto; cadastro, troca autenticada e redefinição de senha usam o mesmo `PasswordEncoder`.
