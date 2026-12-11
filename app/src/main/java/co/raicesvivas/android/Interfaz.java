package co.raicesvivas.android;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.function.Consumer;

final class Interfaz {
    static final int VERDE_OSCURO = 0xff15352a;
    static final int VERDE_SUAVE = 0xff506759;
    static final int FONDO_PAPEL = 0xfff4f3eb;
    static final int FONDO_TARJETA = 0xffe3ebdf;
    static final int FONDO_SECUNDARIO = 0xffd5dfd1;

    final ScrollView raiz;
    final LinearLayout contenido;
    final TextView estado;
    private final Context contexto;

    Interfaz(Context contexto, String titulo) {
        this.contexto = contexto;

        ScrollView desplazamiento = new ScrollView(contexto);
        desplazamiento.setFillViewport(true);
        desplazamiento.setBackgroundColor(FONDO_PAPEL);
        desplazamiento.setOnApplyWindowInsetsListener((vista, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets barras = insets.getInsets(WindowInsets.Type.systemBars());
                vista.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            }
            return insets;
        });

        contenido = new LinearLayout(contexto);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.setPadding(dp(20), dp(20), dp(20), dp(24));
        desplazamiento.addView(contenido);

        TextView marca = texto("Raíces Vivas", 16, VERDE_SUAVE);
        marca.setTypeface(null, Typeface.BOLD);
        agregar(marca, 6);

        TextView encabezado = texto(titulo, 28, VERDE_OSCURO);
        encabezado.setTypeface(null, Typeface.BOLD);
        encabezado.setAccessibilityHeading(true);
        agregar(encabezado, 10);

        estado = texto("", 15, VERDE_OSCURO);
        estado.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
        estado.setVisibility(View.GONE);
        agregar(estado, 10);

        this.raiz = desplazamiento;
    }

    void mostrarMensaje(String valor) {
        estado.setText(valor);
        estado.setVisibility(valor.isEmpty() ? View.GONE : View.VISIBLE);
    }

    void barraPestanas(Modulo[] modulos, String activa, Consumer<Modulo> alSeleccionar) {
        HorizontalScrollView scroll = new HorizontalScrollView(contexto);
        scroll.setHorizontalScrollBarEnabled(false);

        LinearLayout fila = new LinearLayout(contexto);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        for (Modulo m : modulos) {
            boolean esActiva = m.clave.equals(activa);
            Button tab = new Button(contexto);
            tab.setText(m.pestana);
            tab.setAllCaps(false);
            tab.setTextSize(14);
            tab.setTextColor(esActiva ? 0xffffffff : VERDE_OSCURO);
            tab.setBackground(fondoRedondeado(esActiva ? VERDE_OSCURO : FONDO_SECUNDARIO));
            tab.setPadding(dp(14), dp(8), dp(14), dp(8));
            tab.setMinHeight(dp(42));
            tab.setOnClickListener(v -> alSeleccionar.accept(m));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
            params.rightMargin = dp(8);
            fila.addView(tab, params);
        }
        scroll.addView(fila);
        agregar(scroll, 12);
    }

    EditText campoTexto(String etiqueta, int tipoEntrada) {
        EditText entrada = new EditText(contexto);
        entrada.setId(View.generateViewId());
        boolean multilinea = (tipoEntrada & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
        entrada.setSingleLine(!multilinea);
        if (multilinea) {
            entrada.setMinLines(3);
        }
        entrada.setInputType(tipoEntrada);

        TextView descripcion = texto(etiqueta, 14, VERDE_OSCURO);
        descripcion.setLabelFor(entrada.getId());
        agregar(descripcion, 2);
        agregar(entrada, 10);
        return entrada;
    }

    Spinner selector(String etiqueta, Modulo.Opcion[] opciones) {
        TextView descripcion = texto(etiqueta, 14, VERDE_OSCURO);
        agregar(descripcion, 2);

        Spinner spinner = new Spinner(contexto);
        String[] etiquetas = new String[opciones.length];
        for (int i = 0; i < opciones.length; i++) {
            etiquetas[i] = opciones[i].etiqueta;
        }
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                contexto, android.R.layout.simple_spinner_item, etiquetas);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adaptador);
        spinner.setMinimumHeight(dp(44));
        agregar(spinner, 10);
        return spinner;
    }

    CheckBox casilla(String etiqueta, boolean marcado) {
        CheckBox box = new CheckBox(contexto);
        box.setText(etiqueta);
        box.setTextColor(VERDE_OSCURO);
        box.setTextSize(15);
        box.setChecked(marcado);
        box.setMinHeight(dp(44));
        agregar(box, 10);
        return box;
    }

    Button boton(String etiqueta, Consumer<Button> alPulsar) {
        return crearBoton(contenido, etiqueta, true, 10, alPulsar);
    }

    Button botonSecundario(String etiqueta, Consumer<Button> alPulsar) {
        return crearBoton(contenido, etiqueta, false, 10, alPulsar);
    }

    LinearLayout tarjetaRegistro(String titulo, String cuerpo, String etiquetaEstado,
                                 Runnable alEditar, Runnable alDesactivar) {
        LinearLayout tarjeta = new LinearLayout(contexto);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        tarjeta.setPadding(dp(16), dp(12), dp(16), dp(12));
        tarjeta.setBackground(fondoRedondeado(FONDO_TARJETA));

        TextView encabezado = texto(titulo, 18, VERDE_OSCURO);
        encabezado.setTypeface(null, Typeface.BOLD);
        tarjeta.addView(encabezado);

        if (etiquetaEstado != null && !etiquetaEstado.isEmpty()) {
            TextView estadoVista = texto("Estado: " + etiquetaEstado, 14, VERDE_OSCURO);
            estadoVista.setTypeface(null, Typeface.BOLD);
            tarjeta.addView(estadoVista);
        }

        tarjeta.addView(texto(cuerpo, 14, VERDE_SUAVE));

        LinearLayout acciones = new LinearLayout(contexto);
        acciones.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams paramsAcciones = new LinearLayout.LayoutParams(-1, -2);
        paramsAcciones.topMargin = dp(10);
        tarjeta.addView(acciones, paramsAcciones);

        Button btnEditar = new Button(contexto);
        btnEditar.setText("Editar");
        btnEditar.setAllCaps(false);
        btnEditar.setTextColor(0xffffffff);
        btnEditar.setBackground(fondoRedondeado(VERDE_OSCURO));
        btnEditar.setMinHeight(dp(42));
        btnEditar.setOnClickListener(v -> alEditar.run());
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -2, 1f);
        p1.rightMargin = dp(8);
        acciones.addView(btnEditar, p1);

        Button btnDesactivar = new Button(contexto);
        btnDesactivar.setText("Desactivar");
        btnDesactivar.setAllCaps(false);
        btnDesactivar.setTextColor(VERDE_OSCURO);
        btnDesactivar.setBackground(fondoRedondeado(FONDO_SECUNDARIO));
        btnDesactivar.setMinHeight(dp(42));
        btnDesactivar.setOnClickListener(v -> alDesactivar.run());
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, -2, 1f);
        acciones.addView(btnDesactivar, p2);

        return tarjeta;
    }

    void confirmar(String titulo, String mensaje, Runnable alConfirmar) {
        new AlertDialog.Builder(contexto)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setPositiveButton("Confirmar", (d, w) -> alConfirmar.run())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    void agregarA(LinearLayout contenedor, View vista, int margenInferiorDp) {
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(-1, -2);
        parametros.bottomMargin = dp(margenInferiorDp);
        contenedor.addView(vista, parametros);
    }

    private Button crearBoton(LinearLayout destino, String etiqueta, boolean primario,
                              int margenDp, Consumer<Button> alPulsar) {
        Button vista = new Button(contexto);
        vista.setText(etiqueta);
        vista.setAllCaps(false);
        vista.setTextColor(primario ? 0xffffffff : VERDE_OSCURO);
        vista.setBackground(fondoRedondeado(primario ? VERDE_OSCURO : FONDO_SECUNDARIO));
        vista.setMinHeight(dp(48));
        vista.setOnClickListener(v -> alPulsar.accept(vista));
        agregarA(destino, vista, margenDp);
        return vista;
    }

    private void agregar(View vista, int margenInferiorDp) {
        agregarA(contenido, vista, margenInferiorDp);
    }

    private TextView texto(String valor, int tamanoSp, int color) {
        TextView vista = new TextView(contexto);
        vista.setText(valor);
        vista.setTextSize(tamanoSp);
        vista.setTextColor(color);
        return vista;
    }

    private GradientDrawable fondoRedondeado(int color) {
        GradientDrawable forma = new GradientDrawable();
        forma.setColor(color);
        forma.setCornerRadius(dp(10));
        return forma;
    }

    private int dp(int valor) {
        return Math.round(valor * contexto.getResources().getDisplayMetrics().density);
    }

    static String textoDe(EditText campo) {
        return campo.getText().toString().trim();
    }
}
