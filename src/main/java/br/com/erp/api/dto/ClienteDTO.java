package br.com.erp.api.dto;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import javax.validation.constraints.*;
import java.time.LocalDateTime;

public class ClienteDTO {

    @Schema(readOnly = true)
    private Long id;

    @NotBlank(message = "nome e obrigatorio")
    @Size(max = 150)
    private String nome;

    @NotBlank(message = "cpfCnpj e obrigatorio")
    @Pattern(regexp = "\\d{11}|\\d{14}", message = "cpfCnpj deve conter 11 (CPF) ou 14 (CNPJ) digitos numericos")
    private String cpfCnpj;

    @Size(max = 20)
    private String telefone;

    @NotBlank(message = "email e obrigatorio")
    @Email(message = "email invalido")
    @Size(max = 150)
    private String email;

    @Size(max = 200)
    private String endereco;

    @Size(max = 100)
    private String cidade;

    @Size(min = 2, max = 2, message = "estado deve ter a sigla com 2 letras")
    private String estado;

    @Pattern(regexp = "\\d{5}-?\\d{3}", message = "cep invalido")
    private String cep;

    @Schema(readOnly = true)
    private String status;

    @Schema(readOnly = true)
    private LocalDateTime dataCadastro;

    @Schema(description = "Versao dos dados cadastrais, obtida na consulta. Na edicao, se informada e "
            + "desatualizada, a API responde 409; se omitida, a conferencia nao e feita")
    private Long versao;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpfCnpj() {
        return cpfCnpj;
    }

    public void setCpfCnpj(String cpfCnpj) {
        this.cpfCnpj = cpfCnpj;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    public String getCidade() {
        return cidade;
    }

    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getCep() {
        return cep;
    }

    public void setCep(String cep) {
        this.cep = cep;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(LocalDateTime dataCadastro) {
        this.dataCadastro = dataCadastro;
    }

    public Long getVersao() {
        return versao;
    }

    public void setVersao(Long versao) {
        this.versao = versao;
    }
}
