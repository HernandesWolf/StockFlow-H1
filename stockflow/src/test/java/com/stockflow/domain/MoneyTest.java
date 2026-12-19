package com.stockflow.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    @DisplayName("Arredonda para 2 casas decimais com HALF_UP")
    void roundsToTwoDecimalPlacesWithHalfUp() {
        assertThat(Money.of(new BigDecimal("1.005"))).isEqualTo(new BigDecimal("1.01"));
        assertThat(Money.of(new BigDecimal("1.004"))).isEqualTo(new BigDecimal("1.00"));
    }

    @Test
    @DisplayName("Valor inteiro ganha escala 2")
    void integerValueGetsScaleTwo() {
        BigDecimal result = Money.of(new BigDecimal("10"));

        assertThat(result).isEqualTo(new BigDecimal("10.00"));
        assertThat(result.scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("zero() retorna 0.00 com escala 2")
    void zeroReturnsScaledZero() {
        BigDecimal result = Money.zero();

        assertThat(result).isEqualTo(new BigDecimal("0.00"));
        assertThat(result.scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("Valor nulo é rejeitado com a mensagem do contrato")
    void nullValueIsRejectedWithContractMessage() {
        assertThatThrownBy(() -> Money.of(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("valor monetário é obrigatório");
    }
}
