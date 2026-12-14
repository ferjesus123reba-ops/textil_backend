package com.textil.asistente.config;

import com.textil.asistente.model.*;
import com.textil.asistente.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;

/**
 * Siempre carga los roles (niveles de acceso) y los sinonimos del rubro, y un usuario inicial de Gerencia.
 * Los datos de ejemplo (procedimientos, matriz, pedidos, usuarios demo, burbujas y mensajes) solo se cargan con
 * app.datos.ejemplo=true (variable DATOS_EJEMPLO); asi se usan en las pruebas y en el perfil demo.
 * Sin conexion a sistemas reales: todo lo de aqui es ficticio.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatosSimulados implements CommandLineRunner {

    public static final String CLAVE_DEMO = "Textil2026!";
    private static final String[] ETAPAS = {"Tejeduría", "Tintorería", "Corte", "Costura", "Acabados", "Empaque"};

    private final RolRepository rolRepo;
    private final UsuarioRepository usuarioRepo;
    private final FuenteRepository fuenteRepo;
    private final ProcedimientoRepository procRepo;
    private final PedidoRepository pedidoRepo;
    private final MatrizResponsabilidadRepository matrizRepo;
    private final SinonimoRepository sinonimoRepo;
    private final BurbujaRepository burbujaRepo;
    private final BurbujaConexionRepository conexionRepo;
    private final MensajeRepository mensajeRepo;
    private final PasswordEncoder encoder;

    /** true: carga procedimientos, matriz, pedidos, usuarios demo, burbujas y mensajes de ejemplo. false (por defecto): nada de eso. */
    @Value("${app.datos.ejemplo:false}")
    private boolean datosEjemplo;
    @Value("${app.admin.usuario:admin}")
    private String adminUsuario;
    @Value("${app.admin.clave:" + CLAVE_DEMO + "}")
    private String adminClave;
    @Value("${app.admin.email:admin@textildelvalle.pe}")
    private String adminEmail;

    @Override
    @Transactional
    public void run(String... args) {
        if (rolRepo.count() == 0) {
            // Configuracion minima del sistema: niveles de acceso y vocabulario del rubro para el motor NLP.
            roles();
            sinonimos();
        }
        Map<String, Rol> roles = new HashMap<>();
        rolRepo.findAll().forEach(r -> roles.put(r.getCodigo(), r));
        if (datosEjemplo) {
            if (procRepo.count() == 0) {
                procedimientos();
                matriz();
                pedidos();
            }
            if (usuarioRepo.findByUsername("rsanchez").isEmpty()) {
                usuarios(roles);
                tableros();
            }
            log.info("Datos de ejemplo activos (DATOS_EJEMPLO=true). Clave de los usuarios demo: {}", CLAVE_DEMO);
        } else if (usuarioRepo.count() == 0) {
            // Sin datos de ejemplo hace falta un usuario de Gerencia para aprobar los registros de nivel alto.
            usuarioRepo.save(Usuario.builder().username(adminUsuario).nombres("Administrador").apellidos("Gerencia")
                    .apodo(adminUsuario).email(adminEmail).area("Gerencia").rol(roles.get(Rol.GERENCIA))
                    .password(encoder.encode(adminClave)).activo(true).build());
            log.info("Usuario inicial de Gerencia creado: {} (define otra clave con ADMIN_CLAVE)", adminUsuario);
        }
    }

    private Map<String, Rol> roles() {
        Map<String, Rol> m = new HashMap<>();
        for (Rol r : List.of(
                Rol.builder().codigo(Rol.GERENCIA).nombre("Gerencia").nivel(1).build(),
                Rol.builder().codigo(Rol.PLANEAMIENTO).nombre("Planeamiento").nivel(2).build(),
                Rol.builder().codigo(Rol.SUPERVISOR).nombre("Supervisor").nivel(3).build(),
                Rol.builder().codigo(Rol.OPERARIO).nombre("Operario").nivel(4).build())) {
            m.put(r.getCodigo(), rolRepo.save(r));
        }
        return m;
    }

    private void usuarios(Map<String, Rol> r) {
        String clave = encoder.encode(CLAVE_DEMO);
        Object[][] datos = {
                {"jquispe", "Juan", "Quispe Huamán", "juan", "jquispe@textildelvalle.pe", "987654321", "Costura", Rol.OPERARIO},
                {"mflores", "María", "Flores Ccahua", "mary", "mflores@textildelvalle.pe", "987654322", "Tintorería", Rol.OPERARIO},
                {"rsanchez", "Rosa", "Sánchez Paredes", "rosa", "rsanchez@textildelvalle.pe", "987654323", "Costura", Rol.SUPERVISOR},
                {"lperez", "Luis", "Pérez Rojas", "perez", "lperez@textildelvalle.pe", "987654324", "Planeamiento", Rol.PLANEAMIENTO},
                {"mlujan", "Mónica", "Luján Torres", "monica", "mlujan@textildelvalle.pe", "987654325", "Gerencia", Rol.GERENCIA},
        };
        for (Object[] d : datos) {
            usuarioRepo.save(Usuario.builder().username((String) d[0]).nombres((String) d[1]).apellidos((String) d[2])
                    .apodo((String) d[3]).email((String) d[4]).celular((String) d[5]).area((String) d[6])
                    .rol(r.get((String) d[7])).password(clave).activo(true).build());
        }
    }

    private void sinonimos() {
        String[][] s = {
                {"tenido", "tintoreria"}, {"tenir", "tintoreria"}, {"tinte", "tintoreria"}, {"tintura", "tintoreria"},
                {"teñido", "tintoreria"}, {"tenidos", "tintoreria"},
                {"tejido", "tejeduria"}, {"tejer", "tejeduria"}, {"tejedora", "tejeduria"}, {"circular", "tejeduria"},
                {"cortar", "corte"}, {"cortadora", "corte"}, {"coser", "costura"}, {"costurera", "costura"},
                {"remalladora", "costura"}, {"recta", "costura"}, {"empacar", "empaque"}, {"embalaje", "empaque"},
                {"embalar", "empaque"}, {"caja", "empaque"}, {"planchar", "planchado"}, {"plancha", "planchado"},
                {"vaporizar", "planchado"}, {"rompio", "rotura"}, {"roto", "rotura"}, {"rota", "rotura"},
                {"quebro", "rotura"}, {"partio", "rotura"}, {"malogro", "falla"}, {"malogrado", "falla"},
                {"malograda", "falla"}, {"averia", "falla"}, {"averiada", "falla"}, {"fallo", "falla"},
                {"funciona", "falla"}, {"derramo", "derrame"}, {"manchada", "mancha"}, {"manchado", "mancha"},
                {"tono", "color"}, {"lavar", "limpieza"}, {"limpiar", "limpieza"}, {"lavado", "limpieza"},
                {"epp", "proteccion"}, {"guante", "proteccion"}, {"casco", "proteccion"}, {"lentes", "proteccion"},
                {"herido", "accidente"}, {"herida", "accidente"}, {"lesion", "accidente"}, {"corto", "corte"},
                {"luz", "energia"}, {"electricidad", "energia"}, {"apagon", "energia"}, {"avio", "insumo"},
                {"avios", "insumo"}, {"hilo", "hilado"}, {"cono", "hilado"}, {"etiqueta", "etiquetado"},
                {"etiquetar", "etiquetado"}, {"rotulo", "etiquetado"}, {"medida", "medida"}, {"talla", "medida"},
                {"aql", "calidad"}, {"inspeccionar", "inspeccion"}, {"revisar", "inspeccion"}, {"revision", "inspeccion"},
                {"plancho", "planchado"}, {"armo", "armado"}, {"armar", "armado"}, {"etiqueto", "etiquetado"},
                {"inspecciono", "inspeccion"}, {"reviso", "inspeccion"}, {"controlo", "control"}, {"controlar", "control"},
                {"lavo", "limpieza"}, {"limpio", "limpieza"}, {"preparo", "preparacion"}, {"preparar", "preparacion"},
                {"cambiar", "cambio"}, {"cambio", "cambio"}, {"retrasado", "retraso"}, {"atrasado", "retraso"},
                {"fallando", "falla"}, {"tiendo", "tendido"}, {"tender", "tendido"}, {"empaco", "empaque"},
                {"atascada", "atasco"}, {"atascado", "atasco"}, {"atoro", "atasco"},
        };
        // Se guarda el termino sin tildes y sin repetir: MySQL (utf8mb4_0900_ai_ci) trata "teñido" y "tenido"
        // como el mismo valor y la restriccion unica fallaria. El Normalizador quita tildes antes de buscar.
        Map<String, String> unicos = new java.util.LinkedHashMap<>();
        for (String[] p : s) unicos.putIfAbsent(sinTildes(p[0]), sinTildes(p[1]));
        unicos.forEach((termino, equivalente) -> sinonimoRepo.save(new Sinonimo(termino, equivalente)));
    }

    static String sinTildes(String texto) {
        return java.text.Normalizer.normalize(texto.toLowerCase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private Fuente fuente(String nombre, String tipo, String version, LocalDate fecha) {
        return fuenteRepo.save(Fuente.builder().nombre(nombre).tipo(tipo).version(version).fechaVigencia(fecha).build());
    }

    private void proc(String codigo, String titulo, String proceso, String resumen, String pasos, String claves,
                      int nivelAcceso, String version, LocalDate fecha) {
        Fuente f = fuente("Instructivo " + codigo + " - " + titulo, "INSTRUCTIVO", version, fecha);
        procRepo.save(Procedimiento.builder().codigo(codigo).titulo(titulo).proceso(proceso).resumen(resumen)
                .pasos(pasos).palabrasClave(claves).nivelAcceso(nivelAcceso).fuente(f).build());
    }

    private void procedimientos() {
        proc("PRO-TEJ-01", "Cambio de cono de hilado en máquina circular", "Tejeduría",
                "Cómo reemplazar un cono de hilado agotado sin detener la producción ni generar huecos en la tela.",
                "Verifica en la orden el título y lote del hilado.\nColoca el cono nuevo en la fileta junto al agotado.\nAnuda la punta del hilo nuevo con nudo de tejedor.\nPasa el hilo por guías, tensor y alimentador positivo.\nRevisa la tela en las 3 vueltas siguientes y anota el cambio en la hoja de control.",
                "cono hilado hilo cambio fileta maquina circular tejer agotado", 4, "2.0", LocalDate.of(2026, 8, 1));
        proc("PRO-TEJ-02", "Inspección de tela cruda", "Tejeduría",
                "Revisión de cada rollo de tela cruda antes de enviarlo a tintorería.",
                "Pesa el rollo y registra el peso en la etiqueta.\nPasa la tela por la revisadora con luz de inspección.\nMarca huecos, barrado, contaminación y agujas rotas.\nClasifica el rollo: primera, segunda o reproceso.\nSi hay más de 4 defectos por cada 100 m, avisa al supervisor.",
                "inspeccion revisar tela cruda rollo defecto hueco barrado calidad", 4, "1.4", LocalDate.of(2026, 7, 15));
        proc("PRO-TIN-01", "Preparación del baño de teñido reactivo", "Tintorería",
                "Preparación de colorantes y auxiliares para teñido de algodón con colorantes reactivos.",
                "Confirma la receta y el lote en la orden de teñido.\nUsa el EPP completo: guantes de nitrilo, lentes y mascarilla.\nPesa colorantes en la balanza calibrada del laboratorio de cocina de colores.\nDisuelve con agua a 40 °C y agrega sal y álcali en el orden de la receta.\nVerifica el pH (10.5 a 11) antes de cargar la máquina.\nRegistra cantidades reales en la hoja de proceso.",
                "baño tenido reactivo colorante receta preparar sal alcali ph algodon tintoreria", 4, "2.1", LocalDate.of(2026, 9, 15));
        proc("PRO-TIN-02", "Limpieza de máquina de teñido entre lotes", "Tintorería",
                "Limpieza de la máquina jet entre lotes para evitar contaminación de color.",
                "Descarga la tela y drena el baño completamente.\nLlena con agua y agrega detergente y soda según tabla.\nCalienta a 90 °C y circula 20 minutos.\nDrena, enjuaga dos veces con agua fría.\nRevisa filtros y toberas; retira pelusa.\nRegistra la limpieza en la bitácora de la máquina.",
                "limpieza lavar maquina jet tintoreria lote color contaminacion filtro", 4, "1.2", LocalDate.of(2026, 6, 10));
        proc("PRO-COR-01", "Tendido y corte de tela", "Corte",
                "Tendido de capas y corte con cortadora vertical según el trazo.",
                "Verifica ancho, tono y lote de los rollos antes de tender.\nTiende las capas sin tensión, alineando un orillo.\nColoca el trazo y fíjalo con pesas.\nCorta con cortadora vertical usando guante de malla.\nNumera y agrupa las piezas por talla y paquete.",
                "tendido corte cortadora vertical trazo capas tela guante malla", 4, "3.0", LocalDate.of(2026, 10, 5));
        proc("PRO-COR-02", "Control de piezas cortadas y habilitado", "Corte",
                "Revisión de medidas y habilitado de piezas antes de enviarlas a costura.",
                "Toma 5 piezas al azar por paquete y mide contra la ficha técnica.\nTolerancia: ±0.5 cm.\nSi está fuera de medida, separa el paquete y avisa al Jefe de Corte.\nHabilita avíos (etiquetas, entretelas) por paquete.\nEntrega a costura con la hoja de paquete firmada.",
                "control piezas medida habilitado avios ficha tecnica corte paquete tolerancia", 4, "1.1", LocalDate.of(2026, 10, 5));
        proc("PRO-COS-01", "Cambio de aguja en máquina de costura", "Costura",
                "Cambio seguro de aguja en remalladora o recta, y control de fragmentos.",
                "Apaga la máquina y espera que el motor se detenga.\nRetira la aguja dañada con el destornillador del kit.\nSi la aguja se rompió, recupera todos los fragmentos.\nEntrega la aguja y fragmentos al supervisor para el registro de agujas.\nColoca la aguja nueva del mismo número, con la ranura hacia el frente.\nPrueba en retazo antes de continuar con la prenda.",
                "aguja cambio cambiar remalladora recta costura fragmento maquina coser", 4, "2.3", LocalDate.of(2026, 11, 2));
        proc("PRO-COS-02", "Control de calidad en línea de costura", "Costura",
                "Auditoría en línea con muestreo AQL 2.5 para detectar defectos de confección.",
                "Cada hora toma la muestra según la tabla AQL 2.5.\nRevisa costuras, puntadas por pulgada y simetría.\nRegistra defectos en la hoja de auditoría.\nSi el lote supera el límite de defectos, retenlo y avisa al supervisor.",
                "control calidad aql auditoria linea costura defecto muestreo puntada", 4, "1.0", LocalDate.of(2026, 5, 20));
        proc("PRO-ACA-01", "Planchado y vaporizado de prendas", "Acabados",
                "Planchado con vapor según el tipo de tejido.",
                "Revisa la etiqueta de composición y la temperatura indicada.\nVaporiza la prenda sin apoyar la plancha en estampados.\nUsa la horma correspondiente a la talla.\nDeja enfriar 30 segundos antes de doblar.",
                "planchado plancha vaporizado vapor prenda acabado temperatura horma", 4, "1.3", LocalDate.of(2026, 4, 12));
        proc("PRO-ACA-02", "Inspección final de prendas", "Acabados",
                "Inspección al 100% antes del empaque.",
                "Revisa medidas en 3 puntos según la ficha.\nBusca manchas, hilos sueltos y defectos de costura.\nSepara prendas de segunda en el carro rojo.\nRegistra el resultado por paquete.",
                "inspeccion final prenda medidas mancha hilos sueltos acabado calidad", 4, "1.5", LocalDate.of(2026, 9, 1));
        proc("PRO-EMP-01", "Etiquetado y empaque según ficha del cliente", "Empaque",
                "Colocación de etiquetas, tags y bolsas según la ficha de empaque del cliente.",
                "Revisa la ficha de empaque del pedido.\nColoca tag de precio y etiqueta de talla en la posición indicada.\nDobla la prenda con la plantilla del cliente.\nEmbolsa y sella con sticker de talla y código de barras.",
                "etiquetado etiqueta tag empaque bolsa ficha cliente doblado codigo barras", 4, "2.0", LocalDate.of(2026, 10, 20));
        proc("PRO-EMP-02", "Armado de cajas y packing list", "Empaque",
                "Armado de cajas de exportación y emisión del packing list.",
                "Arma la caja con el surtido de tallas de la ficha.\nPesa la caja y anota el peso bruto.\nRotula con número de caja, pedido y destino.\nRegistra la caja en el packing list del pedido.",
                "caja cajas packing list empaque exportacion surtido rotulo peso", 4, "1.2", LocalDate.of(2026, 10, 20));
        proc("PRO-SEG-01", "Uso de EPP y bloqueo de máquina (LOTO)", "Seguridad",
                "Equipo de protección personal y bloqueo de energía antes de reparar o limpiar una máquina.",
                "Usa siempre tapones auditivos y zapatos de seguridad en planta.\nAntes de intervenir una máquina, apágala y coloca tu candado y tarjeta.\nVerifica energía cero intentando encenderla.\nSolo quien colocó el candado puede retirarlo.",
                "epp proteccion seguridad bloqueo loto candado tarjeta energia maquina", 4, "3.1", LocalDate.of(2026, 3, 1));
        proc("PRO-PLA-01", "Reprogramación de pedidos en el plan maestro", "Planeamiento",
                "Criterios para mover un pedido en el plan maestro de producción (uso restringido).",
                "Evalúa fecha de entrega, penalidades y capacidad por etapa.\nSimula el impacto en los pedidos afectados.\nObtén aprobación de Gerencia si se mueve un pedido con penalidad.\nComunica el nuevo plan a supervisores.",
                "reprogramacion plan maestro pedido capacidad penalidad prioridad planeamiento", 2, "1.0", LocalDate.of(2026, 11, 15));
    }

    private void matriz() {
        Fuente f = fuente("Matriz de responsabilidades ante incidencias", "MATRIZ", "1.3", LocalDate.of(2026, 10, 1));
        Object[][] m = {
                {"Rotura de aguja", "Costura", "aguja rotura fragmento remalladora recta costura", "MEDIA", "Jefe de Mantenimiento", "Supervisor de Costura", "Anexo 214", "Apaga la máquina y guarda todos los fragmentos de la aguja."},
                {"Falla de máquina de coser", "Costura", "maquina costura falla atasco motor puntada", "MEDIA", "Mecánico de línea", "Jefe de Mantenimiento", "Anexo 215", "Apaga la máquina y coloca la tarjeta de fuera de servicio."},
                {"Falla de máquina circular", "Tejeduría", "maquina tejeduria falla aguja hueco detenida", "MEDIA", "Técnico de Tejeduría", "Jefe de Mantenimiento", "Anexo 120", "Detén la máquina con el pulsador y marca el rollo afectado."},
                {"Tono o mancha fuera de estándar", "Tintorería", "tono color mancha diferencia lote tintoreria reproceso", "ALTA", "Jefe de Tintorería", "Jefe de Calidad", "Anexo 310", "Separa el lote y no lo envíes a corte."},
                {"Derrame o fuga de químicos", "Tintorería", "derrame fuga quimico colorante soda insumo", "ALTA", "Supervisor de Seguridad y Salud", "Jefe de Planta", "Anexo 100 (emergencias)", "Aléjate de la zona, avisa y usa el kit antiderrame solo si estás capacitado."},
                {"Pieza cortada fuera de medida", "Corte", "medida corte pieza tolerancia trazo", "MEDIA", "Jefe de Corte", "Jefe de Calidad", "Anexo 410", "Separa el paquete y no lo envíes a costura."},
                {"Falta de insumos o avíos", "Planeamiento", "insumo falta faltante hilado etiquetado bolsa stock almacen", "MEDIA", "Analista de Planeamiento", "Jefe de Planeamiento", "Anexo 520", "Indica el pedido y la cantidad faltante."},
                {"Retraso de pedido", "Planeamiento", "retraso pedido atraso demora entrega fecha", "MEDIA", "Jefe de Planeamiento", "Gerencia de Operaciones", "Anexo 500", "Indica el código del pedido y la causa del retraso."},
                {"Accidente o lesión", "Seguridad", "accidente corte mano herida golpe lesion", "ALTA", "Supervisor de Seguridad y Salud", "Jefe de Planta", "Anexo 100 (emergencias)", "Pide ayuda, no muevas al herido si no es necesario y llama al tópico."},
                {"Corte de energía eléctrica", "Mantenimiento", "energia electrica corte apagon tablero", "ALTA", "Electricista de turno", "Jefe de Mantenimiento", "Anexo 216", "No reinicies máquinas hasta que el electricista lo autorice."},
                {"Error en etiquetado o empaque", "Empaque", "etiquetado error empaque talla codigo barras ficha", "BAJA", "Supervisor de Empaque", "Jefe de Calidad", "Anexo 610", "Retén las cajas afectadas y revisa la ficha del cliente."},
        };
        for (Object[] r : m) {
            matrizRepo.save(MatrizResponsabilidad.builder().tipoIncidencia((String) r[0]).proceso((String) r[1])
                    .palabrasClave((String) r[2]).criticidad((String) r[3]).rolResponsable((String) r[4])
                    .rolEscalamiento((String) r[5]).contacto((String) r[6]).accionInmediata((String) r[7])
                    .fuente(f).build());
        }
    }

    private void pedidos() {
        Fuente f = fuente("ERP simulado - Módulo de Producción (corte 08:00)", "SISTEMA", "2026.12.14",
                LocalDate.of(2026, 12, 14));
        // codigo, cliente, producto, cantidad, monto, dias para entrega, etapa actual (0-5, 6=terminado), avance etapa, retrasado, ubicacion
        Object[][] p = {
                {"PED-2026-0001", "NorthWear Inc.", "Polo jersey 30/1 algodón pima", 4800, "38400.00", 3, 6, 100, false, "Almacén de producto terminado"},
                {"PED-2026-0002", "Andes Kids", "Body bebé interlock", 6000, "27000.00", 6, 5, 70, false, "Planta 3 - Empaque línea 1"},
                {"PED-2026-0003", "NorthWear Inc.", "Polo piqué manga corta", 3500, "31500.00", 12, 3, 60, false, "Planta 2 - Costura línea 3"},
                {"PED-2026-0004", "Bella Moda SAC", "Vestido viscosa estampado", 1200, "21600.00", 5, 3, 30, true, "Planta 2 - Costura línea 1"},
                {"PED-2026-0005", "Urban Fit", "Jogger french terry", 2500, "35000.00", 20, 2, 50, false, "Planta 1 - Sala de corte"},
                {"PED-2026-0006", "Andes Kids", "Pijama algodón orgánico", 3000, "24000.00", 25, 1, 40, false, "Planta 1 - Tintorería máquina jet 4"},
                {"PED-2026-0007", "Pacific Surf", "Camiseta dry-fit", 5000, "30000.00", 30, 0, 65, false, "Planta 1 - Tejeduría circular 12"},
                {"PED-2026-0008", "NorthWear Inc.", "Hoodie felpa perchada", 1800, "45000.00", 9, 4, 50, false, "Planta 3 - Acabados planchado"},
                {"PED-2026-0009", "Bella Moda SAC", "Blusa modal", 900, "13500.00", 4, 1, 80, true, "Planta 1 - Tintorería máquina jet 2"},
                {"PED-2026-0010", "Urban Fit", "Short deportivo", 4000, "28000.00", 40, -1, 0, false, "Pendiente de inicio (plan semana 52)"},
                {"PED-2026-0011", "Pacific Surf", "Polo manga larga UV", 2200, "26400.00", 18, 3, 20, false, "Planta 2 - Costura línea 2"},
                {"PED-2026-0012", "EcoThreads GmbH", "Polo algodón orgánico GOTS", 6500, "58500.00", 35, 0, 20, false, "Planta 1 - Tejeduría circular 7"},
                {"PED-2026-0013", "EcoThreads GmbH", "Sudadera orgánica", 1500, "33000.00", 15, 2, 90, false, "Planta 1 - Sala de corte"},
                {"PED-2026-0014", "Andes Kids", "Set enterizo bebé", 2800, "22400.00", 2, 5, 40, true, "Planta 3 - Empaque línea 2"},
                {"PED-2026-0015", "Urban Fit", "Legging suplex", 3200, "41600.00", 28, 1, 10, false, "Planta 1 - Tintorería máquina jet 1"},
        };
        LocalDate hoy = LocalDate.of(2026, 12, 14);
        for (Object[] r : p) {
            int actual = (Integer) r[6];
            int avanceEtapa = (Integer) r[7];
            boolean retrasado = (Boolean) r[8];
            Pedido ped = Pedido.builder().codigo((String) r[0]).cliente((String) r[1]).producto((String) r[2])
                    .cantidad((Integer) r[3]).montoUsd(new BigDecimal((String) r[4]))
                    .fechaEntrega(hoy.plusDays((Integer) r[5])).ubicacion((String) r[9])
                    .actualizadoEn(LocalDateTime.of(2026, 12, 14, 8, 0)).fuente(f).build();
            int suma = 0;
            for (int i = 0; i < ETAPAS.length; i++) {
                String estado;
                int av;
                if (actual == 6 || i < actual) { estado = "COMPLETADA"; av = 100; }
                else if (i == actual) { estado = "EN_CURSO"; av = avanceEtapa; }
                else { estado = "PENDIENTE"; av = 0; }
                suma += av;
                LocalDate inicio = av > 0 ? hoy.minusDays((long) (actual - i + 1) * 4) : null;
                LocalDate fin = "COMPLETADA".equals(estado) ? inicio.plusDays(3) : null;
                ped.getEtapas().add(EtapaPedido.builder().pedido(ped).etapa(ETAPAS[i]).orden(i + 1).estado(estado)
                        .avancePct(av).inicio(inicio).fin(fin).build());
            }
            ped.setAvancePct(Math.round(suma / (float) ETAPAS.length));
            ped.setEtapaActual(actual == 6 ? "Despacho" : actual < 0 ? "Sin iniciar" : ETAPAS[actual]);
            ped.setEstado(actual == 6 ? "TERMINADO" : actual < 0 ? "PENDIENTE" : retrasado ? "RETRASADO" : "EN_PROCESO");
            pedidoRepo.save(ped);
        }
    }

    private Burbuja burbuja(Usuario u, String titulo, String desc, String color, int x, int y, LocalDate entrega, String... etiquetas) {
        return burbujaRepo.save(Burbuja.builder().autor(u).titulo(titulo).descripcion(desc).color(color).posX(x).posY(y)
                .fechaEntrega(entrega).etiquetas(new LinkedHashSet<>(List.of(etiquetas))).build());
    }

    private void tableros() {
        Usuario juan = usuarioRepo.findByUsername("jquispe").orElseThrow();
        Usuario rosa = usuarioRepo.findByUsername("rsanchez").orElseThrow();
        Usuario luis = usuarioRepo.findByUsername("lperez").orElseThrow();
        LocalDate hoy = LocalDate.of(2026, 12, 14);

        Burbuja r1 = burbuja(rosa, "Turno noche línea 3", "La línea 3 de costura trabaja en turno noche hasta el 20/12 para recuperar el PED-2026-0004. Responsable del turno: Juan Quispe.", "#24407a", 140, 120, hoy.plusDays(6), "costura", "turno noche", "ped-2026-0004");
        Burbuja r2 = burbuja(rosa, "Capacitación remalladoras nuevas", "Capacitación obligatoria para operarios de costura en las 4 remalladoras nuevas. Sala 2, jueves 17 a las 3 pm.", "#13875b", 420, 220, hoy.plusDays(3), "capacitacion", "costura");
        Burbuja r3 = burbuja(rosa, "Auditoría AQL cliente NorthWear", "El cliente audita el PED-2026-0003 el lunes 21. Revisar puntadas por pulgada y simetría de cuellos.", "#c2410c", 700, 130, hoy.plusDays(7), "calidad", "auditoria", "northwear");
        conexionRepo.save(BurbujaConexion.builder().origen(r1).destino(r2).build());
        conexionRepo.save(BurbujaConexion.builder().origen(r1).destino(r3).build());

        Burbuja j1 = burbuja(juan, "Cambio de agujas semana 51", "Registro de agujas cambiadas en la remalladora 12: 3 cambios, fragmentos entregados a la supervisora.", "#7c3aed", 160, 140, hoy.plusDays(5), "agujas", "remalladora 12");
        Burbuja j2 = burbuja(juan, "Meta diaria PED-2026-0003", "Meta de 450 polos por turno en la línea 3.", "#24407a", 440, 240, hoy.plusDays(12), "meta", "ped-2026-0003");
        conexionRepo.save(BurbujaConexion.builder().origen(j1).destino(j2).build());

        burbuja(luis, "Plan maestro semana 52", "Prioridad 1: PED-2026-0014 (entrega en 2 días). Prioridad 2: PED-2026-0004 (retrasado).", "#b7791f", 180, 150, hoy.plusDays(7), "plan", "prioridades");

        Mensaje m = mensajeRepo.save(Mensaje.builder().autor(rosa)
                .texto("Hola, ¿saben a qué hora termina el proceso de corte del PED-2026-0005? @juan @perez")
                .mencionados(new LinkedHashSet<>(Set.of(juan, luis))).build());
        mensajeRepo.save(Mensaje.builder().autor(luis).texto("Según el plan, corte termina hoy a las 6 pm.").hilo(m).build());
    }
}
