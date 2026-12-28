package com.stockflow.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

/**
 * Fail-fast de configuração: fora dos profiles dev/test, a aplicação não sobe com
 * segredo ausente, curto demais ou igual a um valor padrão/de desenvolvimento conhecido.
 * Os valores conhecidos são guardados só como hash SHA-256 — nenhum segredo em texto no código,
 * e a mensagem de erro nunca imprime o valor recebido.
 */
@Component("securityDefaultsValidator")
public class SecurityDefaultsValidator implements InitializingBean {

    /** Hashes SHA-256 de defaults antigos, valores dev/test e placeholders do .env.example. */
    private static final Set<String> KNOWN_INSECURE_HASHES = Set.of(
            "09cb9fce4fb0518b4b99f6e2912a3c67de85c131174f57698aaadf2091c085ac",
            "19397a45d63a0cab4e725eca5c55bea334e33165710ac76adc8fa8c5c7a4eea9",
            "2b32add258a2e7a0d6813156af936a97c5e977935c328c68fe13b7d8e8c3d7f3",
            "41e5653fc7aeb894026d6bb7b2db7f65902b454945fa8fd65a6327047b5277fb",
            "4a1265ec6cfc321070b0a531fb12ac2754e53538a6682f561a68114273bfb801",
            "4c8a4911db7c3812e5fe5dfd193a262c14df7eca64ed20547a0d2f685eab47a0",
            "5fb0a54182469d0ec58c35ef67875e64104814066d2ccee708d125a36f9d746b",
            "8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918",
            "aeb930a0a0f0d75d80b15b12bbbfdccdf9565941473795b413f359dbdbd79fec",
            "b3ae1ee2f00b78603f8fb1c410f2286106080aa23e27ba2c0b34f4202b13a2e3",
            "b9f326205c640f94ff4b43d24a315862af0c37463e707c2f4d7cac76d44fde93",
            "bc586500685fe849de5194fa14effec739345b892b48f656221f22ed25cb38ef",
            "d394dc410f0e8c180dd11858761c190edf74573f109e734030afc207b767cf06",
            "e49ed7350c8343c4ffa095623261376119084573fea01efebc616aa85b1a0187",
            "f89f2fe75d46a448b5e25a4c3ec5745bffd7081edc6c9f391f62b203a8369276");

    private final Environment environment;
    private final String jwtSecret;
    private final String adminPassword;
    private final String databasePassword;

    public SecurityDefaultsValidator(Environment environment,
                                     @Value("${stockflow.jwt.secret:}") String jwtSecret,
                                     @Value("${stockflow.admin.password:}") String adminPassword,
                                     @Value("${spring.datasource.password:}") String databasePassword) {
        this.environment = environment;
        this.jwtSecret = jwtSecret;
        this.adminPassword = adminPassword;
        this.databasePassword = databasePassword;
    }

    @Override
    public void afterPropertiesSet() {
        boolean relaxed = environment.acceptsProfiles(Profiles.of("dev", "test"));
        validate(relaxed, jwtSecret, adminPassword, databasePassword);
    }

    /** Regra pura, testável sem Spring nem Docker. relaxed = profile dev ou test ativo. */
    static void validate(boolean relaxed, String jwtSecret, String adminPassword, String databasePassword) {
        if (relaxed) {
            return;
        }
        List<String> problems = new ArrayList<>();
        if (isBlank(jwtSecret) || jwtSecret.length() < 32 || isKnownInsecure(jwtSecret)) {
            problems.add("JWT_SECRET ausente, com menos de 32 caracteres ou igual a um valor padrão/de desenvolvimento");
        }
        if (isBlank(adminPassword) || adminPassword.length() < 12 || isKnownInsecure(adminPassword)) {
            problems.add("ADMIN_PASSWORD ausente, com menos de 12 caracteres ou igual a um valor padrão/de desenvolvimento");
        }
        if (isBlank(databasePassword) || databasePassword.length() < 8 || isKnownInsecure(databasePassword)) {
            problems.add("DB_PASSWORD ausente, com menos de 8 caracteres ou igual a um valor padrão/de desenvolvimento");
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException(
                    "Configuração insegura fora dos profiles dev/test: " + String.join("; ", problems)
                            + ". Defina variáveis de ambiente fortes e próprias do ambiente"
                            + " (os valores recebidos não são exibidos).");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean isKnownInsecure(String value) {
        String normalized = value.trim().toLowerCase();
        if (normalized.contains("troque-por") || normalized.contains("dev-only")
                || normalized.contains("test-only") || normalized.contains("change-me")) {
            return true;
        }
        return KNOWN_INSECURE_HASHES.contains(sha256Hex(value));
    }

    private static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível nesta JVM", e);
        }
    }
}
