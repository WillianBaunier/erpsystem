package br.com.erp.api.entity;

import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;

import javax.persistence.*;
import java.util.Objects;

/** Permissao de executar uma operacao em um modulo, concedida a um perfil ou diretamente a um usuario. */
@Embeddable
public class Permissao {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Modulo modulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Operacao operacao;

    protected Permissao() {
    }

    public Permissao(Modulo modulo, Operacao operacao) {
        this.modulo = modulo;
        this.operacao = operacao;
    }

    /** Formato textual usado na API: MODULO:OPERACAO. */
    public static String chave(Modulo modulo, Operacao operacao) {
        return modulo.name() + ":" + operacao.name();
    }

    /** @throws RequisicaoInvalidaException se o texto nao corresponder a uma permissao do catalogo */
    public static Permissao deChave(String chave) {
        try {
            String[] partes = chave.split(":", 2);
            Modulo modulo = Modulo.valueOf(partes[0]);
            Operacao operacao = Operacao.valueOf(partes[1]);
            if (modulo.permite(operacao)) {
                return new Permissao(modulo, operacao);
            }
        } catch (RuntimeException e) {
            // texto nulo, sem ":" ou fora dos enums: tratado abaixo
        }
        throw new RequisicaoInvalidaException("Permissão inexistente: " + chave);
    }

    public String chave() {
        return chave(modulo, operacao);
    }

    public Modulo getModulo() {
        return modulo;
    }

    public Operacao getOperacao() {
        return operacao;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof Permissao p && p.modulo == modulo && p.operacao == operacao;
    }

    @Override
    public int hashCode() {
        return Objects.hash(modulo, operacao);
    }
}
