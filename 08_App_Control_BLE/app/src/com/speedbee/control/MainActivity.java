package com.speedbee.control;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MainActivity extends Activity {

    // Servicio BLE tipo "UART" (debe coincidir con el firmware)
    private static final UUID SERVICE_UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E");
    private static final UUID RX_UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E");
    private static final String NOMBRE_ROBOT = "SpeedBee";

    private static final int REQ_PERMS = 1;
    private static final int REQ_ENABLE_BT = 2;
    private static final long SCAN_MS = 10000;
    private static final long SEND_PERIOD_MS = 20;     // 50 Hz
    private static final long KEEPALIVE_MS = 200;

    // Colores
    private static final int C_BG = 0xFF12161C;
    private static final int C_PANEL = 0xFF1A2029;
    private static final int C_TEXT = 0xFFE6EAF0;
    private static final int C_DIM = 0xFF8A94A6;
    private static final int C_AMBER = 0xFFEEB429;   // ambar del logo
    private static final int C_GREEN = 0xFF4CAF50;
    private static final int C_RED = 0xFFE5534B;

    private final Handler ui = new Handler(Looper.getMainLooper());

    private BluetoothAdapter adapter;
    private BluetoothLeScanner scanner;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic rxChar;
    private boolean scanning = false;
    private boolean ready = false;
    private boolean writeInFlight = false;
    private long writeStartedAt = 0;
    private final Map<String, BluetoothDevice> found = new LinkedHashMap<>();
    private final Map<String, String> foundNames = new LinkedHashMap<>();

    // Estado de control
    private ControlButton btnFwd, btnBack, btnLeft, btnRight;
    private final List<ControlButton> pad8 = new ArrayList<>();
    private boolean pendingSend = false;
    private long stopUntil = 0;
    private boolean stopLatched = false;   // tras STOP, hay que soltar todo para volver a mover
    private int vmax = 100;
    private byte[] lastSent = null;
    private long lastSentAt = 0;

    // UI
    private TextView statusText, speedLabel, telemetry;
    private SeekBar speedBar;
    private View statusDot;
    private Button connectBtn;

    //==================================================================

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        w.setStatusBarColor(C_BG);
        w.setNavigationBarColor(C_BG);

        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        adapter = bm != null ? bm.getAdapter() : null;

        SharedPreferences sp = getSharedPreferences("speedbee", MODE_PRIVATE);
        vmax = sp.getInt("vmax", 100);

        FrameLayout screen = new FrameLayout(this);
        screen.addView(buildUi(), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final View splash = buildSplash();
        screen.addView(splash, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(screen);
        setStatus("Desconectado", C_RED);
        ui.post(sender);
        android.hardware.input.InputManager im =
                (android.hardware.input.InputManager) getSystemService(Context.INPUT_SERVICE);
        if (im != null) im.registerInputDeviceListener(devListener, ui);
        refreshGamepad();

        // Pantalla de inicio: se muestra 2.5 s y se desvanece
        ui.postDelayed(new Runnable() {
            public void run() {
                splash.animate().alpha(0f).setDuration(450).withEndAction(new Runnable() {
                    public void run() {
                        splash.setVisibility(View.GONE);
                    }
                }).start();
            }
        }, 2500);
    }

    private View buildSplash() {
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.VERTICAL);
        s.setGravity(Gravity.CENTER);
        s.setBackgroundColor(C_BG);
        s.setClickable(true);   // bloquea toques mientras se ve

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setAdjustViewBounds(true);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setScaleX(0.85f);
        logo.setScaleY(0.85f);
        logo.setAlpha(0f);
        s.addView(logo, new LinearLayout.LayoutParams(dp(210), dp(210)));
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(700).start();

        TextView phrase = new TextView(this);
        phrase.setText("CONTROL TOTAL SOBRE TUS ROBOTS");
        phrase.setTextColor(C_AMBER);
        phrase.setTextSize(18);
        phrase.setLetterSpacing(0.12f);
        phrase.setTypeface(Typeface.DEFAULT_BOLD);
        phrase.setGravity(Gravity.CENTER);
        phrase.setAlpha(0f);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(14);
        s.addView(phrase, plp);
        phrase.animate().alpha(1f).setStartDelay(500).setDuration(600).start();

        ProgressBar pb = new ProgressBar(this);
        pb.setIndeterminate(true);
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams(dp(26), dp(26));
        pblp.topMargin = dp(18);
        s.addView(pb, pblp);

        TextView ini = new TextView(this);
        ini.setText("Iniciando...");
        ini.setTextColor(C_DIM);
        ini.setTextSize(12);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = dp(6);
        s.addView(ini, ilp);
        return s;
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Seguridad: al salir de la app el robot se detiene
        releaseAll();
        resetGamepad();
        sendNow();
    }

    @Override
    protected void onDestroy() {
        android.hardware.input.InputManager im =
                (android.hardware.input.InputManager) getSystemService(Context.INPUT_SERVICE);
        if (im != null) im.unregisterInputDeviceListener(devListener);
        ui.removeCallbacksAndMessages(null);
        stopScan();
        disconnect();
        super.onDestroy();
    }

    //=========================== UI ===================================

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);
        root.setPadding(dp(10), dp(6), dp(10), dp(8));

        // ---- Barra superior ----
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(8), dp(4), dp(8), dp(4));
        GradientDrawable topBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF222A35, 0xFF171C24});
        topBg.setCornerRadius(dp(14));
        topBg.setStroke(dp(1), 0xFF2E3846);
        top.setBackground(topBg);

        ImageView mini = new ImageView(this);
        mini.setImageResource(R.drawable.logo);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(36), dp(36));
        mlp.rightMargin = dp(8);
        top.addView(mini, mlp);

        TextView title = new TextView(this);
        title.setText("SpeedyBee");
        title.setTextColor(C_AMBER);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(title);

        statusDot = new View(this);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(10), dp(10));
        dotLp.leftMargin = dp(16);
        dotLp.rightMargin = dp(7);
        top.addView(statusDot, dotLp);

        statusText = new TextView(this);
        statusText.setTextColor(C_TEXT);
        statusText.setTextSize(13);
        statusText.setSingleLine(true);
        statusText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        top.addView(statusText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        gamepadText = new TextView(this);
        gamepadText.setTextColor(0xFF12161C);
        gamepadText.setTextSize(12);
        gamepadText.setTypeface(Typeface.DEFAULT_BOLD);
        gamepadText.setPadding(dp(8), dp(3), dp(8), dp(3));
        GradientDrawable gpBg = new GradientDrawable();
        gpBg.setColor(C_AMBER);
        gpBg.setCornerRadius(dp(10));
        gamepadText.setBackground(gpBg);
        gamepadText.setVisibility(View.GONE);
        LinearLayout.LayoutParams gpLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gpLp.rightMargin = dp(10);
        top.addView(gamepadText, gpLp);

        speedLabel = new TextView(this);
        speedLabel.setTextColor(C_DIM);
        speedLabel.setTextSize(13);
        top.addView(speedLabel);

        SeekBar speed = new SeekBar(this);
        speedBar = speed;
        speed.setMax(80);                // 20..100 %
        speed.setProgress(vmax - 20);
        speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                vmax = p + 20;
                speedLabel.setText("Velocidad " + vmax + "%");
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {
                getSharedPreferences("speedbee", MODE_PRIVATE).edit().putInt("vmax", vmax).apply();
            }
        });
        speedLabel.setText("Velocidad " + vmax + "%");
        top.addView(speed, new LinearLayout.LayoutParams(dp(170), ViewGroup.LayoutParams.WRAP_CONTENT));

        connectBtn = new Button(this);
        connectBtn.setText("Conectar");
        connectBtn.setAllCaps(false);
        connectBtn.setTextColor(0xFF12161C);
        connectBtn.setTypeface(Typeface.DEFAULT_BOLD);
        connectBtn.setBackground(roundBg(C_AMBER, 0xFFF5C85A, dp(18)));
        connectBtn.setPadding(dp(18), 0, dp(18), 0);
        connectBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (gatt != null) disconnect();
                else startConnectFlow();
            }
        });
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        cbLp.leftMargin = dp(10);
        top.addView(connectBtn, cbLp);

        root.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- Zona de control ----
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        body.setMotionEventSplittingEnabled(true);   // multitouch: acelerar y girar a la vez
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        bodyLp.topMargin = dp(8);
        int g = dp(4);

        // Izquierda: adelante / atras
        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);
        leftCol.setMotionEventSplittingEnabled(true);
        btnFwd = new ControlButton(this, ControlButton.ROUND, 0);
        btnBack = new ControlButton(this, ControlButton.ROUND, 180);
        btnFwd.setListener(changeListener);
        btnBack.setListener(changeListener);
        leftCol.addView(btnFwd, weighted(0, 1f, g, true));
        leftCol.addView(btnBack, weighted(0, 1f, g, true));
        body.addView(leftCol, weighted(0, 1.2f, g, false));

        // Derecha: izquierda / derecha
        btnLeft = new ControlButton(this, ControlButton.ROUND, 270);
        btnRight = new ControlButton(this, ControlButton.ROUND, 90);
        btnLeft.setListener(changeListener);
        btnRight.setListener(changeListener);
        body.addView(btnLeft, weighted(0, 1f, g, false));
        body.addView(btnRight, weighted(0, 1f, g, false));

        root.addView(body, bodyLp);

        telemetry = new TextView(this);
        telemetry.setTextColor(C_DIM);
        telemetry.setTextSize(11);
        telemetry.setGravity(Gravity.CENTER);
        telemetry.setText("X 0   Y 0");
        root.addView(telemetry);

        return root;
    }

    private LinearLayout.LayoutParams weighted(int size, float w, int m, boolean vertical) {
        LinearLayout.LayoutParams lp = vertical
                ? new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, size, w)
                : new LinearLayout.LayoutParams(size, ViewGroup.LayoutParams.MATCH_PARENT, w);
        lp.setMargins(m, m, m, m);
        return lp;
    }

    private StateListDrawable roundBg(int normal, int pressed, int radius) {
        GradientDrawable n = new GradientDrawable();
        n.setColor(normal);
        n.setCornerRadius(radius);
        GradientDrawable p = new GradientDrawable();
        p.setColor(pressed);
        p.setCornerRadius(radius);
        StateListDrawable sl = new StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_pressed}, p);
        sl.addState(new int[]{}, n);
        return sl;
    }

    private void setStatus(String txt, int color) {
        statusText.setText(txt);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        statusDot.setBackground(d);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    //======================= PERMISOS =================================

    private String[] neededPerms() {
        if (Build.VERSION.SDK_INT >= 31) {
            return new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT};
        }
        return new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
    }

    private boolean hasPerms() {
        if (Build.VERSION.SDK_INT < 23) return true;
        for (String p : neededPerms()) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        }
        return true;
    }

    private void startConnectFlow() {
        if (adapter == null) {
            toast("Este celular no tiene Bluetooth");
            return;
        }
        if (!hasPerms()) {
            requestPermissions(neededPerms(), REQ_PERMS);
            return;
        }
        if (!adapter.isEnabled()) {
            try {
                startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQ_ENABLE_BT);
            } catch (SecurityException e) {
                toast("Activa el Bluetooth");
            }
            return;
        }
        if (Build.VERSION.SDK_INT < 31 && Build.VERSION.SDK_INT >= 28) {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (lm != null && !lm.isLocationEnabled()) {
                toast("Activa la Ubicacion (GPS): Android la necesita para buscar dispositivos BLE");
            }
        }
        startScan();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == REQ_PERMS) {
            if (hasPerms()) startConnectFlow();
            else toast("Sin permiso de Bluetooth no se puede conectar al robot");
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == REQ_ENABLE_BT && result == RESULT_OK) startConnectFlow();
    }

    //======================= ESCANEO ==================================

    private final Map<String, Integer> foundRssi = new LinkedHashMap<>();
    private final List<String> shownAddrs = new ArrayList<>();
    private ArrayAdapter<String> listAdapter;
    private AlertDialog pickDialog;
    private TextView pickInfo;
    private ProgressBar pickProgress;
    private final Runnable scanTimeout = new Runnable() {
        public void run() {
            stopScan();
            if (pickInfo != null) {
                pickInfo.setText(shownAddrs.isEmpty()
                        ? "No se encontraron dispositivos. Revisa que el robot este encendido y toca \"Buscar de nuevo\"."
                        : "Busqueda terminada. Toca un dispositivo para conectarte.");
            }
            if (pickProgress != null) pickProgress.setVisibility(View.GONE);
        }
    };

    private final ScanCallback scanCb = new ScanCallback() {
        @Override
        public void onScanResult(int type, final ScanResult r) {
            ui.post(new Runnable() { public void run() { handleResult(r); } });
        }

        @Override
        public void onBatchScanResults(final List<ScanResult> results) {
            ui.post(new Runnable() { public void run() { for (ScanResult r : results) handleResult(r); } });
        }

        @Override
        public void onScanFailed(final int errorCode) {
            ui.post(new Runnable() {
                public void run() {
                    scanning = false;
                    if (pickInfo != null) pickInfo.setText("Error al buscar (codigo " + errorCode + "). Intenta de nuevo.");
                    if (pickProgress != null) pickProgress.setVisibility(View.GONE);
                }
            });
        }
    };

    private boolean isRobot(String name) {
        String n = name.toLowerCase().replace(" ", "");
        return n.contains("speedbee") || n.contains("speedybee");
    }

    private void handleResult(ScanResult r) {
        if (!scanning) return;
        BluetoothDevice d = r.getDevice();
        String name = null;
        if (r.getScanRecord() != null) name = r.getScanRecord().getDeviceName();
        if (name == null) {
            try { name = d.getName(); } catch (SecurityException ignored) { }
        }
        if (name == null || name.trim().isEmpty()) return;
        String addr = d.getAddress();
        found.put(addr, d);
        foundNames.put(addr, name.trim());
        foundRssi.put(addr, r.getRssi());
        refreshList();
    }

    private void refreshList() {
        shownAddrs.clear();
        shownAddrs.addAll(found.keySet());
        java.util.Collections.sort(shownAddrs, new java.util.Comparator<String>() {
            public int compare(String a, String b) {
                boolean ra = isRobot(foundNames.get(a)), rb = isRobot(foundNames.get(b));
                if (ra != rb) return ra ? -1 : 1;
                return foundRssi.get(b) - foundRssi.get(a);   // mas cerca primero
            }
        });
        if (listAdapter == null) return;
        listAdapter.clear();
        for (String a : shownAddrs) {
            int rssi = foundRssi.get(a);
            String bars = rssi > -60 ? "●●●" : rssi > -75 ? "●●○" : "●○○";
            String star = isRobot(foundNames.get(a)) ? "🐝  " : "";
            listAdapter.add(star + foundNames.get(a) + "\n" + a + "    " + bars + "  " + rssi + " dBm");
        }
        listAdapter.notifyDataSetChanged();
        if (pickInfo != null && scanning) {
            pickInfo.setText("Buscando... " + shownAddrs.size() + " encontrados");
        }
    }

    private void startScan() {
        try {
            scanner = adapter.getBluetoothLeScanner();
            if (scanner == null) {
                toast("Activa el Bluetooth");
                return;
            }
            stopScan();
            found.clear();
            foundNames.clear();
            foundRssi.clear();
            shownAddrs.clear();
            ScanSettings settings = new ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build();
            scanner.startScan(null, settings, scanCb);
            scanning = true;
            setStatus("Buscando dispositivos BLE...", C_AMBER);
            ui.removeCallbacks(scanTimeout);
            ui.postDelayed(scanTimeout, SCAN_MS);
            if (pickDialog == null || !pickDialog.isShowing()) showPicker();
            else {
                listAdapter.clear();
                pickProgress.setVisibility(View.VISIBLE);
                pickInfo.setText("Buscando...");
            }
        } catch (SecurityException e) {
            toast("Falta permiso de Bluetooth");
        }
    }

    private void stopScan() {
        ui.removeCallbacks(scanTimeout);
        if (scanning && scanner != null) {
            try { scanner.stopScan(scanCb); } catch (Exception ignored) { }
        }
        scanning = false;
    }

    private void showPicker() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);

        LinearLayout infoRow = new LinearLayout(this);
        infoRow.setGravity(Gravity.CENTER_VERTICAL);
        pickProgress = new ProgressBar(this);
        pickProgress.setIndeterminate(true);
        infoRow.addView(pickProgress, new LinearLayout.LayoutParams(dp(20), dp(20)));
        pickInfo = new TextView(this);
        pickInfo.setText("Buscando...");
        pickInfo.setTextSize(13);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ilp.leftMargin = dp(10);
        infoRow.addView(pickInfo, ilp);
        box.addView(infoRow);

        ListView lv = new ListView(this);
        listAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, new ArrayList<String>());
        lv.setAdapter(listAdapter);
        lv.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            public void onItemClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                if (pos < 0 || pos >= shownAddrs.size()) return;
                String addr = shownAddrs.get(pos);
                stopScan();
                pickDialog.dismiss();
                connect(found.get(addr));
            }
        });
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220));
        llp.topMargin = dp(8);
        box.addView(lv, llp);

        pickDialog = new AlertDialog.Builder(this)
                .setTitle("Elige un dispositivo BLE")
                .setView(box)
                .setNeutralButton("Buscar de nuevo", null)
                .setNegativeButton("Cancelar", null)
                .create();
        pickDialog.setOnShowListener(new DialogInterface.OnShowListener() {
            public void onShow(DialogInterface d) {
                pickDialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { startScan(); }
                });
            }
        });
        pickDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface d) {
                stopScan();
                if (gatt == null) setStatus("Desconectado", C_RED);
                pickDialog = null;
                listAdapter = null;
                pickInfo = null;
                pickProgress = null;
            }
        });
        pickDialog.show();
        refreshList();
    }

    //======================= CONEXION =================================

    private void connect(BluetoothDevice d) {
        String name = foundNames.get(d.getAddress());
        setStatus("Conectando a " + (name != null ? name : d.getAddress()) + "...", C_AMBER);
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                gatt = d.connectGatt(this, false, gattCb, BluetoothDevice.TRANSPORT_LE);
            } else {
                gatt = d.connectGatt(this, false, gattCb);
            }
            connectBtn.setText("Desconectar");
        } catch (SecurityException e) {
            toast("Falta permiso de Bluetooth");
        }
    }

    private void disconnect() {
        ready = false;
        rxChar = null;
        if (gatt != null) {
            try {
                gatt.disconnect();
                gatt.close();
            } catch (SecurityException ignored) { }
            gatt = null;
        }
        if (connectBtn != null) connectBtn.setText("Conectar");
        if (statusText != null) setStatus("Desconectado", C_RED);
    }

    private final BluetoothGattCallback gattCb = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(final BluetoothGatt g, int status, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                try {
                    g.discoverServices();
                } catch (SecurityException ignored) { }
                ui.post(new Runnable() {
                    public void run() { setStatus("Conectado, preparando...", C_AMBER); }
                });
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                ui.post(new Runnable() {
                    public void run() {
                        boolean wasReady = ready;
                        if (gatt == g) disconnect();
                        else try { g.close(); } catch (SecurityException ignored) { }
                        if (wasReady) toast("Se perdio la conexion con el robot");
                    }
                });
            }
        }

        @Override
        public void onServicesDiscovered(final BluetoothGatt g, int status) {
            ui.post(new Runnable() {
                public void run() {
                    BluetoothGattService s = g.getService(SERVICE_UUID);
                    if (s == null || s.getCharacteristic(RX_UUID) == null) {
                        toast("Este dispositivo no tiene el firmware SpeedBee");
                        disconnect();
                        return;
                    }
                    rxChar = s.getCharacteristic(RX_UUID);
                    rxChar.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);
                    try {   // intervalo de conexion corto = respuesta inmediata
                        g.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH);
                    } catch (SecurityException ignored) { }
                    ready = true;
                    writeInFlight = false;
                    lastSent = null;
                    String n = null;
                    try { n = g.getDevice().getName(); } catch (SecurityException ignored) { }
                    setStatus("Conectado a " + (n != null ? n : "robot"), C_GREEN);
                }
            });
        }

        @Override
        public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int status) {
            ui.post(new Runnable() {
                public void run() {
                    writeInFlight = false;
                    if (pendingSend) { pendingSend = false; sendNow(); }
                }
            });
        }
    };

    //======================= ENVIO ====================================

    /** Cada cambio de boton se envia al instante (no espera al siguiente ciclo). */
    private final ControlButton.Listener changeListener = new ControlButton.Listener() {
        public void onChange(ControlButton b, boolean down) {
            if (stopLatched && !anyMoveDown()) stopLatched = false;
            requestSend();
        }
    };

    private boolean anyMoveDown() {
        for (ControlButton b : new ControlButton[]{btnFwd, btnBack, btnLeft, btnRight}) if (b != null && b.isDown()) return true;
        for (ControlButton b : pad8) if (b.isDown()) return true;
        return false;
    }

    private void emergencyStop() {
        stopUntil = System.currentTimeMillis() + 400;
        stopLatched = anyMoveDown();
        requestSend();
    }

    private void requestSend() {
        if (writeInFlight) pendingSend = true;
        else sendNow();
    }

    //======================= MANDO PS4 / GAMEPAD ======================
    // El mando se conecta al CELULAR (Bluetooth clasico) y la app reenvia
    // sus comandos al robot por BLE.
    //  R2 = acelerar (analogico)   L2 = reversa (analogico)
    //  Palanca izquierda = direccion (y tambien avance si no usas gatillos)
    //  Cruceta = movimiento digital
    //  Circulo = STOP   L1 / R1 = velocidad -10% / +10%

    private float gpStickX = 0, gpStickY = 0, gpR2 = 0, gpL2 = 0, gpHatX = 0, gpHatY = 0;
    private boolean gpUp, gpDown, gpLeft, gpRight, gpStop;
    private String gamepadName = null;
    private TextView gamepadText;

    private static boolean isGamepad(InputDevice d) {
        if (d == null) return false;
        int s = d.getSources();
        return (s & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (s & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
    }

    private void refreshGamepad() {
        String name = null;
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (isGamepad(d) && !d.isVirtual()) { name = d.getName(); break; }
        }
        gamepadName = name;
        if (gamepadText != null) {
            gamepadText.setVisibility(name != null ? View.VISIBLE : View.GONE);
            gamepadText.setText("🎮 Mando");
        }
    }

    private final android.hardware.input.InputManager.InputDeviceListener devListener =
            new android.hardware.input.InputManager.InputDeviceListener() {
                public void onInputDeviceAdded(int id) { refreshGamepad(); }
                public void onInputDeviceRemoved(int id) { resetGamepad(); refreshGamepad(); requestSend(); }
                public void onInputDeviceChanged(int id) { refreshGamepad(); }
            };

    private void resetGamepad() {
        gpStickX = gpStickY = gpR2 = gpL2 = gpHatX = gpHatY = 0;
        gpUp = gpDown = gpLeft = gpRight = gpStop = false;
    }

    private static float axis(MotionEvent e, InputDevice dev, int a) {
        InputDevice.MotionRange r = dev.getMotionRange(a, e.getSource());
        if (r == null) return 0;
        float v = e.getAxisValue(a);
        float flat = Math.max(r.getFlat(), 0.10f);   // zona muerta
        if (Math.abs(v) < flat) return 0;
        return v;
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        InputDevice dev = e.getDevice();
        if (dev != null && (e.getSource() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                && e.getAction() == MotionEvent.ACTION_MOVE) {
            gpStickX = axis(e, dev, MotionEvent.AXIS_X);
            gpStickY = -axis(e, dev, MotionEvent.AXIS_Y);
            // Gatillos: segun la version de Android vienen en distintos ejes
            float r2 = Math.max(axis(e, dev, MotionEvent.AXIS_RTRIGGER), axis(e, dev, MotionEvent.AXIS_GAS));
            float l2 = Math.max(axis(e, dev, MotionEvent.AXIS_LTRIGGER), axis(e, dev, MotionEvent.AXIS_BRAKE));
            if (dev.getMotionRange(MotionEvent.AXIS_RTRIGGER) == null && dev.getMotionRange(MotionEvent.AXIS_GAS) == null) {
                // Mapeo antiguo del DualShock 4: L2 = RX, R2 = RY (de -1 a 1)
                if (dev.getMotionRange(MotionEvent.AXIS_RY) != null) r2 = (e.getAxisValue(MotionEvent.AXIS_RY) + 1f) / 2f;
                if (dev.getMotionRange(MotionEvent.AXIS_RX) != null) l2 = (e.getAxisValue(MotionEvent.AXIS_RX) + 1f) / 2f;
                if (r2 < 0.08f) r2 = 0;
                if (l2 < 0.08f) l2 = 0;
            }
            gpR2 = r2;
            gpL2 = l2;
            gpHatX = e.getAxisValue(MotionEvent.AXIS_HAT_X);
            gpHatY = -e.getAxisValue(MotionEvent.AXIS_HAT_Y);
            if (gamepadName == null) refreshGamepad();
            requestSend();
            return true;
        }
        return super.dispatchGenericMotionEvent(e);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        InputDevice dev = e.getDevice();
        boolean fromPad = dev != null && isGamepad(dev);
        if (!fromPad && !KeyEvent.isGamepadButton(e.getKeyCode())) return super.dispatchKeyEvent(e);
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        boolean first = down && e.getRepeatCount() == 0;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_UP:    gpUp = down; break;
            case KeyEvent.KEYCODE_DPAD_DOWN:  gpDown = down; break;
            case KeyEvent.KEYCODE_DPAD_LEFT:  gpLeft = down; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: gpRight = down; break;
            case KeyEvent.KEYCODE_BUTTON_B:   // Circulo = STOP
                gpStop = down;
                if (first) emergencyStop();
                break;
            case KeyEvent.KEYCODE_BUTTON_L1:
                if (first) changeSpeed(-10);
                break;
            case KeyEvent.KEYCODE_BUTTON_R1:
                if (first) changeSpeed(10);
                break;
            case KeyEvent.KEYCODE_BUTTON_START:   // Options = conectar / desconectar
                if (first) connectBtn.performClick();
                break;
            case KeyEvent.KEYCODE_BUTTON_L2:
            case KeyEvent.KEYCODE_BUTTON_R2:
            case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_BUTTON_X:
            case KeyEvent.KEYCODE_BUTTON_Y:
            case KeyEvent.KEYCODE_BUTTON_SELECT:
            case KeyEvent.KEYCODE_BUTTON_THUMBL:
            case KeyEvent.KEYCODE_BUTTON_THUMBR:
            case KeyEvent.KEYCODE_BUTTON_MODE:
                break;   // ignorados (y que no salgan de la app)
            default:
                return super.dispatchKeyEvent(e);
        }
        if (gamepadName == null) refreshGamepad();
        requestSend();
        return true;
    }

    private void changeSpeed(int delta) {
        vmax = Math.max(20, Math.min(100, vmax + delta));
        if (speedBar != null) speedBar.setProgress(vmax - 20);
        speedLabel.setText("Velocidad " + vmax + "%");
        getSharedPreferences("speedbee", MODE_PRIVATE).edit().putInt("vmax", vmax).apply();
        toast("Velocidad " + vmax + "%");
    }

    /** Devuelve {x, y} del mando o null si no se esta usando. */
    private int[] gamepadVector() {
        int x = 0, y = 0;
        float hx = gpHatX + (gpRight ? 1 : 0) - (gpLeft ? 1 : 0);
        float hy = gpHatY + (gpUp ? 1 : 0) - (gpDown ? 1 : 0);
        hx = Math.max(-1, Math.min(1, hx));
        hy = Math.max(-1, Math.min(1, hy));
        float throttle = gpR2 - gpL2;

        if (Math.abs(throttle) > 0.01f) {
            // Modo carrera: gatillos aceleran, palanca dirige
            y = Math.round(throttle * 100);
            x = Math.round(gpStickX * 70);
        } else if (gpStickX != 0 || gpStickY != 0) {
            // Modo palanca: avance y giro con la palanca izquierda
            y = Math.round(gpStickY * 100);
            x = Math.round(gpStickX * (Math.abs(gpStickY) > 0.15f ? 70 : 100));
        } else if (hx != 0 || hy != 0) {
            y = Math.round(hy * 100);
            x = Math.round(hx * (hy != 0 ? 55 : 100));
        } else {
            return null;
        }
        x = Math.max(-100, Math.min(100, x));
        y = Math.max(-100, Math.min(100, y));
        return new int[]{x, y};
    }

    private void releaseAll() {
        for (ControlButton b : new ControlButton[]{btnFwd, btnBack, btnLeft, btnRight}) if (b != null) b.release();
        for (ControlButton b : pad8) b.release();
    }

    private byte[] buildPacket() {
        int x = 0, y = 0;
        boolean stop = System.currentTimeMillis() < stopUntil || stopLatched;
        ControlButton padDown = null;
        for (ControlButton b : pad8) if (b.isDown()) padDown = b;
        if (padDown != null) {
            int[] v = (int[]) padDown.tag2;
            x = v[0];
            y = v[1];
        } else if (btnFwd != null) {
            // Izquierda: acelerador | Derecha: direccion (se pueden usar a la vez)
            if (btnFwd.isDown() && !btnBack.isDown()) y = 100;
            else if (btnBack.isDown() && !btnFwd.isDown()) y = -100;
            int dir = 0;
            if (btnRight.isDown() && !btnLeft.isDown()) dir = 1;
            else if (btnLeft.isDown() && !btnRight.isDown()) dir = -1;
            x = (y == 0) ? dir * 100 : dir * 55;   // quieto: gira en su eje; andando: curva
        }
        if (x == 0 && y == 0) {
            int[] g = gamepadVector();
            if (g != null) { x = g[0]; y = g[1]; }
        }
        if (gpStop) stop = true;
        if (stop) { x = 0; y = 0; }
        byte[] p = new byte[5];
        p[0] = 0x53;
        p[1] = (byte) x;
        p[2] = (byte) y;
        p[3] = (byte) (vmax | (stop ? 0x80 : 0));
        p[4] = (byte) (p[0] ^ p[1] ^ p[2] ^ p[3]);
        return p;
    }

    private boolean same(byte[] a, byte[] b) {
        if (a == null || b == null) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    private void sendNow() {
        if (!ready || gatt == null || rxChar == null) return;
        byte[] p = buildPacket();
        try {
            rxChar.setValue(p);
            if (gatt.writeCharacteristic(rxChar)) {
                writeInFlight = true;
                writeStartedAt = System.currentTimeMillis();
                lastSent = p;
                lastSentAt = writeStartedAt;
            }
        } catch (SecurityException ignored) { }
    }

    private final Runnable sender = new Runnable() {
        public void run() {
            byte[] p = buildPacket();
            telemetry.setText("X " + p[1] + "   Y " + p[2] + "   Vel " + vmax + "%");
            long now = System.currentTimeMillis();
            if (writeInFlight && now - writeStartedAt > 150) writeInFlight = false;
            if (!writeInFlight && pendingSend) pendingSend = false;
            if (ready && !writeInFlight && (!same(p, lastSent) || now - lastSentAt >= KEEPALIVE_MS)) {
                sendNow();
            }
            ui.postDelayed(this, SEND_PERIOD_MS);
        }
    };
}
