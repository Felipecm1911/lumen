package br.com.lumen;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@OpenAPIDefinition(info = @Info(title = "Lumen API", version = "1.0",
        description = "Plataforma de estudos gamificada. Autenticação por cookie de sessão + header X-XSRF-TOKEN."))
public class LumenApplication {

    public static void main(String[] args) {
        SpringApplication.run(LumenApplication.class, args);
    }
}
