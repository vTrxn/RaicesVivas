package co.raicesvivas.android;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ActividadPrincipal extends Activity {
    private enum Pantalla { INICIO_SESION, DIRECTORIO, FORMULARIO }

    private static final String ESTADO_TOKEN = "token";
    private static final String ESTADO_PANTALLA = "pantalla";

    private static final Campo[] CAMPOS_ARTESANO = {
            new Campo("nombre_completo", "Nombre completo"),
            new Campo("rut_nit", "RUT/NIT"),
            new Campo("departamento", "Departamento"),
            new Campo("municipio", "Municipio"),
            new Campo("comunidad", "Comunidad"),
    };

    private final ClienteApi api = new ClienteApi();
    private final ExecutorService hiloRed = Executors.newSingleThreadExecutor();

    private Interfaz interfaz;
    private LinearLayout contenedorLista;
    private String token;
    private Pantalla pantalla = Pantalla.INICIO_SESION;
    private boolean ocupado;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        getWindow().setStatusBarColor(Interfaz.VERDE_OSCURO);
        getWindow().setNavigationBarColor(Interfaz.VERDE_OSCURO);

        if (estadoGuardado != null) {
            token = estadoGuardado.getString(ESTADO_TOKEN);
            String pantallaGuardada = estadoGuardado.getString(ESTADO_PANTALLA);
            if (pantallaGuardada != null) {
                pantalla = Pantalla.valueOf(pantallaGuardada);
            }
        }

        if (token == null || pantalla == Pantalla.INICIO_SESION) {
            mostrarInicioSesion("");
        } else if (pantalla == Pantalla.FORMULARIO) {
            mostrarFormulario();
        } else {
            mostrarDirectorio("");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle estadoSalida) {
        super.onSaveInstanceState(estadoSalida);
        estadoSalida.putString(ESTADO_TOKEN, token);
        estadoSalida.putString(ESTADO_PANTALLA, pantalla.name());
    }

    @Override
    protected void onDestroy() {
        hiloRed.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (ocupado) return;
        if (pantalla == Pantalla.FORMULARIO) {
            mostrarDirectorio("");
        } else {
            super.onBackPressed();
        }
    }

    private void cambiarPantalla(Pantalla siguiente, String titulo) {
        pantalla = siguiente;
        interfaz = new Interfaz(this, titulo);
        setContentView(interfaz.raiz);
    }

    private void mostrarInicioSesion(String mensaje) {
        token = null;
        cambiarPantalla(Pantalla.INICIO_SESION, "Iniciar sesión");
        interfaz.mostrarMensaje(mensaje);

        EditText usuario = interfaz.campoTexto("Usuario", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        usuario.setAutofillHints("username");
        EditText contrasena = interfaz.campoTexto("Contraseña", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        contrasena.setAutofillHints("password");

        interfaz.boton("Entrar", boton -> {
            String nombre = Interfaz.textoDe(usuario);
            String clave = contrasena.getText().toString();
            if (nombre.isEmpty() || clave.isEmpty()) {
                interfaz.mostrarMensaje("Ingresa el usuario y la contraseña del curador.");
                return;
            }
            ejecutar(boton, () -> {
                String acceso = api.iniciarSesion(nombre, clave);
                return () -> {
                    token = acceso;
                    mostrarDirectorio("");
                };
            });
        });
    }

    private void mostrarDirectorio(String aviso) {
        cambiarPantalla(Pantalla.DIRECTORIO, "Directorio de artesanos");
        interfaz.boton("Registrar artesano", boton -> {
            if (!ocupado) mostrarFormulario();
        });
        Button actualizar = interfaz.boton("Actualizar directorio", boton -> cargarDirectorio(boton, ""));
        interfaz.boton("Cerrar sesión", boton -> {
            if (!ocupado) mostrarInicioSesion("");
        });

        contenedorLista = new LinearLayout(this);
        contenedorLista.setOrientation(LinearLayout.VERTICAL);
        interfaz.agregarA(interfaz.contenido, contenedorLista, 0);

        cargarDirectorio(actualizar, aviso);
    }

    private void cargarDirectorio(Button boton, String aviso) {
        String acceso = token;
        ejecutar(boton, () -> {
            JSONArray artesanos = api.listarArtesanos(acceso);
            return () -> mostrarArtesanos(artesanos, aviso);
        });
    }

    private void mostrarArtesanos(JSONArray artesanos, String aviso) {
        contenedorLista.removeAllViews();
        interfaz.mostrarMensaje(artesanos.length() == 0 && aviso.isEmpty() ? "Aún no hay artesanos registrados." : aviso);
        for (int i = 0; i < artesanos.length(); i++) {
            JSONObject fila = artesanos.optJSONObject(i);
            if (fila == null) continue;
            String detalle = fila.optString("municipio") + ", " + fila.optString("departamento")
                    + "\n" + fila.optString("comunidad")
                    + "\n" + fila.optString("rut_nit");
            interfaz.agregarA(contenedorLista, interfaz.tarjeta(fila.optString("nombre_completo"), detalle), 10);
        }
    }

    private void mostrarFormulario() {
        cambiarPantalla(Pantalla.FORMULARIO, "Registrar artesano");

        EditText[] entradas = new EditText[CAMPOS_ARTESANO.length];
        for (int i = 0; i < CAMPOS_ARTESANO.length; i++) {
            entradas[i] = interfaz.campoTexto(CAMPOS_ARTESANO[i].etiqueta, InputType.TYPE_CLASS_TEXT);
        }

        interfaz.boton("Guardar artesano", boton -> guardarArtesano(boton, entradas));
        interfaz.boton("Volver al directorio", boton -> {
            if (!ocupado) mostrarDirectorio("");
        });
    }

    private void guardarArtesano(Button boton, EditText[] entradas) {
        JSONObject datos = new JSONObject();
        for (int i = 0; i < CAMPOS_ARTESANO.length; i++) {
            String valor = Interfaz.textoDe(entradas[i]);
            if (valor.isEmpty()) {
                entradas[i].setError("Campo obligatorio");
                entradas[i].requestFocus();
                return;
            }
            try {
                datos.put(CAMPOS_ARTESANO[i].clave, valor);
            } catch (JSONException ignored) {
                return;
            }
        }
        String acceso = token;
        ejecutar(boton, () -> {
            api.crearArtesano(acceso, datos);
            return () -> mostrarDirectorio("Artesano guardado.");
        });
    }

    private void ejecutar(Button boton, TareaApi tarea) {
        if (ocupado) return;
        ocupado = true;
        boton.setEnabled(false);
        interfaz.mostrarMensaje("Conectando con Raíces Vivas…");
        hiloRed.execute(() -> {
            Runnable resultado;
            try {
                resultado = tarea.ejecutar();
            } catch (ClienteApi.ErrorApi error) {
                resultado = () -> {
                    if (error.codigo == 401 && token != null) {
                        mostrarInicioSesion("Tu sesión venció. Ingresa de nuevo.");
                    } else {
                        interfaz.mostrarMensaje(error.getMessage());
                    }
                };
            } catch (IOException error) {
                resultado = () -> interfaz.mostrarMensaje("No se pudo conectar con Django. Comprueba el servidor y la conexión del emulador.");
            } catch (JSONException error) {
                resultado = () -> interfaz.mostrarMensaje("La API devolvió una respuesta inesperada.");
            }
            Runnable actualizacion = resultado;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                ocupado = false;
                boton.setEnabled(true);
                actualizacion.run();
            });
        });
    }

    private static final class Campo {
        final String clave;
        final String etiqueta;

        Campo(String clave, String etiqueta) {
            this.clave = clave;
            this.etiqueta = etiqueta;
        }
    }

    private interface TareaApi {
        Runnable ejecutar() throws IOException, JSONException;
    }
}
