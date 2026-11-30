package br.com.endoscopiopro;

import android.app.Activity;
import android.hardware.usb.UsbDevice;
import android.os.Bundle;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.herohan.uvcapp.CameraException;
import com.herohan.uvcapp.CameraHelper;
import com.herohan.uvcapp.ICameraHelper;
import com.serenegiant.usb.Size;

import java.util.List;

public class MainActivity extends Activity {
    private ICameraHelper cameraHelper;
    private SurfaceView preview;
    private TextView status;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 16, 16, 16);
        root.setBackgroundColor(0xFF101820);

        TextView title = new TextView(this);
        title.setText("ENDOSCÓPIO PRO");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(23);
        title.setGravity(Gravity.CENTER);
        title.setPadding(4, 12, 4, 12);
        root.addView(title);

        status = new TextView(this);
        status.setText("Conecte a câmera USB ao celular usando o adaptador OTG.");
        status.setTextColor(0xFFE0E0E0);
        status.setTextSize(15);
        status.setPadding(8, 12, 8, 12);
        root.addView(status);

        preview = new SurfaceView(this);
        preview.setBackgroundColor(0xFF000000);
        root.addView(preview, new LinearLayout.LayoutParams(-1, 0, 1));

        preview.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                if (cameraHelper != null) {
                    cameraHelper.addSurface(holder.getSurface(), false);
                }
            }

            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}

            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
                if (cameraHelper != null) {
                    cameraHelper.removeSurface(holder.getSurface());
                }
            }
        });

        Button connect = new Button(this);
        connect.setText("CONECTAR CÂMERA");
        root.addView(connect);

        Button close = new Button(this);
        close.setText("FECHAR CÂMERA");
        root.addView(close);

        setContentView(root);

        connect.setOnClickListener(v -> connectCamera());

        close.setOnClickListener(v -> {
            if (cameraHelper != null) cameraHelper.closeCamera();
            status.setText("Câmera fechada.");
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        cameraHelper = new CameraHelper();
        cameraHelper.setStateCallback(stateCallback);
    }

    @Override
    protected void onStop() {
        if (cameraHelper != null) {
            cameraHelper.release();
            cameraHelper = null;
        }
        super.onStop();
    }

    private void connectCamera() {
        if (cameraHelper == null) return;

        List<UsbDevice> devices = cameraHelper.getDeviceList();

        if (devices == null || devices.isEmpty()) {
            status.setText("Nenhuma câmera USB encontrada. Confira o adaptador OTG.");
            return;
        }

        status.setText("Câmera encontrada. Aguardando autorização USB...");
        cameraHelper.selectDevice(devices.get(0));
    }

    private final ICameraHelper.StateCallback stateCallback =
        new ICameraHelper.StateCallback() {

        @Override
        public void onAttach(UsbDevice device) {
            runOnUiThread(() -> status.setText("Câmera USB detectada."));
        }

        @Override
        public void onDeviceOpen(UsbDevice device, boolean first) {
            if (cameraHelper != null) cameraHelper.openCamera();
        }

        @Override
        public void onCameraOpen(UsbDevice device) {
            if (cameraHelper == null) return;

            Size size = cameraHelper.getPreviewSize();

            if (size != null) {
                preview.getHolder().setFixedSize(size.width, size.height);
            }

            cameraHelper.startPreview();
            cameraHelper.addSurface(preview.getHolder().getSurface(), false);

            runOnUiThread(() -> status.setText("Imagem ao vivo ativa."));
        }

        @Override
        public void onCameraClose(UsbDevice device) {
            runOnUiThread(() -> status.setText("Câmera fechada."));
        }

        @Override
        public void onDeviceClose(UsbDevice device) {}

        @Override
        public void onDetach(UsbDevice device) {
            runOnUiThread(() -> status.setText("Câmera USB desconectada."));
        }

        @Override
        public void onCancel(UsbDevice device) {
            runOnUiThread(() -> status.setText("Autorização USB cancelada."));
        }

        @Override
        public void onError(UsbDevice device, CameraException error) {
            runOnUiThread(() ->
                status.setText("Erro ao abrir câmera: " + error.getMessage()));
        }
    };
}