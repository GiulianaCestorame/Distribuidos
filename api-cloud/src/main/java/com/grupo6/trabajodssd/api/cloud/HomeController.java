package com.grupo6.trabajodssd.api.cloud;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;

@RestController
public class HomeController {

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String home() {
        return """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                    <meta charset="UTF-8">
                    <title>API de Distribuidos</title>
                </head>
                <body>
                    <h1>API de Distribuidos funcionando</h1>
                    <p>Para acceder al Swagger, ingresá en:
                       <a href="https://distribuidos-api-cloud.onrender.com/swagger-ui/index.html">
                           Swagger UI
                       </a>
                    </p>
                </body>
                </html>
                """;
    }
}
