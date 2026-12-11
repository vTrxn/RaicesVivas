package co.raicesvivas.android;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class ClienteApi {
    private static final String URL_BASE = "http://127.0.0.1:8000";

    String iniciarSesion(String usuario, String contrasena) throws IOException, JSONException {
        JSONObject credenciales = new JSONObject()
                .put("username", usuario)
                .put("password", contrasena);
        try {
            return new JSONObject(enviar("POST", "/api/token/", null, credenciales)).getString("access");
        } catch (ErrorApi error) {
            if (error.codigo == 401) {
                throw new ErrorApi(401, "El usuario o la contraseña son incorrectos.");
            }
            throw error;
        }
    }

    JSONArray listar(String ruta, String token) throws IOException, JSONException {
        String cuerpo = enviar("GET", ruta, token, null);
        return cuerpo.isEmpty() ? new JSONArray() : new JSONArray(cuerpo);
    }

    void crear(String ruta, String token, JSONObject datos) throws IOException, JSONException {
        enviar("POST", ruta, token, datos);
    }

    void actualizar(String ruta, String token, int id, JSONObject datos) throws IOException, JSONException {
        enviar("PATCH", ruta + id + "/", token, datos);
    }

    void desactivar(String ruta, String token, int id) throws IOException, JSONException {
        enviar("DELETE", ruta + id + "/", token, null);
    }

    private String enviar(String metodo, String ruta, String token, JSONObject datos)
            throws IOException {
        HttpURLConnection conexion = (HttpURLConnection) new URL(URL_BASE + ruta).openConnection();
        try {
            conexion.setConnectTimeout(5000);
            conexion.setReadTimeout(8000);
            conexion.setRequestMethod(metodo);
            conexion.setRequestProperty("Accept", "application/json");
            if (token != null) {
                conexion.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (datos != null) {
                conexion.setDoOutput(true);
                conexion.setRequestProperty("Content-Type", "application/json");
                try (OutputStream salida = conexion.getOutputStream()) {
                    salida.write(datos.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int codigo = conexion.getResponseCode();
            boolean exito = codigo >= 200 && codigo < 300;
            InputStream cuerpo = exito ? conexion.getInputStream() : conexion.getErrorStream();
            String respuesta = leerCuerpo(cuerpo);
            if (!exito) {
                throw new ErrorApi(codigo, mensajeError(codigo, respuesta));
            }
            return respuesta;
        } finally {
            conexion.disconnect();
        }
    }

    private static String leerCuerpo(InputStream cuerpo) throws IOException {
        if (cuerpo == null) return "";
        try (InputStream entrada = cuerpo; ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] bytes = new byte[4096];
            int leidos;
            while ((leidos = entrada.read(bytes)) != -1) {
                buffer.write(bytes, 0, leidos);
            }
            return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String mensajeError(int codigo, String respuesta) {
        if (codigo == 400 || codigo == 401 || codigo == 403) {
            try {
                JSONObject errores = new JSONObject(respuesta);
                StringBuilder mensaje = new StringBuilder();
                java.util.Iterator<String> campos = errores.keys();
                while (campos.hasNext()) {
                    String campo = campos.next();
                    Object detalle = errores.get(campo);
                    if (detalle instanceof JSONArray && ((JSONArray) detalle).length() > 0) {
                        detalle = ((JSONArray) detalle).optString(0);
                    }
                    if (mensaje.length() > 0) {
                        mensaje.append("\n");
                    }
                    mensaje.append(detalle);
                }
                if (mensaje.length() > 0) {
                    return mensaje.toString();
                }
            } catch (JSONException ignored) {
                // Si el servidor no devuelve JSON, se usa el código HTTP.
            }
        }
        return "La API respondió con el código " + codigo + ".";
    }

    static final class ErrorApi extends IOException {
        final int codigo;

        ErrorApi(int codigo, String mensaje) {
            super(mensaje);
            this.codigo = codigo;
        }
    }
}
