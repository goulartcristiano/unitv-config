package com.unitv.configactivator;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Ativador UniTV Free v1.1
 *
 * O gerador web baixa um arquivo com nome aleatório (ex.: CONFIG_20261221_1234.config).
 * Este app encontra sozinho o *.config mais recente na pasta Download e grava uma cópia
 * como "armazenamento interno / Android/.config", substituindo o original, com backup
 * em .config.bak. Não é preciso renomear nada antes. O arquivo baixado é mantido.
 */
public class MainActivity extends Activity {

    private static final int REQUEST_CONFIG_FILE = 1001;
    private static final int REQUEST_WRITE_PERMISSION = 1002;

    private TextView statusView;
    private File foundFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildInterface();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshFound();
    }

    // ---------- Interface (programática, sem dependências) ----------

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void buildInterface() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(13, 20, 33));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(32), dp(24), dp(32));
        scroll.addView(root);

        TextView eyebrow = new TextView(this);
        eyebrow.setText("UNITV FREE");
        eyebrow.setTextColor(Color.rgb(249, 115, 22));
        eyebrow.setTypeface(Typeface.DEFAULT_BOLD);
        eyebrow.setTextSize(13);
        root.addView(eyebrow);

        TextView title = new TextView(this);
        title.setText("Ativador de configuração");
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(26);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(6);
        root.addView(title, titleParams);

        TextView subtitle = new TextView(this);
        subtitle.setText("Baixe o arquivo no gerador e toque em Ativar agora. "
                + "O app encontra o .config mais recente na pasta Download e grava "
                + "como Android/.config — sem precisar renomear nada.");
        subtitle.setTextColor(Color.rgb(203, 213, 225));
        subtitle.setTextSize(15);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subParams.topMargin = dp(10);
        root.addView(subtitle, subParams);

        statusView = new TextView(this);
        statusView.setTextColor(Color.rgb(226, 232, 240));
        statusView.setTextSize(14);
        GradientDrawable box = new GradientDrawable();
        box.setColor(Color.rgb(15, 42, 67));
        box.setCornerRadius(dp(12));
        statusView.setBackground(box);
        statusView.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = dp(22);
        root.addView(statusView, statusParams);

        Button activate = createButton("Ativar agora", true);
        activate.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { activateAutomatic(); }
        });
        LinearLayout.LayoutParams actParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        actParams.topMargin = dp(20);
        root.addView(activate, actParams);

        Button manual = createButton("Selecionar arquivo .config manualmente", false);
        manual.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openPicker(); }
        });
        LinearLayout.LayoutParams manParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        manParams.topMargin = dp(12);
        root.addView(manual, manParams);

        TextView footer = new TextView(this);
        footer.setText("Destino: armazenamento interno / Android/.config\n"
                + "O arquivo anterior é guardado em Android/.config.bak.\n"
                + "O arquivo baixado não é apagado.");
        footer.setTextColor(Color.rgb(148, 163, 184));
        footer.setTextSize(13);
        LinearLayout.LayoutParams footParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        footParams.topMargin = dp(22);
        root.addView(footer, footParams);

        setContentView(scroll);
    }

    private Button createButton(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(16);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        if (primary) {
            bg.setColor(Color.rgb(234, 88, 12));
            b.setTextColor(Color.WHITE);
        } else {
            bg.setColor(Color.TRANSPARENT);
            bg.setStroke(dp(1), Color.rgb(100, 116, 139));
            b.setTextColor(Color.rgb(226, 232, 240));
        }
        b.setBackground(bg);
        b.setGravity(Gravity.CENTER);
        return b;
    }

    private void setStatus(String text) {
        statusView.setText(text);
    }

    // ---------- Busca automática na pasta Download ----------

    private void refreshFound() {
        foundFile = findNewestConfig();
        if (foundFile != null) {
            String when = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    .format(new Date(foundFile.lastModified()));
            setStatus("Arquivo encontrado na pasta Download:\n"
                    + foundFile.getName() + "\n"
                    + "Baixado em " + when + " · " + foundFile.length() + " bytes\n"
                    + "Toque em Ativar agora para gravar como Android/.config.");
        } else {
            setStatus("Nenhum arquivo .config encontrado na pasta Download.\n"
                    + "Baixe o arquivo no gerador e volte aqui, ou selecione manualmente.");
        }
    }

    private File findNewestConfig() {
        List<File> candidates = new ArrayList<>();
        File downloads = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS);
        collectConfigs(downloads, 0, candidates);
        // Alguns aparelhos/navegadores usam "Downloads" ou a raiz do armazenamento.
        File root = Environment.getExternalStorageDirectory();
        collectConfigs(new File(root, "Downloads"), 0, candidates);
        collectConfigs(root, 0, candidates);

        File newest = null;
        for (File f : candidates) {
            if (newest == null || f.lastModified() > newest.lastModified()) newest = f;
        }
        return newest;
    }

    private void collectConfigs(File dir, int depth, List<File> out) {
        if (dir == null || depth > 2) return;
        File[] files;
        try {
            files = dir.listFiles();
        } catch (SecurityException e) {
            return;
        }
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) {
                String n = f.getName();
                if (!n.equalsIgnoreCase("Android") && !n.startsWith(".")) {
                    collectConfigs(f, depth + 1, out);
                }
            } else if (f.getName().toLowerCase(Locale.ROOT).endsWith(".config")
                    && f.length() > 0) {
                // .config.bak/.config.tmp não terminam em .config, ficam fora.
                if (!out.contains(f)) out.add(f);
            }
        }
    }

    // ---------- Ativação ----------

    private void activateAutomatic() {
        if (!ensureStorageAccess()) return;
        File source = findNewestConfig();
        if (source == null) {
            setStatus("Nenhum arquivo .config encontrado na pasta Download.\n"
                    + "Baixe o arquivo no gerador e tente de novo, ou selecione manualmente.");
            toast("Nenhum .config na pasta Download.");
            return;
        }
        foundFile = source;
        try {
            install(new FileInputStream(source));
            setStatus("Ativado com sucesso!\n"
                    + "Origem: " + source.getName() + "\n"
                    + "Salvo em armazenamento interno / Android/.config\n"
                    + "Backup do anterior em Android/.config.bak.");
            toast("Ativado com sucesso!");
        } catch (Exception e) {
            setStatus("Falha ao salvar .config: " + e.getMessage());
            toast("Falha ao ativar. Veja a mensagem na tela.");
        }
    }

    private void openPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"application/octet-stream", "*/*"});
        try {
            startActivityForResult(intent, REQUEST_CONFIG_FILE);
        } catch (Exception e) {
            toast("Não foi possível abrir o seletor de arquivos.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CONFIG_FILE || resultCode != RESULT_OK
                || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        String name = getDisplayName(uri);
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".config")) {
            setStatus("Selecione um arquivo com extensão .config.");
            toast("Arquivo inválido: precisa terminar em .config.");
            return;
        }
        if (!ensureStorageAccess()) return;
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) throw new IOException("Não foi possível ler o arquivo selecionado.");
            install(in);
            setStatus("Ativado com sucesso!\n"
                    + "Origem: " + name + "\n"
                    + "Salvo em armazenamento interno / Android/.config\n"
                    + "Backup do anterior em Android/.config.bak.");
            toast("Ativado com sucesso!");
        } catch (Exception e) {
            setStatus("Falha ao salvar .config: " + e.getMessage());
            toast("Falha ao ativar. Veja a mensagem na tela.");
        }
    }

    /**
     * Grava o conteúdo como Android/.config: escreve em .config.tmp, guarda o
     * anterior em .config.bak e só então substitui o destino.
     */
    private void install(InputStream in) throws IOException {
        File androidDir = new File(Environment.getExternalStorageDirectory(), "Android");
        if (!androidDir.exists() && !androidDir.mkdirs()) {
            throw new IOException("Não foi possível criar a pasta Android no armazenamento.");
        }
        File destination = new File(androidDir, ".config");
        File tmp = new File(androidDir, ".config.tmp");
        File backup = new File(androidDir, ".config.bak");

        long written = copy(in, tmp);
        if (written <= 0) {
            tmp.delete();
            throw new IOException("O arquivo .config está vazio.");
        }

        boolean hadDestination = destination.exists();
        if (hadDestination) {
            copy(new FileInputStream(destination), backup);
        }

        if (hadDestination && !destination.delete()) {
            tmp.delete();
            throw new IOException("Não foi possível substituir o arquivo de destino.");
        }
        if (!tmp.renameTo(destination)) {
            // Alguns sistemas de arquivos não renomeiam sobre o destino: copia direto.
            try {
                copy(new FileInputStream(tmp), destination);
                tmp.delete();
            } catch (IOException e) {
                if (hadDestination && backup.exists()) {
                    try { copy(new FileInputStream(backup), destination); }
                    catch (IOException ignored) { }
                }
                throw new IOException("Não foi possível substituir o arquivo de destino.");
            }
        }
    }

    private long copy(InputStream in, File out) throws IOException {
        long total = 0;
        OutputStream os = new FileOutputStream(out);
        try {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                os.write(buffer, 0, read);
                total += read;
            }
            os.flush();
        } finally {
            try { os.close(); } catch (IOException ignored) { }
            try { in.close(); } catch (IOException ignored) { }
        }
        return total;
    }

    private String getDisplayName(Uri uri) {
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return cursor.getString(idx);
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        String segment = uri.getLastPathSegment();
        return segment == null ? null : segment.substring(segment.lastIndexOf('/') + 1);
    }

    // ---------- Permissão de armazenamento ----------

    private boolean ensureStorageAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            // Android 11+: ler Download e escrever em Android/.config exige
            // "Acesso a todos os arquivos" (MANAGE_EXTERNAL_STORAGE).
            if (Environment.isExternalStorageManager()) return true;
            setStatus("Falta permissão de armazenamento.\n"
                    + "Na tela que vai abrir, ative \"Permitir acesso a todos os arquivos\" "
                    + "para o Ativador UniTV Free e volte aqui.");
            toast("Conceda permissão de armazenamento para continuar.");
            try {
                Intent intent = new Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                } catch (Exception ignored) { }
            }
            return false;
        }
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE")
                    == PackageManager.PERMISSION_GRANTED) return true;
            requestPermissions(new String[]{
                    "android.permission.WRITE_EXTERNAL_STORAGE",
                    "android.permission.READ_EXTERNAL_STORAGE"}, REQUEST_WRITE_PERMISSION);
            toast("Conceda permissão de armazenamento para continuar.");
            return false;
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_WRITE_PERMISSION) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                refreshFound();
                toast("Permissão concedida. Toque em Ativar agora.");
            } else {
                setStatus("Permissão de armazenamento não concedida.\n"
                        + "Sem ela o app não consegue gravar em Android/.config.");
            }
        }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
