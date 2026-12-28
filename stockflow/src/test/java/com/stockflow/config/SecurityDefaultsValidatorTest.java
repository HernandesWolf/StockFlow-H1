package com.stockflow.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Testes puros (sem Spring, sem Docker) da regra fail-fast de configuração. */
class SecurityDefaultsValidatorTest {

    private static final String STRONG_JWT = "segredo-forte-de-producao-com-mais-de-32-caracteres";
    private static final String STRONG_ADMIN = "senha-forte-do-admin";
    private static final String STRONG_DB = "senha-forte-do-banco";

    @Test
    @DisplayName("Fora de dev/test, segredos fortes e próprios passam")
    void strongSecretsPassOutsideDev() {
        assertThatCode(() -> SecurityDefaultsValidator.validate(false, STRONG_JWT, STRONG_ADMIN, STRONG_DB))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Fora de dev/test, valor padrão de desenvolvimento aborta sem imprimir o valor")
    void devDefaultFailsOutsideDev() {
        assertThatThrownBy(() -> SecurityDefaultsValidator.validate(
                false, "dev-only-jwt-secret-nao-usar-fora-de-dev", STRONG_ADMIN, STRONG_DB))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET")
                .hasMessageNotContaining("dev-only-jwt-secret-nao-usar-fora-de-dev");
    }

    @Test
    @DisplayName("Fora de dev/test, segredo ausente ou curto aborta")
    void missingOrShortFailsOutsideDev() {
        assertThatThrownBy(() -> SecurityDefaultsValidator.validate(false, "", STRONG_ADMIN, STRONG_DB))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> SecurityDefaultsValidator.validate(false, STRONG_JWT, "curta", STRONG_DB))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_PASSWORD");
        assertThatThrownBy(() -> SecurityDefaultsValidator.validate(false, STRONG_JWT, STRONG_ADMIN, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DB_PASSWORD");
    }

    @Test
    @DisplayName("Fora de dev/test, placeholder do .env.example aborta")
    void placeholderFailsOutsideDev() {
        assertThatThrownBy(() -> SecurityDefaultsValidator.validate(
                false, "troque-por-um-segredo-aleatorio-com-32-ou-mais-caracteres", STRONG_ADMIN, STRONG_DB))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    @DisplayName("Em dev/test os valores de desenvolvimento são aceitos")
    void devProfileRelaxesValidation() {
        assertThatCode(() -> SecurityDefaultsValidator.validate(
                true, "dev-only-jwt-secret-nao-usar-fora-de-dev", "dev-only-admin-password", "dev-only-db-password"))
                .doesNotThrowAnyException();
    }
}
