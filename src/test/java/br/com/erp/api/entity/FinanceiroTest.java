package br.com.erp.api.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FinanceiroTest {

    private final LocalDate hoje = LocalDate.of(2026, 6, 10);

    private Financeiro lancamento(Financeiro.StatusFinanceiro status, LocalDate vencimento) {
        Financeiro f = new Financeiro();
        f.setStatus(status);
        f.setVencimento(vencimento);
        return f;
    }

    @Test
    void pendenteVencidoApareceComoAtrasado() {
        assertEquals(Financeiro.StatusFinanceiro.ATRASADO,
                lancamento(Financeiro.StatusFinanceiro.PENDENTE, hoje.minusDays(1)).statusEm(hoje));
    }

    @Test
    void vencimentoHojeOuLancamentoPagoNaoAtrasam() {
        assertEquals(Financeiro.StatusFinanceiro.PENDENTE,
                lancamento(Financeiro.StatusFinanceiro.PENDENTE, hoje).statusEm(hoje));
        assertEquals(Financeiro.StatusFinanceiro.PAGO,
                lancamento(Financeiro.StatusFinanceiro.PAGO, hoje.minusDays(1)).statusEm(hoje));
    }
}
