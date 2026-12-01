package mx.softnova.autolocator;


import android.Manifest;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.location.LocationManagerCompat;
import androidx.core.os.CancellationSignal;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final Locale LOCALE = Locale.forLanguageTag("es-MX");
    private static final String[] CATEGORIES = {
            "Combustible", "Estacionamiento", "Peajes", "Lavado", "Reparaciones"
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout contenido;
    private BottomNavigationView navigation;
    private AutoDatabase.Records records;
    private String screen = "home";
    private boolean selectingTab;
    private boolean saving;
    private int version;
    private Location location;
    private CancellationSignal locationRequest;
    private String photoUri;
    private String pendingPhoto;
    private String dateText = "";
    private String amountText = "";
    private int category;
    private Expense editing;
    private EditText edtMonto;
    private Spinner spnCategoria;
    private ActivityResultLauncher<String[]> locationPermission;
    private ActivityResultLauncher<String> cameraPermission;
    private ActivityResultLauncher<Uri> camera;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        locationPermission = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    if ("parking".equals(screen)) parkingForm();
                }
        );

        cameraPermission = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted && acceptsPhoto()) {
                        launchCamera();
                    } else if (!granted) {
                        message("Permiso de cámara denegado. Puedes continuar sin foto.");
                    }
                }
        );

        camera = registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
            String candidate = pendingPhoto;
            pendingPhoto = null;

            if (ok && candidate != null && acceptsPhoto()) {
                if ("expense".equals(screen)) rememberExpense();
                discardDraftPhoto();
                photoUri = candidate;

                if ("expense".equals(screen)) {
                    renderExpense();
                } else {
                    renderParking(location == null ? "Obtén la ubicación para guardar." : "");
                }
            } else {
                deletePhoto(candidate);
            }
        });

        setContentView(R.layout.activity_main);
        records = AutoDatabase.get(this).records();
        contenido = findViewById(R.id.contenido);
        navigation = findViewById(R.id.navigation);

        navigation.setOnItemSelectedListener(item -> {
            if (selectingTab) return true;
            if (saving) return false;

            if (item.getItemId() == R.id.nav_home) home();
            if (item.getItemId() == R.id.nav_parking) parking();
            if (item.getItemId() == R.id.nav_expenses) history();

            return true;
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (saving) return;

                if ("home".equals(screen)) {
                    finish();
                } else if ("expense".equals(screen) || "detail".equals(screen)) {
                    history();
                } else {
                    home();
                }
            }
        });

        if (state == null) {
            home();
            return;
        }

        screen = state.getString("screen", "home");
        photoUri = state.getString("photo");
        pendingPhoto = state.getString("pendingPhoto");
        location = state.getParcelable("location");
        dateText = state.getString("date", "");
        amountText = state.getString("amount", "");
        category = state.getInt("category");
        long editingId = state.getLong("editing");

        if ("expense".equals(screen)) {
            if (editingId == 0) {
                renderExpense();
            } else {
                recuperarGastoParaEditar(editingId);
            }
        } else if ("parking".equals(screen)) {
            parkingForm();
        } else if ("active".equals(screen)) {
            parking();
        } else if ("history".equals(screen) || "detail".equals(screen)) {
            history();
        } else {
            home();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        if ("expense".equals(screen)) rememberExpense();

        state.putString("screen", screen);
        state.putString("photo", photoUri);
        state.putString("pendingPhoto", pendingPhoto);
        state.putParcelable("location", location);
        state.putString("date", dateText);
        state.putString("amount", amountText);
        state.putInt("category", category);
        state.putLong("editing", editing == null ? 0 : editing.id);

        super.onSaveInstanceState(state);
    }

    @Override
    protected void onDestroy() {
        cancelLocation();
        super.onDestroy();
    }

    private void mostrarPantalla(String next, int tab, int layout) {
        if (!screen.equals(next)) {
            discardDraftPhoto();
            photoUri = null;
            editing = null;
            edtMonto = null;
            spnCategoria = null;
            cancelLocation();
            location = null;
        }

        screen = next;
        version++;
        contenido.removeAllViews();
        getLayoutInflater().inflate(layout, contenido, true);

        selectingTab = true;
        navigation.setSelectedItemId(tab);
        selectingTab = false;
    }

    private void home() {
        mostrarPantalla("home", R.id.nav_home, R.layout.layout_inicio);

        Button btnEstacionamiento = findViewById(R.id.btnEstacionamiento);
        Button btnRegistrarGasto = findViewById(R.id.btnRegistrarGasto);
        Button btnHistorial = findViewById(R.id.btnHistorial);

        btnEstacionamiento.setOnClickListener(v -> parking());
        btnRegistrarGasto.setOnClickListener(v -> openExpense(null));
        btnHistorial.setOnClickListener(v -> history());

        int revision = version;

        AutoDatabase.executor.execute(() -> {
            try {
                Parking estacionamiento = records.activeParking();
                long totalMensual = monthlyTotal();

                runOnUiThread(() -> {
                    if (!alive() || version != revision) return;

                    TextView txtEstado = findViewById(R.id.txtEstadoEstacionamiento);
                    TextView txtDescripcion = findViewById(R.id.txtDescripcionEstacionamiento);
                    TextView txtTotal = findViewById(R.id.txtTotal);

                    if (estacionamiento == null) {
                        txtEstado.setText("Sin estacionamiento activo");
                        txtDescripcion.setText("Guarda el lugar donde dejaste tu auto.");
                    } else {
                        txtEstado.setText("Estacionamiento activo");
                        txtDescripcion.setText(
                                "Ubicación guardada · " + time(estacionamiento.recordedAt)
                        );
                        btnEstacionamiento.setText("Consultar estacionamiento");
                    }

                    txtTotal.setText(money(totalMensual));
                });
            } catch (RuntimeException ex) {
                runOnUiThread(() -> {
                    if (alive() && version == revision) {
                        message("No se pudo consultar la información.");
                    }
                });
            }
        });
    }

    private void parking() {
        mostrarPantalla("parking", R.id.nav_parking, R.layout.layout_registrar_estacionamiento);
        int revision = version;

        AutoDatabase.executor.execute(() -> {
            try {
                Parking active = records.activeParking();

                runOnUiThread(() -> {
                    if (!alive() || version != revision) return;

                    if (active == null) {
                        parkingForm();
                    } else {
                        activeParking(active);
                    }
                });
            } catch (RuntimeException ex) {
                runOnUiThread(() -> {
                    if (alive() && version == revision) {
                        message("No se pudo consultar la información.");
                    }
                });
            }
        });
    }

    private void renderParking(String status) {
        mostrarPantalla("parking", R.id.nav_parking, R.layout.layout_registrar_estacionamiento);

        TextView txtEstado = findViewById(R.id.txtEstadoUbicacion);
        TextView txtCoordenadas = findViewById(R.id.txtCoordenadas);
        TextView txtFecha = findViewById(R.id.txtFechaEstacionamiento);
        Button btnUbicacion = findViewById(R.id.btnUbicacion);
        Button btnAjustes = findViewById(R.id.btnAjustesUbicacion);
        Button btnFoto = findViewById(R.id.btnFoto);
        Button btnGuardar = findViewById(R.id.btnGuardarEstacionamiento);

        boolean tieneUbicacion = location != null;
        txtEstado.setText(tieneUbicacion ? "Ubicación obtenida" : "Ubicación actual");
        txtCoordenadas.setText(tieneUbicacion
                ? coordinates(location.getLatitude(), location.getLongitude())
                : status);

        txtFecha.setVisibility(tieneUbicacion ? View.VISIBLE : View.GONE);
        if (tieneUbicacion) txtFecha.setText(time(System.currentTimeMillis()));

        btnUbicacion.setVisibility(tieneUbicacion ? View.GONE : View.VISIBLE);
        btnAjustes.setVisibility(status.contains("desactivada") ? View.VISIBLE : View.GONE);
        btnGuardar.setVisibility(tieneUbicacion ? View.VISIBLE : View.GONE);

        btnUbicacion.setOnClickListener(v -> requestLocationFromUser());
        btnAjustes.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        );
        btnFoto.setOnClickListener(v -> {
            if (!saving) requestCamera();
        });
        btnGuardar.setOnClickListener(v -> guardarEstacionamiento());

        mostrarFoto("Opcional · cajón, columna o nivel", photoUri);
    }

    private void guardarEstacionamiento() {
        if (saving || location == null) return;

        Parking entry = new Parking();
        entry.latitude = location.getLatitude();
        entry.longitude = location.getLongitude();
        entry.recordedAt = System.currentTimeMillis();
        entry.active = true;
        entry.photoUri = photoUri;

        saving = true;

        AutoDatabase.executor.execute(() -> {
            try {
                entry.id = records.insert(entry);

                runOnUiThread(() -> {
                    saving = false;
                    if (!alive()) return;

                    photoUri = null;
                    message("Estacionamiento guardado.");
                    activeParking(entry);
                });
            } catch (RuntimeException ex) {
                runOnUiThread(() -> {
                    saving = false;
                    if (alive()) message("No se pudo guardar el cambio. Vuelve a intentarlo.");
                });
            }
        });
    }

    private void requestLocationFromUser() {
        if (!hasLocationPermission()) {
            locationPermission.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        } else {
            parkingForm();
        }
    }

    private boolean hasLocationPermission() {
        return granted(Manifest.permission.ACCESS_FINE_LOCATION)
                || granted(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private void parkingForm() {
        cancelLocation();

        if (location != null) {
            renderParking("");
            return;
        }

        if (!hasLocationPermission()) {
            renderParking("Permite el acceso a la ubicación para capturar las coordenadas.");
            return;
        }

        LocationManager manager = getSystemService(LocationManager.class);
        String provider = granted(Manifest.permission.ACCESS_FINE_LOCATION)
                && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                ? LocationManager.GPS_PROVIDER
                : LocationManager.NETWORK_PROVIDER;

        if (!manager.isProviderEnabled(provider)) {
            renderParking(LocationManagerCompat.isLocationEnabled(manager)
                    ? "Proveedor no disponible. Revisa el permiso de ubicación."
                    : "La ubicación del teléfono está desactivada.");
            return;
        }

        renderParking("Obteniendo coordenadas…");

        CancellationSignal request = new CancellationSignal();
        locationRequest = request;

        handler.postDelayed(() -> {
            if (locationRequest != request) return;

            cancelLocation();
            renderParking("No se obtuvo la ubicación. Puedes reintentar.");
        }, 15000);

        try {
            LocationManagerCompat.getCurrentLocation(
                    manager,
                    provider,
                    request,
                    ContextCompat.getMainExecutor(this),
                    result -> {
                        if (locationRequest != request || !alive()) return;

                        locationRequest = null;
                        location = result;
                        renderParking(result == null
                                ? "No se obtuvo la ubicación. Puedes reintentar."
                                : "");
                    }
            );
        } catch (SecurityException | IllegalArgumentException ex) {
            cancelLocation();
            renderParking("No se pudo acceder a la ubicación. Revisa los permisos.");
        }
    }

    private void cancelLocation() {
        CancellationSignal request = locationRequest;
        locationRequest = null;

        if (request != null) request.cancel();
        handler.removeCallbacksAndMessages(null);
    }

    private void activeParking(Parking entry) {
        mostrarPantalla("active", R.id.nav_parking, R.layout.layout_estacionamiento_activo);

        TextView txtCoordenadas = findViewById(R.id.txtCoordenadas);
        TextView txtFecha = findViewById(R.id.txtFechaEstacionamiento);
        Button btnMapa = findViewById(R.id.btnMapa);
        Button btnFinalizar = findViewById(R.id.btnFinalizarEstacionamiento);

        txtCoordenadas.setText(coordinates(entry.latitude, entry.longitude));
        txtFecha.setText(time(entry.recordedAt));
        mostrarFoto("Sin foto de referencia", entry.photoUri);

        btnMapa.setOnClickListener(v -> abrirMapa(entry));
        btnFinalizar.setOnClickListener(v -> finalizarEstacionamiento(entry));
    }

    private void abrirMapa(Parking estacionamiento) {
        if (saving) return;

        String coordenadas = String.format(
                Locale.ROOT,
                "%.6f,%.6f",
                estacionamiento.latitude,
                estacionamiento.longitude
        );

        Uri ubicacion = Uri.parse("geo:" + coordenadas + "?q=" + Uri.encode(coordenadas));

        try {
            startActivity(new Intent(Intent.ACTION_VIEW, ubicacion));
        } catch (ActivityNotFoundException ex) {
            message("No se encontró una aplicación de mapas.");
        }
    }

    private void finalizarEstacionamiento(Parking entry) {
        if (saving) return;
        saving = true;

        AutoDatabase.executor.execute(() -> {
            try {
                records.finishParking(entry.id);

                runOnUiThread(() -> {
                    saving = false;
                    if (alive()) {
                        message("Estacionamiento finalizado.");
                        home();
                    }
                });
            } catch (RuntimeException ex) {
                runOnUiThread(() -> {
                    saving = false;
                    if (alive()) message("No se pudo guardar el cambio. Vuelve a intentarlo.");
                });
            }
        });
    }

    private void history() {
        mostrarPantalla("history", R.id.nav_expenses, R.layout.layout_historial);

        TextView txtTotal = findViewById(R.id.txtTotal);
        TextView txtVacio = findViewById(R.id.txtHistorialVacio);
        ListView lvwGastos = findViewById(R.id.lvwGastos);
        Button btnRegistrar = findViewById(R.id.btnRegistrarGasto);

        txtVacio.setVisibility(View.GONE);
        btnRegistrar.setOnClickListener(v -> openExpense(null));

        int revision = version;

        AutoDatabase.executor.execute(() -> {
            try {
                List<Expense> gastos = records.expenses();
                long totalMensual = monthlyTotal();

                runOnUiThread(() -> {
                    if (!alive() || version != revision) return;

                    txtTotal.setText(money(totalMensual));
                    lvwGastos.setAdapter(new GastosAdapter(gastos));
                    lvwGastos.setEmptyView(txtVacio);
                    lvwGastos.setOnItemClickListener((parent, view, position, id) ->
                            detail((Expense) parent.getItemAtPosition(position))
                    );
                });
            } catch (RuntimeException ex) {
                runOnUiThread(() -> {
                    if (alive() && version == revision) {
                        message("No se pudo consultar la información.");
                    }
                });
            }
        });
    }

    private class GastosAdapter extends ArrayAdapter<Expense> {
        GastosAdapter(List<Expense> gastos) {
            super(MainActivity.this, R.layout.fila_gasto, gastos);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View fila = convertView;

            if (fila == null) {
                fila = getLayoutInflater().inflate(R.layout.fila_gasto, parent, false);
            }

            Expense gasto = getItem(position);
            TextView txtCategoria = fila.findViewById(R.id.txtCategoria);
            TextView txtMonto = fila.findViewById(R.id.txtMonto);
            TextView txtFecha = fila.findViewById(R.id.txtFechaGasto);

            txtCategoria.setText(gasto.category);
            txtMonto.setText(money(gasto.cents));
            txtFecha.setText(formatDay(gasto.day));

            return fila;
        }
    }

    private void detail(Expense item) {
        mostrarPantalla("detail", R.id.nav_expenses, R.layout.layout_detalle_gasto);

        TextView txtCategoria = findViewById(R.id.txtCategoria);
        TextView txtMonto = findViewById(R.id.txtMonto);
        TextView txtFecha = findViewById(R.id.txtFechaGasto);
        Button btnEditar = findViewById(R.id.btnEditar);
        Button btnEliminar = findViewById(R.id.btnEliminar);
        Button btnVolver = findViewById(R.id.btnVolverHistorial);

        txtCategoria.setText(item.category);
        txtMonto.setText(money(item.cents));
        txtFecha.setText(formatDay(item.day));
        mostrarFoto("Sin fotografía", item.photoUri);

        btnEditar.setOnClickListener(v -> {
            if (!saving) openExpense(item);
        });

        btnEliminar.setOnClickListener(v -> {
            if (saving) return;

            new AlertDialog.Builder(this)
                    .setTitle("¿Eliminar este gasto?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Eliminar", (dialog, which) -> eliminarGasto(item))
                    .show();
        });

        btnVolver.setOnClickListener(v -> {
            if (!saving) history();
        });
    }

    private void eliminarGasto(Expense gasto) {
        if (saving) return;
        saving = true;

        AutoDatabase.executor.execute(() -> {
            try {
                records.delete(gasto);

                String confirmacion;
                try {
                    deletePhoto(gasto.photoUri);
                    confirmacion = "Gasto eliminado.";
                } catch (RuntimeException ex) {
                    confirmacion = "Se eliminó el gasto, pero no se pudo borrar su foto.";
                }

                String mensajeFinal = confirmacion;
                runOnUiThread(() -> {
                    saving = false;
                    if (alive()) {
                        message(mensajeFinal);
                        history();
                    }
                });
            } catch (RuntimeException ex) {
                runOnUiThread(() -> {
                    saving = false;
                    if (alive()) message("No se pudo guardar el cambio. Vuelve a intentarlo.");
                });
            }
        });
    }

    private void recuperarGastoParaEditar(long editingId) {
        int revision = version;

        AutoDatabase.executor.execute(() -> {
            try {
                Expense encontrado = null;

                for (Expense gasto : records.expenses()) {
                    if (gasto.id == editingId) {
                        encontrado = gasto;
                        break;
                    }
                }

                Expense gastoGuardado = encontrado;

                runOnUiThread(() -> {
                    if (!alive() || version != revision) return;

                    if (gastoGuardado == null) {
                        history();
                    } else {
                        editing = gastoGuardado;
                        renderExpense();
                    }
                });
            } catch (RuntimeException ex) {
                runOnUiThread(() -> {
                    if (alive() && version == revision) {
                        message("No se pudo consultar la información.");
                    }
                });
            }
        });
    }

    private void openExpense(Expense item) {
        mostrarPantalla("expense", R.id.nav_expenses, R.layout.layout_formulario_gasto);

        editing = item;
        photoUri = item == null ? null : item.photoUri;
        amountText = item == null ? "" : BigDecimal.valueOf(item.cents, 2).toPlainString();
        category = 0;

        if (item != null) {
            for (int i = 0; i < CATEGORIES.length; i++) {
                if (CATEGORIES[i].equals(item.category)) {
                    category = i + 1;
                    break;
                }
            }
        }

        LocalDate fecha = item == null ? LocalDate.now() : LocalDate.ofEpochDay(item.day);
        dateText = fecha.toString();

        enlazarFormularioGasto();
    }

    private void renderExpense() {
        mostrarPantalla("expense", R.id.nav_expenses, R.layout.layout_formulario_gasto);
        enlazarFormularioGasto();
    }

    private void enlazarFormularioGasto() {
        TextView txtTitulo = findViewById(R.id.txtTituloFormulario);
        edtMonto = findViewById(R.id.edtMonto);
        spnCategoria = findViewById(R.id.spnCategoria);
        Button btnFecha = findViewById(R.id.btnFecha);
        Button btnFoto = findViewById(R.id.btnFoto);
        Button btnGuardar = findViewById(R.id.btnGuardarGasto);

        txtTitulo.setText(editing == null ? "Registrar gasto" : "Editar gasto");
        edtMonto.setText(amountText);

        String[] choices = new String[CATEGORIES.length + 1];
        choices[0] = "Selecciona una categoría";
        System.arraycopy(CATEGORIES, 0, choices, 1, CATEGORIES.length);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, choices
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnCategoria.setAdapter(adapter);
        spnCategoria.setSelection(category);

        if (dateText.isEmpty()) dateText = LocalDate.now().toString();
        btnFecha.setText("Fecha · " + formatDay(LocalDate.parse(dateText).toEpochDay()));

        btnFecha.setOnClickListener(v -> {
            if (saving) return;

            rememberExpense();
            LocalDate date = LocalDate.parse(dateText);

            new DatePickerDialog(this, (view, year, month, day) -> {
                dateText = LocalDate.of(year, month + 1, day).toString();
                renderExpense();
            }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
        });

        mostrarFoto("Fotografía opcional", photoUri);
        btnFoto.setVisibility(editing == null || photoUri == null ? View.VISIBLE : View.GONE);
        btnFoto.setOnClickListener(v -> {
            if (!saving) requestCamera();
        });

        btnGuardar.setText(editing == null ? "Guardar gasto" : "Guardar cambios");
        btnGuardar.setOnClickListener(v -> saveExpense());
    }

    private void rememberExpense() {
        if (edtMonto != null) amountText = edtMonto.getText().toString();
        if (spnCategoria != null) category = spnCategoria.getSelectedItemPosition();
    }

    private void saveExpense() {
        if (saving) return;

        rememberExpense();
        long cents;

        try {
            cents = new BigDecimal(amountText.trim().replace(',', '.'))
                    .movePointRight(2)
                    .longValueExact();

            if (cents < 0) throw new NumberFormatException();
        } catch (NumberFormatException | ArithmeticException ex) {
            edtMonto.setError("Ingresa un monto válido con hasta dos decimales.");
            return;
        }

        if (category < 1) {
            message("Selecciona una categoría.");
            return;
        }

        boolean gastoNuevo = editing == null;
        Expense entry = new Expense();
        entry.id = gastoNuevo ? 0 : editing.id;
        entry.cents = cents;
        entry.category = CATEGORIES[category - 1];
        entry.day = LocalDate.parse(dateText).toEpochDay();
        entry.photoUri = photoUri;

        saving = true;

        AutoDatabase.executor.execute(() -> {
            try {
                if (gastoNuevo) {
                    records.insert(entry);
                } else {
                    records.update(entry);
                }

                runOnUiThread(() -> {
                    saving = false;
                    if (!alive()) return;

                    photoUri = null;
                    message(gastoNuevo ? "Gasto guardado." : "Gasto actualizado.");
                    history();
                });
            } catch (RuntimeException ex) {
                runOnUiThread(() -> {
                    saving = false;
                    if (alive()) message("No se pudo guardar el cambio. Vuelve a intentarlo.");
                });
            }
        });
    }

    private boolean acceptsPhoto() {
        return "parking".equals(screen) || "expense".equals(screen);
    }

    private boolean granted(String permission) {
        return ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCamera() {
        if (pendingPhoto != null) return;
        if ("expense".equals(screen)) rememberExpense();

        if (granted(Manifest.permission.CAMERA)) {
            launchCamera();
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            File dir = new File(getFilesDir(), "photos");
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("photo directory");

            File file = File.createTempFile("autolocator_", ".jpg", dir);
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".photos", file);
            pendingPhoto = uri.toString();
            camera.launch(uri);
        } catch (IOException | ActivityNotFoundException | IllegalArgumentException ex) {
            deletePhoto(pendingPhoto);
            pendingPhoto = null;
            message("No se pudo abrir la cámara. Puedes continuar sin foto.");
        }
    }

    private void discardDraftPhoto() {
        if (photoUri != null && (editing == null || !photoUri.equals(editing.photoUri))) {
            deletePhoto(photoUri);
        }
    }

    private void deletePhoto(String value) {
        if (value != null) getContentResolver().delete(Uri.parse(value), null, null);
    }

    private void mostrarFoto(String empty, String value) {
        TextView txtFotoEstado = findViewById(R.id.txtFotoEstado);
        ImageView imgFoto = findViewById(R.id.imgFoto);

        txtFotoEstado.setText(empty);
        txtFotoEstado.setVisibility(value == null ? View.VISIBLE : View.GONE);
        imgFoto.setVisibility(value == null ? View.GONE : View.VISIBLE);

        if (value != null) imgFoto.setImageURI(Uri.parse(value));
    }

    private long monthlyTotal() {
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        return records.total(start.toEpochDay(), start.plusMonths(1).toEpochDay());
    }

    private boolean alive() {
        return !isFinishing() && !isDestroyed();
    }

    private String money(long cents) {
        return NumberFormat.getCurrencyInstance(LOCALE).format(BigDecimal.valueOf(cents, 2));
    }

    private String formatDay(long day) {
        return LocalDate.ofEpochDay(day)
                .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(LOCALE));
    }

    private String time(long millis) {
        return Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("d MMM uuuu · HH:mm", LOCALE));
    }

    private String coordinates(double lat, double lon) {
        return String.format(Locale.ROOT, "%.5f, %.5f", lat, lon);
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}