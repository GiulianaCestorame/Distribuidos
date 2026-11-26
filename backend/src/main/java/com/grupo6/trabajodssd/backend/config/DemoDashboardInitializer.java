
package com.grupo6.trabajodssd.backend.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DemoDashboardInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public DemoDashboardInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private record LoteDemo(
            String nombre,
            String categoria,
            int requerida,
            int cubierta,
            String unidad,
            String recurso
    ) {}

    private record EmergenciaDemo(
            String caseId,
            String gravedad,
            String zona,
            String descripcion,
            String estado,
            int dias,
            List<LoteDemo> lotes
    ) {}

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        // Solo ejecutar cuando se indique expresamente
        if (!args.containsOption("demo-dashboard-seed")) {
            return;
        }

        // Evitar duplicados
        Integer existentes = jdbc.queryForObject(
                "SELECT COUNT(*) FROM emergencias WHERE case_id LIKE 'DEMO-DASH-%'",
                Integer.class
        );

        if (existentes != null && existentes > 0) {
            System.out.println("Ya existen datos DEMO. No se realizaron cambios.");
            return;
        }

        // Comprobar que las dos ONG estén cargadas
        Integer ongs = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM ongs_nacional
                WHERE nombre IN ('Cruz Roja Argentina', 'Cascos Blancos')
                """, Integer.class);

        if (ongs == null || ongs != 2) {
            throw new IllegalStateException(
                    "No se encontraron las dos ONG necesarias. " +
                    "Verificá Cruz Roja Argentina y Cascos Blancos antes de cargar la demo."
            );
        }

        String usuarioCruzRoja = "carlos.ong";
        String usuarioCascosBlancos = "maria.ong";

        List<EmergenciaDemo> emergencias = List.of(

                new EmergenciaDemo(
                        "DEMO-DASH-01", "ALTA", "Bahía Blanca",
                        "Inundaciones y evacuación de familias",
                        "FINALIZADA", 35,
                        List.of(
                                new LoteDemo("Agua potable", "AGUA", 500, 500, "litros", "Agua potable"),
                                new LoteDemo("Alimentos", "ALIMENTOS", 300, 300, "unidades", "Alimentos no perecederos"),
                                new LoteDemo("Mantas", "ABRIGO", 150, 150, "unidades", "Mantas")
                        )
                ),

                new EmergenciaDemo(
                        "DEMO-DASH-02", "ALTA", "Mar del Plata",
                        "Temporal con daños en viviendas",
                        "FINALIZADA", 28,
                        List.of(
                                new LoteDemo("Kits médicos", "SALUD", 100, 100, "kits", "Kits médicos"),
                                new LoteDemo("Colchones", "ABRIGO", 80, 80, "unidades", "Colchones"),
                                new LoteDemo("Agua potable", "AGUA", 400, 400, "litros", "Agua potable")
                        )
                ),

                new EmergenciaDemo(
                        "DEMO-DASH-03", "MEDIA", "Tandil",
                        "Incendio forestal en zona rural",
                        "FINALIZADA", 21,
                        List.of(
                                new LoteDemo("Botiquines", "SALUD", 40, 40, "unidades", "Botiquines"),
                                new LoteDemo("Alimentos", "ALIMENTOS", 150, 150, "unidades", "Alimentos"),
                                new LoteDemo("Mantas", "ABRIGO", 60, 60, "unidades", "Mantas")
                        )
                ),

                new EmergenciaDemo(
                        "DEMO-DASH-04", "ALTA", "La Plata",
                        "Inundación en barrios periféricos",
                        "ADJUDICADA", 12,
                        List.of(
                                new LoteDemo("Agua potable", "AGUA", 1000, 1000, "litros", "Agua potable"),
                                new LoteDemo("Kits médicos", "SALUD", 200, 150, "kits", "Kits médicos"),
                                new LoteDemo("Frazadas", "ABRIGO", 300, 200, "unidades", "Frazadas")
                        )
                ),

                new EmergenciaDemo(
                        "DEMO-DASH-05", "MEDIA", "San Nicolás",
                        "Desplazamiento preventivo por tormentas",
                        "ADJUDICADA", 9,
                        List.of(
                                new LoteDemo("Alimentos", "ALIMENTOS", 250, 200, "unidades", "Alimentos"),
                                new LoteDemo("Agua potable", "AGUA", 500, 500, "litros", "Agua potable"),
                                new LoteDemo("Botiquines", "SALUD", 30, 20, "unidades", "Botiquines")
                        )
                ),

                new EmergenciaDemo(
                        "DEMO-DASH-06", "ALTA", "Pergamino",
                        "Inundación con evacuaciones preventivas",
                        "CONVOCATORIA_ABIERTA", 5,
                        List.of(
                                new LoteDemo("Agua potable", "AGUA", 800, 200, "litros", "Agua potable"),
                                new LoteDemo("Alimentos", "ALIMENTOS", 400, 100, "unidades", "Alimentos"),
                                new LoteDemo("Mantas", "ABRIGO", 200, 0, "unidades", "Mantas")
                        )
                ),

                new EmergenciaDemo(
                        "DEMO-DASH-07", "BAJA", "Azul",
                        "Asistencia por daños menores en viviendas",
                        "CONVOCATORIA_ABIERTA", 3,
                        List.of(
                                new LoteDemo("Materiales", "INFRAESTRUCTURA", 100, 40, "unidades", "Materiales de reparación"),
                                new LoteDemo("Alimentos", "ALIMENTOS", 100, 50, "unidades", "Alimentos"),
                                new LoteDemo("Mantas", "ABRIGO", 50, 0, "unidades", "Mantas")
                        )
                ),

                new EmergenciaDemo(
                        "DEMO-DASH-08", "MEDIA", "Junín",
                        "Alerta meteorológica y asistencia preventiva",
                        "EVALUANDO", 1,
                        List.of(
                                new LoteDemo("Kits médicos", "SALUD", 60, 0, "kits", "Kits médicos"),
                                new LoteDemo("Agua potable", "AGUA", 300, 0, "litros", "Agua potable"),
                                new LoteDemo("Alimentos", "ALIMENTOS", 200, 0, "unidades", "Alimentos")
                        )
                )
        );

        int numeroEmergencia = 0;

        for (EmergenciaDemo demo : emergencias) {

            numeroEmergencia++;

            LocalDateTime fecha = LocalDateTime.now().minusDays(demo.dias());
            LocalDateTime cierre = "FINALIZADA".equals(demo.estado())
                    ? fecha.plusDays(2)
                    : null;

            Long emergenciaId = jdbc.queryForObject("""
                    INSERT INTO emergencias
                    (case_id, nivel_gravedad, zona_afectada, descripcion,
                     estado, fecha_creacion, fecha_cierre)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    RETURNING id
                    """,
                    Long.class,
                    demo.caseId(),
                    demo.gravedad(),
                    demo.zona(),
                    demo.descripcion(),
                    demo.estado(),
                    Timestamp.valueOf(fecha),
                    cierre == null ? null : Timestamp.valueOf(cierre)
            );

            int numeroLote = 0;

            for (LoteDemo lote : demo.lotes()) {

                numeroLote++;

                Long loteId = jdbc.queryForObject("""
                        INSERT INTO lotes
                        (emergencia_id, nombre, categoria, cantidad_requerida,
                         cantidad_cubierta, unidad_medida)
                        VALUES (?, ?, ?, ?, ?, ?)
                        RETURNING id
                        """,
                        Long.class,
                        emergenciaId,
                        lote.nombre(),
                        lote.categoria(),
                        lote.requerida(),
                        lote.cubierta(),
                        lote.unidad()
                );

                // Alternar las ONG para distribuir las ofertas
                boolean usarCruzRoja = (numeroEmergencia + numeroLote) % 2 == 0;

                String ongNombre = usarCruzRoja
                        ? "Cruz Roja Argentina"
                        : "Cascos Blancos";

                String ongUsuario = usarCruzRoja
                        ? usuarioCruzRoja
                        : usuarioCascosBlancos;

                int cantidadOferta = Math.max(
                        1,
                        Math.min(lote.requerida(), lote.requerida() * 7 / 10)
                );

                boolean adjudicada =
                        "ADJUDICADA".equals(demo.estado())
                        || "FINALIZADA".equals(demo.estado());

                String estadoOferta = adjudicada
                        ? "ADJUDICADA"
                        : "REGISTRADA";

                boolean finalizada =
                        "FINALIZADA".equals(demo.estado());

                jdbc.update("""
                        INSERT INTO ofertas
                        (lote_id, ong_nombre, ong_usuario, recurso_ofrecido,
                         cantidad_ofrecida, observaciones, titular_finalizado,
                         estado, es_consumible, fecha_creacion,
                         fecha_finalizacion, habilitada)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                        loteId,
                        ongNombre,
                        ongUsuario,
                        lote.recurso(),
                        cantidadOferta,
                        "Oferta de demostración para el dashboard BI",
                        finalizada,
                        estadoOferta,
                        true,
                        Timestamp.valueOf(fecha.plusHours(numeroLote)),
                        finalizada ? Timestamp.valueOf(cierre) : null,
                        true
                );
            }
        }

        System.out.println("======================================");
        System.out.println("DATOS DEMO DEL DASHBOARD CARGADOS");
        System.out.println("8 emergencias");
        System.out.println("24 lotes");
        System.out.println("24 ofertas");
        System.out.println("======================================");
    }
}
