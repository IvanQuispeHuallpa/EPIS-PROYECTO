package com.upt.admindesk.api;

import com.upt.admindesk.model.Usuario;

import javax.net.ssl.*;
import java.io.IOException;
import java.net.*;
import java.net.http.*;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ponytail: HttpClient nativo + regex JSON — sin dependencias externas
// patron a replicar para otros endpoints: metodo HTTP, parsear JSON con regex, retornar record
public class UsuariosApiClient {

    private static final Pattern FIELD_PATTERN = Pattern.compile(
        "\"" + "(%s)" + "\"\\s*:\\s*(null|\"(?:\\\\.|[^\"])*\"|[^,}\\s]+)"
    );
    private static final Pattern OBJECT_PATTERN = Pattern.compile("\\{[^{}]*\\}");

    private final HttpClient client;
    private String baseUrl;
    private static final String API_KEY = "epis-dev-key-2024";

    public UsuariosApiClient() {
        this.client = buildHttpClient();
    }

    // --- Auth ---

    public Usuario authenticate(String username, String password) throws Exception {
        String json = "{\"username\":\"" + escape(username) + "\",\"password\":\"" + escape(password) + "\"}";
        HttpResponse<String> resp = post(baseUrl() + "/authenticate", json);
        if (resp.statusCode() == 200) {
            return parseUsuario(resp.body());
        }
        return null;
    }

    // --- CRUD ---

    public List<Usuario> listAll() throws Exception {
        HttpResponse<String> resp = get(baseUrl());
        if (resp.statusCode() == 200) {
            return parseLista(resp.body());
        }
        return List.of();
    }

    public Usuario getById(Long id) throws Exception {
        HttpResponse<String> resp = get(baseUrl() + "/" + id);
        if (resp.statusCode() == 200) {
            return parseUsuario(resp.body());
        }
        return null;
    }

    public Usuario create(Usuario u, String username, String password) throws Exception {
        String json = toJson(u, username, password);
        HttpResponse<String> resp = post(baseUrl(), json);
        if (resp.statusCode() == 201) {
            return parseUsuario(resp.body());
        }
        throw new IOException("Error " + resp.statusCode() + ": " + resp.body());
    }

    public Usuario update(Long id, Usuario u, String username, String password) throws Exception {
        String json = toJson(u, username, password);
        HttpResponse<String> resp = put(baseUrl() + "/" + id, json);
        if (resp.statusCode() == 200) {
            return parseUsuario(resp.body());
        }
        throw new IOException("Error " + resp.statusCode() + ": " + resp.body());
    }

    public boolean delete(Long id) throws Exception {
        HttpResponse<String> resp = delete(baseUrl() + "/" + id);
        return resp.statusCode() == 204;
    }

    public boolean toggleLogin(Long id) throws Exception {
        HttpResponse<String> resp = put(baseUrl() + "/" + id + "/toggle-login", "");
        return resp.statusCode() == 200;
    }

    // --- HTTP helpers ---

    private HttpRequest.Builder headers(HttpRequest.Builder b) {
        return b.header("X-API-KEY", API_KEY);
    }

    private HttpResponse<String> get(String url) throws Exception {
        HttpRequest req = headers(HttpRequest.newBuilder()).uri(URI.create(url)).GET().build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String url, String json) throws Exception {
        HttpRequest req = headers(HttpRequest.newBuilder())
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> put(String url, String json) throws Exception {
        HttpRequest.BodyPublisher body = json.isEmpty()
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json);
        HttpRequest req = headers(HttpRequest.newBuilder())
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .PUT(body)
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> delete(String url) throws Exception {
        HttpRequest req = headers(HttpRequest.newBuilder()).uri(URI.create(url)).DELETE().build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    // --- JSON parsing via regex (sigue patron de referencia) ---

    private List<Usuario> parseLista(String json) {
        List<Usuario> list = new ArrayList<>();
        if (json == null || json.isBlank() || json.equals("[]")) return list;
        if (json.startsWith("{")) return List.of(parseUsuario(json));
        Matcher m = OBJECT_PATTERN.matcher(json);
        while (m.find()) list.add(parseUsuario(m.group()));
        return list;
    }

    private Usuario parseUsuario(String json) {
        Long id = parseLong(getField(json, "id"));
        String nombre = getField(json, "nombre");
        String apellidos = getField(json, "apellidos");
        String email = getField(json, "email");
        String tipoUsuario = getField(json, "tipoUsuario");
        String documento = getField(json, "documento");
        String telefono = getField(json, "telefono");
        String codigoAlumno = getField(json, "codigoAlumno");
        Boolean activo = parseBoolean(getNestedField(json, "login", "activo"));
        return new Usuario(id, nombre, apellidos, email, tipoUsuario, documento, telefono, codigoAlumno, activo);
    }

    private static String getField(String json, String field) {
        Matcher m = FIELD_PATTERN.matcher(json.replaceFirst("^\\[", "").replaceFirst("\\]$", ""));
        // rebuild pattern with the actual field name
        Pattern p = Pattern.compile("\"" + Pattern.quote(field) + "\"\\s*:\\s*(null|\"(?:\\\\.|[^\"])*\"|[^,}\\s]+)");
        Matcher matcher = p.matcher(json);
        if (!matcher.find()) return "";
        String val = matcher.group(1);
        if ("null".equals(val)) return "";
        return unescape(val);
    }

    private static String getNestedField(String json, String outer, String inner) {
        // find the outer object first, then extract inner field
        Pattern outerP = Pattern.compile("\"" + Pattern.quote(outer) + "\"\\s*:\\s*(\\{[^{}]*\\})");
        Matcher om = outerP.matcher(json);
        if (!om.find()) return "";
        return getField(om.group(1), inner);
    }

    private static String unescape(String s) {
        if (s == null || s.length() < 2) return s;
        if (s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length() - 1);
        return s.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n").replace("\\r", "\r");
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static Long parseLong(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Long.parseLong(s.trim()); } catch (NumberFormatException e) { return null; }
    }

    private static Boolean parseBoolean(String s) {
        if (s == null || s.isBlank()) return null;
        return "true".equalsIgnoreCase(s.trim());
    }

    // --- JSON builder (suficiente para este caso) ---

    private static String toJson(Usuario u, String username, String password) {
        StringBuilder sb = new StringBuilder("{");
        appendField(sb, "nombre", u.nombre());
        sb.append(",");
        appendField(sb, "apellidos", u.apellidos());
        sb.append(",");
        appendField(sb, "tipoUsuario", u.tipoUsuario());
        sb.append(",");
        appendField(sb, "codigoAlumno", u.codigoAlumno());
        sb.append(",");
        appendField(sb, "documento", u.documento());
        sb.append(",");
        appendField(sb, "telefono", u.telefono());
        sb.append(",");
        appendField(sb, "email", u.email());
        if (username != null && !username.isBlank()) {
            sb.append(","); appendField(sb, "username", username);
        }
        if (password != null && !password.isBlank()) {
            sb.append(","); appendField(sb, "password", password);
        }
        sb.append("}");
        return sb.toString();
    }

    private static void appendField(StringBuilder sb, String key, String value) {
        sb.append("\"").append(key).append("\":");
        if (value == null) {
            sb.append("null");
        } else {
            sb.append("\"").append(escape(value)).append("\"");
        }
    }

    // --- SSL: trust all (dev con cert autofirmado, igual que verify=False en Python) ---

    private static HttpClient buildHttpClient() {
        try {
            SSLContext ssl = SSLContext.getInstance("TLS");
            ssl.init(null, new TrustManager[]{new TrustAllManager()}, new SecureRandom());
            CookieManager cm = new CookieManager();
            cm.setCookiePolicy(CookiePolicy.ACCEPT_ALL);
            return HttpClient.newBuilder()
                    .sslContext(ssl)
                    .cookieHandler(cm)
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
        } catch (NoSuchAlgorithmException | KeyManagementException e) {
            throw new RuntimeException("Error al configurar SSL", e);
        }
    }

    private static class TrustAllManager implements X509TrustManager {
        public void checkClientTrusted(X509Certificate[] c, String a) {}
        public void checkServerTrusted(X509Certificate[] c, String a) {}
        public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
    }

    // --- URL base ---

    private String baseUrl() {
        if (baseUrl == null) baseUrl = "https://localhost:8091/api/usuarios";
        return baseUrl;
    }

    public void setBaseUrl(String url) {
        this.baseUrl = url;
    }
}
