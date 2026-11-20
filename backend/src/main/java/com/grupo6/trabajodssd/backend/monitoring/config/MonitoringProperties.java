package com.grupo6.trabajodssd.backend.monitoring.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "monitoring")
public class MonitoringProperties {

    private boolean mockMissingStages = true;
    private int cacheTtlBamSeconds = 15;
    private int cacheTtlBiSeconds = 60;
    private int bottleneckThresholdMinutes = 30;
    private SlaHours slaHours = new SlaHours();
    private Bonita bonita = new Bonita();

    @Getter
    @Setter
    public static class SlaHours {
        private int alta = 24;
        private int media = 48;
        private int baja = 72;
    }

    @Getter
    @Setter
    public static class Bonita {
        private String url = "http://localhost:8080/bonita";
        private String processName = "RescueSync - Orquestación de Emergencia";
        private String publishTaskName = "3. Publicar Convocatoria Oficial";
        private String adjudicationTaskKeyword = "Adjudicar";
    }
}