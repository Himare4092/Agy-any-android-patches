package agy.local;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.util.Base64;
import android.widget.*;
import com.jcraft.jsch.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Settings and authenticated transport for an already running Android Terminal VM. */
public final class Connection extends Activity {
    private static final String MAIN = "com.google.android.apps.antigravity.MainActivity";
    private static final String SHARE = "agy.local.CHECK_DIRECTORY";
    private static final String FILES = "com.android.externalstorage.documents";
    private static final String LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK";
    private static final int REQUEST_LOCAL_NETWORK = 2;
    private static final ExecutorService worker = Executors.newSingleThreadExecutor();
    private static volatile Session session;
    private static volatile int localPort;
    private EditText host, sshPort, fingerprint;
    private Button connect;
    private TextView status;

    public static int port() {
        Session current = session;
        if (current == null || !current.isConnected()) throw new IllegalStateException("Reconnect to Linux VM");
        return localPort;
    }

    public static AutoCloseable observer() { return () -> {}; }

    public static boolean openIfNeeded(Activity activity) {
        if (session != null && session.isConnected()) return false;
        activity.startActivity(new Intent(activity, Connection.class));
        activity.finish();
        return true;
    }

    public static Intent share(Context context, Uri directory) {
        return new Intent(context, Connection.class).setAction(SHARE).setData(directory);
    }

    private SharedPreferences settings() { return getSharedPreferences("local_vm", MODE_PRIVATE); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(32, 24, 32, 24);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        setContentView(scroll);
        status = new TextView(this);
        if (SHARE.equals(getIntent().getAction())) {
            form.addView(status);
            status.setText("Checking Linux workspace…");
            worker.execute(() -> checkDirectory(getIntent().getData()));
            return;
        }
        setTitle("Connect to Android Terminal");
        TextView instructions = new TextView(this);
        instructions.setText("Start Debian as droid. Save the public key and authorize it in Debian. Enter the VM address and the SHA256 fingerprint of its ECDSA host key.");
        form.addView(instructions);
        host = field(form, "VM address", settings().getString("host", ""));
        sshPort = field(form, "SSH port", settings().getString("port", "22"));
        fingerprint = field(form, "SHA256 host fingerprint", settings().getString("pin", ""));
        Button export = new Button(this);
        export.setText("Save SSH public key");
        export.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
            .putExtra(Intent.EXTRA_TITLE, "antigravity-vm.pub"), 1));
        form.addView(export);
        connect = new Button(this);
        connect.setText("Connect");
        connect.setOnClickListener(v -> connect());
        form.addView(connect);
        form.addView(status);
        if (state == null && !host.getText().toString().isEmpty()) connect();
    }

    private EditText field(LinearLayout form, String title, String value) {
        EditText input = new EditText(this);
        input.setSingleLine();
        input.setHint(title);
        input.setText(value);
        input.setContentDescription(title);
        form.addView(input);
        return input;
    }

    private static File privateKey(Context context) throws Exception {
        Class<?> keys;
        try {
            keys = Class.forName("drx");
        } catch (ClassNotFoundException ignored) {
            keys = Class.forName("dld");
        }
        keys.getMethod("a", Context.class).invoke(keys.getField("a").get(null), context);
        return new File(context.getFilesDir(), "vm_ssh_id_rsa");
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 1 || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        worker.execute(() -> {
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                privateKey(this);
                Files.copy(new File(getFilesDir(), "vm_ssh_id_rsa.pub").toPath(), out);
                message("Public key saved. Add it to the droid account in Debian.");
            } catch (Exception e) { message(e.toString()); }
        });
    }

    private void message(String value) { runOnUiThread(() -> status.setText(value)); }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request != REQUEST_LOCAL_NETWORK) return;
        if (results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            connect();
        } else {
            message("Allow local network access in Android app permissions, then tap Connect.");
        }
    }

    private void connect() {
        if (android.os.Build.VERSION.SDK_INT >= 37
                && checkSelfPermission(LOCAL_NETWORK) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {LOCAL_NETWORK}, REQUEST_LOCAL_NETWORK);
            return;
        }
        String address = host.getText().toString().trim();
        String number = sshPort.getText().toString().trim();
        String pin = fingerprint.getText().toString().trim();
        connect.setEnabled(false);
        message("Connecting…");
        worker.execute(() -> {
            Session next = null;
            try {
                next = authenticate(this, address, number, pin);
                int forward = next.setPortForwardingL("127.0.0.1", 0, "127.0.0.1", Integer.parseInt(number));
                if (isFinishing() || isDestroyed()) return;
                Session old = session;
                localPort = forward;
                session = next;
                next = null;
                if (old != null) old.disconnect();
                settings().edit().putString("host", address).putString("port", number).putString("pin", pin).apply();
                runOnUiThread(() -> {
                    startActivity(new Intent().setClassName(this, MAIN));
                    finish();
                });
            } catch (Exception e) { message(e.toString()); }
            finally {
                if (next != null) next.disconnect();
                runOnUiThread(() -> connect.setEnabled(true));
            }
        });
    }

    private static Session authenticate(Context context, String address, String number, String pin) throws Exception {
        if (!pin.matches("SHA256:[A-Za-z0-9+/]{43}")) throw new IOException("Enter the full SHA256 fingerprint.");
        int remote = Integer.parseInt(number);
        if (address.isEmpty() || remote < 1 || remote > 65535) throw new IOException("Invalid SSH address or port.");
        JSch jsch = new JSch();
        jsch.addIdentity(privateKey(context).getAbsolutePath());
        jsch.setHostKeyRepository(new PinnedHost(pin));
        Session next = jsch.getSession("droid", address, remote);
        next.setConfig("StrictHostKeyChecking", "yes");
        next.setConfig("PreferredAuthentications", "publickey");
        next.setConfig("server_host_key", "ecdsa-sha2-nistp256");
        next.connect(12000);
        next.setServerAliveCountMax(5);
        next.setServerAliveInterval(30000);
        return next;
    }

    /** The language server has a separate SSH client. Give each accepted socket a live,
     * host-verified channel independent of the onboarding session or Activity lifecycle. */
    public static void serve(Context context, android.net.LocalSocket peer) {
        Session carrier = null;
        ChannelDirectTCPIP channel = null;
        try (android.net.LocalSocket socket = peer) {
            if (socket.getPeerCredentials().getUid() != android.os.Process.myUid()) return;
            SharedPreferences prefs = context.getSharedPreferences("local_vm", MODE_PRIVATE);
            String port = prefs.getString("port", "22");
            carrier = authenticate(context, prefs.getString("host", ""), port, prefs.getString("pin", ""));
            channel = (ChannelDirectTCPIP) carrier.openChannel("direct-tcpip");
            channel.setHost("127.0.0.1");
            channel.setPort(Integer.parseInt(port));
            channel.setInputStream(socket.getInputStream(), true);
            InputStream response = channel.getInputStream();
            channel.connect(10000);
            byte[] buffer = new byte[16384];
            OutputStream out = socket.getOutputStream();
            for (int n; (n = response.read(buffer)) != -1;) out.write(buffer, 0, n);
        } catch (Exception e) {
            android.util.Log.w("AgyLocalVM", "Local SSH channel closed: " + e.getClass().getSimpleName());
        } finally {
            if (channel != null) channel.disconnect();
            if (carrier != null) carrier.disconnect();
        }
    }

    private void checkDirectory(Uri tree) {
        Uri probe = null;
        ChannelExec command = null;
        Session checking = null;
        try {
            if (tree == null || !FILES.equals(tree.getAuthority())) throw new IOException("Select a local Downloads subfolder.");
            String id = DocumentsContract.getTreeDocumentId(tree);
            if (!id.startsWith("primary:Download/") || id.contains("/../") || id.endsWith("/.."))
                throw new IOException("Select a subfolder of internal storage / Download.");
            String token = UUID.randomUUID().toString();
            String name = "agy-check-" + token;
            Uri dir = DocumentsContract.buildDocumentUriUsingTree(tree, id);
            probe = DocumentsContract.createDocument(getContentResolver(), dir, "application/octet-stream", name);
            try (OutputStream out = getContentResolver().openOutputStream(probe)) { out.write(token.getBytes(StandardCharsets.UTF_8)); }
            String file = "/mnt/shared/" + id.substring("primary:".length()) + "/" + name;
            // The system DocumentsUI can outlive a cached app socket. Use an independently
            // verified connection for this short check, even when the runtime tunnel is live.
            checking = authenticate(this, settings().getString("host", ""), settings().getString("port", "22"),
                settings().getString("pin", ""));
            command = (ChannelExec) checking.openChannel("exec");
            command.setCommand("cat -- '" + file.replace("'", "'\\''") + "'");
            InputStream in = command.getInputStream();
            command.connect(5000);
            long end = android.os.SystemClock.elapsedRealtime() + 5000;
            while (!command.isClosed() && android.os.SystemClock.elapsedRealtime() < end) Thread.sleep(40);
            if (!command.isClosed() || command.getExitStatus() != 0 || !token.equals(new String(in.readAllBytes(), StandardCharsets.UTF_8)))
                throw new IOException("The VM could not read the selected folder.");
            runOnUiThread(() -> { setResult(RESULT_OK); finish(); });
        } catch (Exception e) { message(e.toString()); }
        finally {
            if (command != null) command.disconnect();
            if (checking != null) checking.disconnect();
            if (probe != null) try { DocumentsContract.deleteDocument(getContentResolver(), probe); } catch (Exception ignored) {}
        }
    }

    private static final class PinnedHost implements HostKeyRepository {
        final String pin;
        PinnedHost(String pin) { this.pin = pin; }
        public int check(String host, byte[] key) {
            try {
                byte[] digest = MessageDigest.getInstance("SHA-256").digest(key);
                String actual = "SHA256:" + Base64.encodeToString(digest, Base64.NO_PADDING | Base64.NO_WRAP);
                return actual.equals(pin) ? OK : CHANGED;
            } catch (Exception e) { return CHANGED; }
        }
        public void add(HostKey key, UserInfo user) { throw new UnsupportedOperationException(); }
        public void remove(String host, String type) {}
        public void remove(String host, String type, byte[] key) {}
        public String getKnownHostsRepositoryID() { return "User-verified VM host fingerprint"; }
        public HostKey[] getHostKey() { return new HostKey[0]; }
        public HostKey[] getHostKey(String host, String type) { return getHostKey(); }
    }
}

