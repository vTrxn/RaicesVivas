package co.raicesvivas.android;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Modulo {
    enum TipoCampo { TEXTO, AREA, ENTERO, DECIMAL, SELECTOR, CASILLA }

    static final class Opcion {
        final String valor;
        final String etiqueta;

        Opcion(String valor, String etiqueta) {
            this.valor = valor;
            this.etiqueta = etiqueta;
        }
    }

    static final class Campo {
        final String clave;
        final String etiqueta;
        final TipoCampo tipo;
        final boolean obligatorio;
        final boolean soloCrear;
        final String valorInicial;
        final Opcion[] opciones;

        private Campo(String clave, String etiqueta, TipoCampo tipo, boolean obligatorio,
                      boolean soloCrear, String valorInicial, Opcion[] opciones) {
            this.clave = clave;
            this.etiqueta = etiqueta;
            this.tipo = tipo;
            this.obligatorio = obligatorio;
            this.soloCrear = soloCrear;
            this.valorInicial = valorInicial;
            this.opciones = opciones;
        }

        static Campo texto(String clave, String etiqueta, boolean obligatorio) {
            return new Campo(clave, etiqueta, TipoCampo.TEXTO, obligatorio, false, "", null);
        }

        static Campo area(String clave, String etiqueta, boolean obligatorio) {
            return new Campo(clave, etiqueta, TipoCampo.AREA, obligatorio, false, "", null);
        }

        static Campo entero(String clave, String etiqueta, boolean obligatorio, boolean soloCrear) {
            return new Campo(clave, etiqueta, TipoCampo.ENTERO, obligatorio, soloCrear, "", null);
        }

        static Campo decimal(String clave, String etiqueta, boolean obligatorio, boolean soloCrear, String defecto) {
            return new Campo(clave, etiqueta, TipoCampo.DECIMAL, obligatorio, soloCrear, defecto, null);
        }

        static Campo selector(String clave, String etiqueta, Opcion... opciones) {
            return new Campo(clave, etiqueta, TipoCampo.SELECTOR, true, false, opciones[0].valor, opciones);
        }

        static Campo casilla(String clave, String etiqueta, boolean defecto) {
            return new Campo(clave, etiqueta, TipoCampo.CASILLA, false, false, defecto ? "true" : "false", null);
        }
    }

    interface Formateador {
        String aplicar(JSONObject fila);
    }

    final String clave;
    final String pestana;
    final String titulo;
    final String singular;
    final String ruta;
    final String vacio;
    final Campo[] campos;
    final Formateador tituloTarjeta;
    final Formateador detalleTarjeta;
    final Formateador estadoTarjeta;

    private Modulo(String clave, String pestana, String titulo, String singular, String ruta,
                   String vacio, Campo[] campos, Formateador tituloTarjeta,
                   Formateador detalleTarjeta, Formateador estadoTarjeta) {
        this.clave = clave;
        this.pestana = pestana;
        this.titulo = titulo;
        this.singular = singular;
        this.ruta = ruta;
        this.vacio = vacio;
        this.campos = campos;
        this.tituloTarjeta = tituloTarjeta;
        this.detalleTarjeta = detalleTarjeta;
        this.estadoTarjeta = estadoTarjeta;
    }

    JSONObject prepararCarga(JSONObject datos, boolean esEdicion) throws JSONException {
        if (!"piezas".equals(clave)) {
            return datos;
        }
        String materiaId = datos.optString("materia_prima_id", "").trim();
        String proporcion = datos.optString("proporcion_uso", "").trim();
        datos.remove("materia_prima_id");
        datos.remove("proporcion_uso");
        if (!esEdicion && !materiaId.isEmpty()) {
            JSONObject insumo = new JSONObject()
                    .put("materia_prima", Integer.parseInt(materiaId))
                    .put("proporcion_uso", proporcion.isEmpty() ? "100.00" : proporcion);
            datos.put("insumos", new JSONArray().put(insumo));
        }
        return datos;
    }

    static final Modulo[] TODOS = {
            new Modulo(
                    "artesanos", "Artesanos", "Directorio de artesanos", "artesano", "/api/artesanos/",
                    "Todavía no hay artesanos activos.",
                    new Campo[]{
                            Campo.texto("nombre_completo", "Nombre completo", true),
                            Campo.texto("rut_nit", "RUT/NIT (ej. 900123456-7)", true),
                            Campo.texto("departamento", "Departamento", true),
                            Campo.texto("municipio", "Municipio", true),
                            Campo.texto("comunidad", "Comunidad", true),
                            Campo.area("biografia", "Biografía (opcional, mín. 50 caracteres)", false),
                            Campo.texto("coordenadas", "Coordenadas GPS (opcional, ej. 5.308, -73.815)", false),
                    },
                    f -> "#" + f.optInt("id") + " · " + f.optString("nombre_completo"),
                    f -> f.optString("rut_nit") + "\n" + f.optString("comunidad") + "\n"
                            + f.optString("municipio") + ", " + f.optString("departamento"),
                    null
            ),
            new Modulo(
                    "materias_primas", "Materias Primas", "Catálogo de materias primas", "materia prima", "/api/materias-primas/",
                    "Todavía no hay materias primas activas.",
                    new Campo[]{
                            Campo.texto("nombre_materia", "Nombre de la materia", true),
                            Campo.selector("tipo_origen", "Tipo de origen",
                                    new Opcion("vegetal", "Vegetal"),
                                    new Opcion("mineral", "Mineral"),
                                    new Opcion("animal", "Animal")),
                            Campo.texto("origen_recoleccion", "Origen de recolección", true),
                            Campo.casilla("es_sostenible", "Es sostenible", true),
                            Campo.casilla("en_veda_ambiental", "En veda ambiental", false),
                    },
                    f -> "#" + f.optInt("id") + " · " + f.optString("nombre_materia"),
                    f -> f.optString("tipo_origen") + " · " + f.optString("origen_recoleccion")
                            + "\n" + (f.optBoolean("es_sostenible") ? "Sostenible" : "No sostenible"),
                    f -> f.optBoolean("en_veda_ambiental") ? "En veda ambiental" : "Disponible"
            ),
            new Modulo(
                    "piezas", "Piezas", "Piezas artesanales", "pieza", "/api/piezas/",
                    "Todavía no hay piezas activas.",
                    new Campo[]{
                            Campo.entero("artesano", "ID del artesano", true, false),
                            Campo.texto("nombre_pieza", "Nombre de la pieza", true),
                            Campo.texto("linea_oficio", "Línea de oficio", true),
                            Campo.decimal("horas_mano_obra", "Horas de mano de obra", true, false, ""),
                            Campo.decimal("costo_materiales", "Costo de materiales", true, false, ""),
                            Campo.decimal("precio_final", "Precio final", true, false, ""),
                            Campo.selector("estado_curaduria", "Estado de curaduría",
                                    new Opcion("Borrador", "Borrador"),
                                    new Opcion("Curaduria", "En Curaduría"),
                                    new Opcion("Aprobado", "Aprobado")),
                            Campo.entero("materia_prima_id", "ID Materia prima principal (opcional)", false, true),
                            Campo.decimal("proporcion_uso", "Proporción de uso % (opcional)", false, true, "100.00"),
                    },
                    f -> "#" + f.optInt("id") + " · " + f.optString("nombre_pieza"),
                    f -> "Artesano #" + f.optInt("artesano") + " · " + f.optString("linea_oficio")
                            + "\nPrecio: $" + f.optString("precio_final"),
                    f -> f.optString("estado_curaduria")
            ),
            new Modulo(
                    "certificados", "Certificados", "Certificados de origen", "certificado", "/api/certificados/",
                    "Todavía no hay certificados activos.",
                    new Campo[]{
                            Campo.entero("pieza", "ID de la pieza (Aprobada)", true, false),
                            Campo.texto("denominacion_origen", "Denominación de origen", true),
                            Campo.casilla("valido", "Certificado válido", true),
                    },
                    f -> "#" + f.optInt("id") + " · " + f.optString("denominacion_origen"),
                    f -> {
                        String hash = f.optString("hash_autenticidad");
                        String corto = hash.length() > 16 ? hash.substring(0, 16) + "..." : hash;
                        return "Pieza #" + f.optInt("pieza") + "\nQR: " + f.optString("qr_token")
                                + "\nSHA-256: " + corto;
                    },
                    f -> f.optBoolean("valido") ? "Válido" : "Revocado"
            ),
            new Modulo(
                    "ordenes", "Órdenes", "Órdenes de compra", "orden", "/api/ordenes/",
                    "Todavía no hay órdenes activas.",
                    new Campo[]{
                            Campo.decimal("total_pagado", "Total pagado", true, false, ""),
                            Campo.decimal("monto_artesano", "Monto artesano (>= 70%)", true, false, ""),
                            Campo.decimal("costo_envio", "Costo de envío", true, false, "0.00"),
                            Campo.selector("estado_transaccion", "Estado de transacción",
                                    new Opcion("Pendiente", "Pendiente"),
                                    new Opcion("Pagada", "Pagada"),
                                    new Opcion("Despachada", "Despachada"),
                                    new Opcion("Anulada", "Anulada")),
                    },
                    f -> "Orden #" + f.optInt("id") + " · $" + f.optString("total_pagado"),
                    f -> "Artesano: $" + f.optString("monto_artesano")
                            + "\nFondo 5%: $" + f.optString("monto_fondo_comunitario")
                            + " · Envío: $" + f.optString("costo_envio"),
                    f -> f.optString("estado_transaccion")
            ),
            new Modulo(
                    "aportes", "Aportes", "Aportes comunitarios (5%)", "aporte", "/api/aportes/",
                    "Todavía no hay aportes activos.",
                    new Campo[]{
                            Campo.entero("orden", "ID de la orden", true, false),
                            Campo.texto("asociacion_id", "Código asociación (ej. ASOC-LOCAL-01)", true),
                            Campo.decimal("porcentaje_aplicado", "Porcentaje (%)", true, false, "5.00"),
                            Campo.decimal("monto_acumulado", "Monto acumulado", true, false, ""),
                            Campo.texto("destino_fondo", "Destino del fondo", true),
                    },
                    f -> "Aporte #" + f.optInt("id") + " · Orden #" + f.optInt("orden"),
                    f -> f.optString("asociacion_id") + " · $" + f.optString("monto_acumulado")
                            + " (" + f.optString("porcentaje_aplicado") + "%)\nDestino: "
                            + f.optString("destino_fondo"),
                    null
            ),
    };

    static Modulo porClave(String clave) {
        for (Modulo m : TODOS) {
            if (m.clave.equals(clave)) return m;
        }
        return TODOS[0];
    }
}
