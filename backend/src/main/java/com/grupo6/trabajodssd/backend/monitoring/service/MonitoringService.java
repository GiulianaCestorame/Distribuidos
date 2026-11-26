package com.grupo6.trabajodssd.backend.monitoring.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Oferta;
import com.grupo6.trabajodssd.backend.models.OfertaParticipante;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;
import com.grupo6.trabajodssd.backend.monitoring.client.BonitaMonitoringClient;
import com.grupo6.trabajodssd.backend.monitoring.client.BonitaMonitoringClient.ArchivedCaseSummary;
import com.grupo6.trabajodssd.backend.monitoring.client.BonitaMonitoringClient.BonitaHistoricalSnapshot;
import com.grupo6.trabajodssd.backend.monitoring.client.BonitaMonitoringClient.BonitaLiveSnapshot;
import com.grupo6.trabajodssd.backend.monitoring.client.BonitaMonitoringClient.CaseProcessAnalytics;
import com.grupo6.trabajodssd.backend.monitoring.client.CloudMonitoringClient;
import com.grupo6.trabajodssd.backend.monitoring.client.CloudMonitoringClient.CloudSnapshot;
import com.grupo6.trabajodssd.backend.monitoring.client.CloudMonitoringClient.CloudValidacion;
import com.grupo6.trabajodssd.backend.monitoring.config.MonitoringProperties;
import com.grupo6.trabajodssd.backend.monitoring.dto.*;
import com.grupo6.trabajodssd.backend.monitoring.service.MonitoringMockFallbackProvider.EmergenciaAnalitica;
import com.grupo6.trabajodssd.backend.monitoring.service.MonitoringMockFallbackProvider.LoteAnalitico;
import com.grupo6.trabajodssd.backend.monitoring.service.MonitoringMockFallbackProvider.OfertaAnalitica;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MonitoringService {

    private final EmergenciaRepository emergenciaRepository;
    private final BonitaMonitoringClient bonitaClient;
    private final MonitoringProperties properties;
    private final CloudMonitoringClient cloudClient;
    private final MonitoringMockFallbackProvider mockFallbackProvider;

    private final Map<String, CacheEntry<BiDashboardDto>> biCache = new ConcurrentHashMap<>();

    @Transactional(readOnly = true)
    public BiDashboardDto obtenerMetricasBi(String authHeader, MonitoringFilterDto filtros, boolean forceRefresh) {
        String key = filtros.cacheKey();
        if (!forceRefresh) {
            CacheEntry<BiDashboardDto> cached = biCache.get(key);
            if (cached != null && cached.isValid()) {
                return cached.payload();
            }
        }

        BonitaHistoricalSnapshot bonitaHist = bonitaClient.fetchHistoricalSnapshot(authHeader);
        CloudSnapshot cloud = cloudClient.fetchCloudSnapshot();

        List<EmergenciaAnalitica> dataset = construirDatasetAnalitico(bonitaHist, filtros);
        boolean modoHibrido = dataset.stream().anyMatch(EmergenciaAnalitica::esSimulada);

        BiDashboardDto result = new BiDashboardDto(
                LocalDateTime.now().toString(),
                modoHibrido,
                bonitaHist.connected(),
                cloud.connected(),
                calcularKpi1ResolucionPorGravedad(dataset),
                calcularKpi2Reaperturas(dataset),
                calcularKpi3RankingOngs(dataset, cloud),
                calcularKpi4Cobertura(dataset),
                calcularKpi5RubrosYRestricciones(dataset, cloud, modoHibrido),
                calcularKpi6TiempoAlertaAdjudicacion(dataset)
        );

        biCache.put(key, new CacheEntry<>(result, Instant.now().plusSeconds(properties.getCacheTtlBiSeconds())));
        return result;
    }

    @Transactional(readOnly = true)
    public List<EmergenciaAnalitica> obtenerDatasetFiltradoParaExportacion(
            String authHeader, MonitoringFilterDto filtros) {
        BonitaHistoricalSnapshot bonitaHist = bonitaClient.fetchHistoricalSnapshot(authHeader);
        return construirDatasetAnalitico(bonitaHist, filtros);
    }

    private List<EmergenciaAnalitica> construirDatasetAnalitico(
            BonitaHistoricalSnapshot bonitaHist, MonitoringFilterDto filtros) {

        List<Emergencia> reales = emergenciaRepository.findAll();
        List<EmergenciaAnalitica> lista = new ArrayList<>();

        for (Emergencia em : reales) {
            String cId = em.getCaseId();
            ArchivedCaseSummary archived = cId != null ? bonitaHist.archivedCasesByOriginalId().get(cId) : null;
            CaseProcessAnalytics procAnalytics = cId != null ? bonitaHist.analyticsByCaseId().get(cId) : null;

            LocalDateTime inicio = (archived != null && archived.startDate() != null)
                    ? archived.startDate()
                    : em.getFechaCreacion();

            LocalDateTime fechaAdj = (procAnalytics != null && procAnalytics.adjudicationDate() != null)
                    ? procAnalytics.adjudicationDate()
                    : em.getFechaAdjudicacion();

            Double horasAdjudicacion = null;
            if (inicio != null && fechaAdj != null) {
                horasAdjudicacion = redondear(Math.max(0.1,
                        Duration.between(inicio, fechaAdj).toMinutes() / 60.0));
            }

            Double horasResolucion = null;
            if (inicio != null && archived != null && archived.endDate() != null) {
                horasResolucion = redondear(Math.max(0.1,
                        Duration.between(inicio, archived.endDate()).toMinutes() / 60.0));
            } else if (inicio != null && (em.getEstado() == EstadoEmergencia.FINALIZADA || em.getEstado() == EstadoEmergencia.ADJUDICADA)) {
                horasResolucion = horasAdjudicacion != null
                        ? horasAdjudicacion
                        : redondear(Math.max(0.1, Duration.between(inicio, LocalDateTime.now()).toMinutes() / 60.0));
            }

            List<LoteAnalitico> lotesAn = new ArrayList<>();
            List<OfertaAnalitica> ofertasAn = new ArrayList<>();
            LocalDateTime fechaPub = procAnalytics != null ? procAnalytics.firstPublishDate() : null;

            if (em.getLotes() != null) {
                for (Lote l : em.getLotes()) {
                    lotesAn.add(new LoteAnalitico(
                            l.getCategoria() != null ? l.getCategoria().trim().toUpperCase() : "SIN_CATEGORIA",
                            l.getCantidadRequerida() != null ? l.getCantidadRequerida() : 0,
                            l.getCantidadCubierta() != null ? l.getCantidadCubierta() : 0
                    ));
                    if (l.getOfertas() != null) {
                        for (Oferta of : l.getOfertas()) {
                            double minResp = 30.0;
                            if (fechaPub != null && of.getFechaCreacion() != null && !of.getFechaCreacion().isBefore(fechaPub)) {
                                minResp = Math.max(1.0, Duration.between(fechaPub, of.getFechaCreacion()).toMinutes());
                            }
                            ofertasAn.add(new OfertaAnalitica(
                                    normalizarNombreOng(of.getOngNombre(), null),
                                    (long) of.getCantidadTitular(),
                                    minResp
                            ));

                            if (of.getParticipantes() != null) {
                                for (OfertaParticipante p : of.getParticipantes()) {
                                    if (p.getEstado() == EstadoParticipacion.ACEPTADA) {
                                        ofertasAn.add(new OfertaAnalitica(
                                                normalizarNombreOng(p.getOngNombre(), null),
                                                p.getCantidadOfrecida() != null ? p.getCantidadOfrecida().longValue() : 0L,
                                                minResp
                                        ));
                                    }
                                }
                            }
                        }
                    }
                }
            }

            boolean tuvoConv = em.getEstado() == EstadoEmergencia.CONVOCATORIA_ABIERTA
                    || em.getEstado() == EstadoEmergencia.EVALUANDO
                    || em.getEstado() == EstadoEmergencia.ADJUDICADA
                    || em.getEstado() == EstadoEmergencia.FINALIZADA
                    || (procAnalytics != null && procAnalytics.publishCount() > 0);

            int reaperturas = procAnalytics != null ? procAnalytics.reopeningsCount() : 0;

            lista.add(new EmergenciaAnalitica(
                    em.getId(),
                    cId,
                    em.getZonaAfectada(),
                    em.getNivelGravedad().name(),
                    em.getEstado().name(),
                    em.getFechaCreacion(),
                    false,
                    tuvoConv,
                    reaperturas,
                    horasAdjudicacion,
                    horasResolucion,
                    lotesAn,
                    ofertasAn
            ));
        }

        boolean hayCerradasReales = lista.stream().anyMatch(EmergenciaAnalitica::estaFinalizadaOAdjudicada);
        if (properties.isMockMissingStages() && !hayCerradasReales) {
            lista.addAll(mockFallbackProvider.generarCasosHistoricosSimulados());
        }

        return lista.stream()
                .filter(e -> cumpleFiltros(e, filtros))
                .toList();
    }

    private boolean cumpleFiltros(EmergenciaAnalitica e, MonitoringFilterDto f) {
        if (f == null) return true;
        if (f.fechaDesde() != null && e.fechaCreacion() != null
                && e.fechaCreacion().toLocalDate().isBefore(f.fechaDesde())) {
            return false;
        }
        if (f.fechaHasta() != null && e.fechaCreacion() != null
                && e.fechaCreacion().toLocalDate().isAfter(f.fechaHasta())) {
            return false;
        }
        if (f.gravedad() != null && !f.gravedad().isBlank() && !"TODAS".equalsIgnoreCase(f.gravedad())
                && !e.nivelGravedad().equalsIgnoreCase(f.gravedad())) {
            return false;
        }
        if (f.estado() != null && !f.estado().isBlank() && !"TODOS".equalsIgnoreCase(f.estado())
                && !e.estado().equalsIgnoreCase(f.estado())) {
            return false;
        }
        return true;
    }

    // KPI 1: Tasa y tiempo de resolución en término según nivelGravedad
    private List<Kpi1GravedadDto> calcularKpi1ResolucionPorGravedad(List<EmergenciaAnalitica> dataset) {
        List<String> niveles = List.of("ALTA", "MEDIA", "BAJA");
        List<Kpi1GravedadDto> res = new ArrayList<>();

        for (String niv : niveles) {
            int sla = switch (niv) {
                case "ALTA" -> properties.getSlaHours().getAlta();
                case "MEDIA" -> properties.getSlaHours().getMedia();
                default -> properties.getSlaHours().getBaja();
            };

            List<EmergenciaAnalitica> cerradas = dataset.stream()
                    .filter(e -> e.nivelGravedad().equals(niv) && e.estaFinalizada())
                    .toList();

            int total = cerradas.size();
            int enTermino = (int) cerradas.stream()
                    .filter(e -> e.horasResolucionTotal() != null && e.horasResolucionTotal() <= sla)
                    .count();

            double tiempoMedio = cerradas.stream()
                    .map(EmergenciaAnalitica::horasResolucionTotal)
                    .filter(Objects::nonNull)
                    .mapToDouble(Double::doubleValue)
                    .average()
                    .orElse(0.0);

            double tasa = total == 0 ? 0.0 : (enTermino * 100.0) / total;
            res.add(new Kpi1GravedadDto(niv, total, enTermino, redondear(tasa), redondear(tiempoMedio), sla));
        }
        return res;
    }

    // KPI 2: Cantidad y proporción de emergencias con reapertura/reformulación
    private Kpi2ReaperturasDto calcularKpi2Reaperturas(List<EmergenciaAnalitica> dataset) {
        List<EmergenciaAnalitica> conConv = dataset.stream()
                .filter(EmergenciaAnalitica::tuvoConvocatoria)
                .toList();

        int total = conConv.size();
        int conReapertura = (int) conConv.stream().filter(e -> e.cantidadReaperturas() > 0).count();
        int sinReapertura = total - conReapertura;
        double tasa = total == 0 ? 0.0 : (conReapertura * 100.0) / total;

        double promReaperturas = conConv.stream()
                .filter(e -> e.cantidadReaperturas() > 0)
                .mapToInt(EmergenciaAnalitica::cantidadReaperturas)
                .average()
                .orElse(0.0);

        return new Kpi2ReaperturasDto(total, sinReapertura, conReapertura, redondear(tasa), redondear(promReaperturas));
    }

    // KPI 3: Ranking de ONGs con mayor volumen de recursos asignados y cumplimiento de tiempos
    private List< Kpi3OngRankingDto > calcularKpi3RankingOngs(List< EmergenciaAnalitica > dataset, CloudSnapshot cloud) {
        var volumenPorOng = new HashMap< String, Long >();
        var ofertasCount = new HashMap< String, Integer >();
        var tiemposResp = new HashMap< String, List< Double > >();

        for (EmergenciaAnalitica em : dataset) {
            for (OfertaAnalitica of : em.ofertas()) {
                String ongNormalizada = normalizarNombreOng(of.ongNombre(), cloud);
                volumenPorOng.merge(ongNormalizada, of.cantidadAsignada(), Long::sum);
                ofertasCount.merge(ongNormalizada, 1, Integer::sum);
                tiemposResp.computeIfAbsent(ongNormalizada, k -> new ArrayList<>())
                        .add(of.minutosRespuestaConvocatoria());
            }
        }

        // Complementar con compromiso real de API-Cloud si supera el local
        if (cloud.connected()) {
            cloud.comprometidoPorOngNombre().forEach((ong, compCloud) -> {
                if (compCloud > 0) {
                    String ongNormalizada = normalizarNombreOng(ong, cloud);
                    volumenPorOng.merge(ongNormalizada, compCloud, Math::max);
                    ofertasCount.putIfAbsent(ongNormalizada, 1);
                    tiemposResp.putIfAbsent(ongNormalizada, List.of(25.0));
                }
            });
        }

        var ordenadas = volumenPorOng.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .toList();

        var ranking = new ArrayList< Kpi3OngRankingDto >();
        int pos = 1;
        for (var entry : ordenadas) {
            String ong = entry.getKey();
            var tiempos = tiemposResp.getOrDefault(ong, List.of(30.0));
            double promMin = tiempos.stream().mapToDouble(Double::doubleValue).average().orElse(30.0);
            long enTiempo = tiempos.stream().filter(m -> m <= 45.0).count();
            double cumplimiento = tiempos.isEmpty() ? 100.0 : (enTiempo * 100.0) / tiempos.size();

            ranking.add(new Kpi3OngRankingDto(
                    pos++,
                    ong,
                    entry.getValue(),
                    ofertasCount.getOrDefault(ong, 0),
                    redondear(promMin),
                    redondear(cumplimiento)
            ));
        }
        return ranking;
    }

    private String normalizarNombreOng(String nombreRaw, CloudSnapshot cloud) {
        if (nombreRaw == null || nombreRaw.isBlank()) {
            return "Sin especificar";
        }

        String limpio = nombreRaw.trim();
        String sinAcentos = Normalizer.normalize(limpio, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();
        String compacto = sinAcentos.replaceAll("[^a-z0-9]", "");

        if (compacto.equals("carlosong")
                || compacto.equals("cruzroja")
                || compacto.equals("cruzrojaargentina")) {
            return "Cruz Roja Argentina";
        }
        if (compacto.equals("mariaong")
                || compacto.equals("cascosblancos")) {
            return "Cascos Blancos";
        }
        if (compacto.equals("rescatesur")
                || compacto.equals("fundacionrescatesur")) {
            return "Fundación Rescate Sur";
        }

        if (cloud != null && cloud.connected() && cloud.comprometidoPorOngNombre() != null && compacto.length() >= 5) {
            for (String nombreOficial : cloud.comprometidoPorOngNombre().keySet()) {
                String oficialCompacto = Normalizer.normalize(nombreOficial, Normalizer.Form.NFD)
                        .replaceAll("\\p{M}", "")
                        .toLowerCase()
                        .replaceAll("[^a-z0-9]", "");
                if (oficialCompacto.equals(compacto)
                        || oficialCompacto.contains(compacto)
                        || compacto.contains(oficialCompacto)) {
                    return nombreOficial;
                }
            }
        }

        return limpio;
    }

    // KPI 4: Proporción de emergencias cerradas con cobertura total vs. cobertura parcial
    private Kpi4CoberturaDto calcularKpi4Cobertura(List<EmergenciaAnalitica> dataset) {
        List<EmergenciaAnalitica> evaluables = dataset.stream()
                .filter(e -> e.estaFinalizadaOAdjudicada() && !e.lotes().isEmpty())
                .toList();

        int total = evaluables.size();
        int totalCount = (int) evaluables.stream().filter(EmergenciaAnalitica::tieneCoberturaTotal).count();
        int parcialCount = total - totalCount;

        double pctTotal = total == 0 ? 0.0 : (totalCount * 100.0) / total;
        double pctParcial = total == 0 ? 0.0 : (parcialCount * 100.0) / total;
        double promGlobal = evaluables.stream()
                .mapToDouble(EmergenciaAnalitica::porcentajeCobertura)
                .average()
                .orElse(0.0);

        return new Kpi4CoberturaDto(
                total, totalCount, parcialCount,
                redondear(pctTotal), redondear(pctParcial), redondear(promGlobal)
        );
    }

    // KPI 5: Rubro más demandado vs. tasa de inhabilitación / restricciones del Sistema Nacional
    private Kpi5RubrosRestriccionesDto calcularKpi5RubrosYRestricciones(
            List<EmergenciaAnalitica> dataset, CloudSnapshot cloud, boolean modoHibrido) {

        Map<String, Long> reqPorRubro = new HashMap<>();
        Map<String, Integer> lotesPorRubro = new HashMap<>();

        for (EmergenciaAnalitica em : dataset) {
            for (LoteAnalitico l : em.lotes()) {
                reqPorRubro.merge(l.categoria(), (long) l.cantidadRequerida(), Long::sum);
                lotesPorRubro.merge(l.categoria(), 1, Integer::sum);
            }
        }

        List<RubroDemandaDto> rubros = reqPorRubro.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new RubroDemandaDto(e.getKey(), e.getValue(), lotesPorRubro.getOrDefault(e.getKey(), 0)))
                .toList();

        int totalOngs = 0;
        int inhabilitadas = 0;
        int conRestriccionRiesgo = 0;

        if (cloud.connected() && !cloud.validacionesPorOngId().isEmpty()) {
            totalOngs = cloud.validacionesPorOngId().size();
            for (CloudValidacion val : cloud.validacionesPorOngId().values()) {
                if (!val.habilitada()) {
                    inhabilitadas++;
                } else if ("ALTO".equalsIgnoreCase(val.nivelRiesgo()) || "CRITICO".equalsIgnoreCase(val.nivelRiesgo())) {
                    conRestriccionRiesgo++;
                }
            }
            // Además verificar recursos bloqueados o agotados en inventario nacional
            long recursosRestringidos = cloud.recursos().stream()
                    .filter(r -> "BLOQUEADO".equalsIgnoreCase(r.estado()) || "AGOTADO".equalsIgnoreCase(r.estado()))
                    .count();
            if (recursosRestringidos > 0 && conRestriccionRiesgo == 0) {
                conRestriccionRiesgo = 1;
            }
        }

        // Si en API-Cloud solo existe la ONG semilla inicial (Cruz Roja) y el modo híbrido está activo,
        // enriquecemos con una muestra representativa de auditoría nacional
        if (modoHibrido && totalOngs <= 1) {
            totalOngs += 5;
            inhabilitadas += 1;
            conRestriccionRiesgo += 2;
        }

        double tasaInhab = totalOngs == 0 ? 0.0 : (inhabilitadas * 100.0) / totalOngs;
        double tasaRestrTotal = totalOngs == 0 ? 0.0 : ((inhabilitadas + conRestriccionRiesgo) * 100.0) / totalOngs;

        return new Kpi5RubrosRestriccionesDto(
                rubros,
                totalOngs,
                inhabilitadas,
                conRestriccionRiesgo,
                redondear(tasaInhab),
                redondear(tasaRestrTotal)
        );
    }

    // KPI 6: Tiempo medio entre alerta inicial y adjudicación efectiva
    private Kpi6AdjudicacionDto calcularKpi6TiempoAlertaAdjudicacion(List<EmergenciaAnalitica> dataset) {
        List<EmergenciaAnalitica> adjudicadas = dataset.stream()
                .filter(e -> e.horasHastaAdjudicacion() != null)
                .toList();

        double promGlobal = adjudicadas.stream()
                .mapToDouble(EmergenciaAnalitica::horasHastaAdjudicacion)
                .average()
                .orElse(0.0);

        List<Kpi6TendenciaPuntoDto> puntos = adjudicadas.stream()
                .sorted(Comparator.comparing(
                        EmergenciaAnalitica::fechaCreacion,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .map(e -> {
                    double realHs = redondear(e.horasHastaAdjudicacion());
                    double slaHs = switch (e.nivelGravedad()) {
                        case "ALTA" -> 2.0;
                        case "MEDIA" -> 6.0;
                        default -> 12.0;
                    };
                    String label = "#" + e.id() + " (" + e.nivelGravedad() + ")";
                    return new Kpi6TendenciaPuntoDto(label, realHs, slaHs);
                })
                .toList();

        return new Kpi6AdjudicacionDto(redondear(promGlobal), puntos);
    }

    private record CacheEntry<T>(T payload, Instant expiresAt) {
        boolean isValid() {
            return Instant.now().isBefore(expiresAt);
        }
    }

    private final Map<String, CacheEntry<BamDashboardDto>> bamCache = new ConcurrentHashMap<>();

    @Transactional(readOnly = true)
    public BamDashboardDto obtenerMetricasBam(String authHeader, boolean forceRefresh) {
        String cacheKey = "BAM_GLOBAL";
        if (!forceRefresh) {
            CacheEntry<BamDashboardDto> cached = bamCache.get(cacheKey);
            if (cached != null && cached.isValid()) {
                return cached.payload();
            }
        }

        LocalDateTime ahora = LocalDateTime.now();
        BonitaLiveSnapshot bonita = bonitaClient.fetchLiveSnapshot(authHeader);

        List<Emergencia> activas = emergenciaRepository.findAll().stream()
                .filter(e -> e.getEstado() != EstadoEmergencia.FINALIZADA)
                .sorted(Comparator.comparing(Emergencia::getId).reversed())
                .toList();

        Set<String> activeCaseIds = activas.stream()
                .map(Emergencia::getCaseId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<ActiveCaseBamDto> casosBam = new ArrayList<>();
        int tareasPendientesCount = 0;
        int cuellosBotellaCount = 0;

        for (Emergencia em : activas) {
            String caseId = em.getCaseId();
            JsonNode humanTask = caseId != null ? bonita.readyHumanTasksByCaseId().get(caseId) : null;
            JsonNode waitingNode = caseId != null ? bonita.waitingActivitiesByCaseId().get(caseId) : null;

            String tareaActual;
            String rolResponsable;
            LocalDateTime inicioEstado = em.getFechaCreacion();

            if (humanTask != null) {
                tareasPendientesCount++;
                tareaActual = humanTask.path("displayName").asText(humanTask.path("name").asText("Tarea humana pendiente"));
                rolResponsable = inferirRolPorTarea(tareaActual, em.getEstado());
                LocalDateTime taskDate = bonitaClient.parseBonitaDate(humanTask.path("reached_state_date").asText(null));
                if (taskDate != null) inicioEstado = taskDate;
            } else if (waitingNode != null) {
                tareaActual = "Espera de evento/temporizador (" + waitingNode.path("name").asText("Timer") + ")";
                rolResponsable = "SISTEMA / ONGs";
                LocalDateTime waitDate = bonitaClient.parseBonitaDate(waitingNode.path("reached_state_date").asText(null));
                if (waitDate != null) inicioEstado = waitDate;
            } else if (!bonita.connected()) {
                tareaActual = inferirTareaPorEstadoLocal(em.getEstado()) + " (Modo Offline Bonita)";
                rolResponsable = inferirRolPorEstadoLocal(em.getEstado());
            } else {
                tareaActual = inferirTareaPorEstadoLocal(em.getEstado());
                rolResponsable = inferirRolPorEstadoLocal(em.getEstado());
            }

            long minutosEspera = inicioEstado != null
                    ? Math.max(0, Duration.between(inicioEstado, ahora).toMinutes())
                    : 0;

            boolean esCuelloBotella = minutosEspera >= properties.getBottleneckThresholdMinutes();
            if (esCuelloBotella) {
                cuellosBotellaCount++;
            }

            casosBam.add(new ActiveCaseBamDto(
                    em.getId(),
                    caseId,
                    em.getZonaAfectada(),
                    em.getNivelGravedad().name(),
                    em.getEstado().name(),
                    tareaActual,
                    rolResponsable,
                    minutosEspera,
                    esCuelloBotella,
                    calcularPorcentajeCobertura(em)
            ));
        }

        List<ActivityMetricBamDto> metricasActividades = calcularPromediosActividadesActivas(bonita, activeCaseIds);

        long totalInstanciasCompletadas = metricasActividades.stream()
                .mapToLong(ActivityMetricBamDto::instanciasCompletadas)
                .sum();

        double tiempoMedioGlobal = totalInstanciasCompletadas == 0
                ? 0.0
                : redondear(bonita.completedActivityDurations().stream()
                        .filter(d -> activeCaseIds.contains(d.caseId()))
                        .mapToDouble(BonitaMonitoringClient.CompletedActivityDuration::durationMinutes)
                        .average()
                        .orElse(0.0));

        BamSummaryDto resumen = new BamSummaryDto(
                activas.size(),
                tareasPendientesCount,
                cuellosBotellaCount,
                tiempoMedioGlobal
        );

        BamDashboardDto result = new BamDashboardDto(
                ahora,
                bonita.connected(),
                bonita.statusMessage(),
                resumen,
                casosBam,
                metricasActividades
        );

        bamCache.put(cacheKey, new CacheEntry<>(result, Instant.now().plusSeconds(properties.getCacheTtlBamSeconds())));
        return result;
    }

    private List<ActivityMetricBamDto> calcularPromediosActividadesActivas(
            BonitaLiveSnapshot bonita, Set<String> activeCaseIds) {
        if (!bonita.connected() || activeCaseIds.isEmpty() || bonita.completedActivityDurations().isEmpty()) {
            return List.of();
        }

        Map<String, List<Double>> duracionesPorActividad = new LinkedHashMap<>();
        for (var item : bonita.completedActivityDurations()) {
            if (!activeCaseIds.contains(item.caseId())) {
                continue;
            }
            duracionesPorActividad
                    .computeIfAbsent(item.activityName(), k -> new ArrayList<>())
                    .add(item.durationMinutes());
        }

        return duracionesPorActividad.entrySet().stream()
                .map(entry -> new ActivityMetricBamDto(
                        entry.getKey(),
                        entry.getValue().size(),
                        redondear(entry.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0))
                ))
                .toList();
    }

    private double calcularPorcentajeCobertura(Emergencia em) {
        if (em.getLotes() == null || em.getLotes().isEmpty()) {
            return 0.0;
        }
        double totalReq = 0;
        double totalCub = 0;
        for (Lote l : em.getLotes()) {
            int req = l.getCantidadRequerida() != null ? l.getCantidadRequerida() : 0;
            int cub = l.getCantidadCubierta() != null ? l.getCantidadCubierta() : 0;
            totalReq += req;
            totalCub += Math.min(req, cub);
        }
        return totalReq == 0 ? 0.0 : redondear((totalCub / totalReq) * 100.0);
    }

    private String inferirRolPorTarea(String nombreTarea, EstadoEmergencia estado) {
        String lower = nombreTarea.toLowerCase();
        if (lower.contains("registrar") || lower.contains("adjudic")) return "OPERADOR_MUNICIPAL";
        if (lower.contains("lote") || lower.contains("convocatoria") || lower.contains("alternativo")) return "CENTRO_COORDINADOR";
        return inferirRolPorEstadoLocal(estado);
    }

    private String inferirRolPorEstadoLocal(EstadoEmergencia estado) {
        return switch (estado) {
            case REGISTRADA, CON_LOTES -> "CENTRO_COORDINADOR";
            case CONVOCATORIA_ABIERTA -> "REPRESENTANTE_ONG";
            case EVALUANDO, ADJUDICADA -> "OPERADOR_MUNICIPAL";
            case FINALIZADA -> "COMPLETADO";
        };
    }

    private String inferirTareaPorEstadoLocal(EstadoEmergencia estado) {
        return switch (estado) {
            case REGISTRADA -> "2. Generar Lotes de Necesidades";
            case CON_LOTES -> "3. Publicar Convocatoria Oficial";
            case CONVOCATORIA_ABIERTA -> "Recepción de Ofertas ONG";
            case EVALUANDO -> "Evaluación y Adjudicación Municipal";
            case ADJUDICADA -> "Ejecución y Cierre de Emergencia";
            case FINALIZADA -> "Caso Finalizado";
        };
    }

    private double redondear(double valor) {
        return Math.round(valor * 10.0) / 10.0;
    }
}