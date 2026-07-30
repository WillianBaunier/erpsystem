package br.com.erp.api.config;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;

import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Contact;
import org.eclipse.microprofile.openapi.annotations.info.Info;
import org.eclipse.microprofile.openapi.annotations.security.SecurityScheme;
import org.eclipse.microprofile.openapi.annotations.security.SecuritySchemeType;
import org.eclipse.microprofile.openapi.annotations.servers.Server;

@ApplicationPath("/api")
@OpenAPIDefinition(
        info = @Info(
                title = "ERP Simplificado para Pequenas Empresas",
                version = "1.0.0",
                description = "API REST cobrindo o ciclo completo de vendas: clientes, produtos, "
                        + "pedidos e financeiro (contas a receber/pagar e fluxo de caixa).",
                contact = @Contact(name = "Equipe ERP", email = "erp@exemplo.com.br")
        ),
        servers = {
                @Server(url = "/", description = "Servidor atual")
        }
)
@SecurityScheme(
        securitySchemeName = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Autenticacao via Bearer Token obtido em POST /api/auth/login"
)
public class ApplicationConfig extends Application {
}
