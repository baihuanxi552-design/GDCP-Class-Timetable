package cn.gdcp.timetable;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.UnrecoverableKeyException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * 教务系统记住密码与自动同步管理器。
 * 账号密码仅使用 AndroidKeyStore 硬件级 AES-GCM 加密保存在 noBackupFilesDir，
 * 同步时通过纯原生 HTTPS 静默登录教务并抓取 xskb_list.do，不经过 WebView。
 */
public final class JwAutoSync {
 public static final String ORIGIN = "https://jw.gdcp.edu.cn";
 public static final String TARGET_SEMESTER = "2026-2027-1";
 private static final String KEY_ALIAS = "gdcp.jw.cred.v1";
 private static final String CRED_FILE = "jw-cred.enc";
 private static final String PREF_FILE = "school";
 private static final String USER_AGENT =
   "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36";
 private static final long AUTO_COOLDOWN_MS = 5_000L;
 private static final int TIMEOUT_MS = 20_000;
 private static final AtomicBoolean BUSY = new AtomicBoolean(false);
 private static final Handler MAIN = new Handler(Looper.getMainLooper());
 private static final AtomicLong TOAST_SEQ = new AtomicLong(0L);
 private static final CopyOnWriteArrayList<ToastListener> TOAST_LISTENERS = new CopyOnWriteArrayList<>();
 private static volatile long lastToastId = 0L;
 private static volatile String lastToastMessage = null;
 private static volatile boolean lastToastOngoing = false;
 private static volatile boolean lastToastError = false;
 private static volatile long lastToastTimeMs = 0L;

 /** 应用内顶部 Toast 监听接口，所有回调均在主线程派发（不使用系统 Toast）。 */
 public interface ToastListener {
  void onToast(long id, String message, boolean ongoing, boolean isError);
 }

 public static void addToastListener(ToastListener listener) {
  if (listener == null) return;
  TOAST_LISTENERS.addIfAbsent(listener);
  String recentMsg = lastToastMessage;
  long age = System.currentTimeMillis() - lastToastTimeMs;
  if (recentMsg != null && age >= 0L && age < 3_000L) {
   final long id = lastToastId;
   final boolean ongoing = lastToastOngoing;
   final boolean isError = lastToastError;
   MAIN.post(() -> listener.onToast(id, recentMsg, ongoing, isError));
  }
 }

 public static void removeToastListener(ToastListener listener) {
  if (listener != null) TOAST_LISTENERS.remove(listener);
 }

 private static void emitToast(String message, boolean ongoing, boolean isError) {
  final long id = TOAST_SEQ.incrementAndGet();
  lastToastId = id;
  lastToastMessage = message;
  lastToastOngoing = ongoing;
  lastToastError = isError;
  lastToastTimeMs = System.currentTimeMillis();
  MAIN.post(() -> {
   for (ToastListener listener : TOAST_LISTENERS) {
    listener.onToast(id, message, ongoing, isError);
   }
  });
 }

 /** 认证失败异常（如密码错误或需要验证码），触发熔断以避免频繁试错锁号。 */
 public static final class AuthException extends Exception {
  public AuthException(String message) { super(message); }
 }

 private JwAutoSync() {}

 public static SharedPreferences prefs(Context c) {
  return c.getApplicationContext().getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
 }

 public static boolean isBusy() { return BUSY.get(); }

 public static boolean isEnabled(Context c) {
  return prefs(c).getBoolean("jwAutoSyncEnabled", false);
 }

 public static boolean isAuthFailed(Context c) {
  return prefs(c).getBoolean("jwAutoSyncAuthFailed", false);
 }

 public static String maskedAccount(Context c) {
  return prefs(c).getString("jwAutoSyncAccountMask", "");
 }

 public static long lastSuccess(Context c) {
  return prefs(c).getLong("jwAutoSyncLastSuccess", 0L);
 }

 public static String statusMessage(Context c) {
  return prefs(c).getString("jwAutoSyncMessage", "");
 }

 private static AtomicFile credFile(Context c) {
  return new AtomicFile(new File(c.getApplicationContext().getNoBackupFilesDir(), CRED_FILE));
 }

 public static boolean hasCredentials(Context c) {
  return credFile(c).getBaseFile().exists();
 }

 /** 对学号做脱敏展示，避免界面暴露完整账号。 */
 static String maskAccount(String account) {
  if (account == null) return "";
  String trimmed = account.trim();
  if (trimmed.length() <= 4) return trimmed;
  if (trimmed.length() <= 7) return trimmed.substring(0, 2) + "***" + trimmed.substring(trimmed.length() - 2);
  return trimmed.substring(0, 3) + "****" + trimmed.substring(trimmed.length() - 4);
 }

 private static void notifyTick(Context c) {
  prefs(c).edit().putLong("jwAutoSyncTick", System.nanoTime()).apply();
 }

 private static void setMessage(Context c, String msg) {
  prefs(c).edit().putString("jwAutoSyncMessage", msg).putLong("jwAutoSyncTick", System.nanoTime()).apply();
 }

 private static SecretKey getOrCreateKey(boolean recreate) throws Exception {
  KeyStore store = KeyStore.getInstance("AndroidKeyStore");
  store.load(null);
  if (recreate && store.containsAlias(KEY_ALIAS)) store.deleteEntry(KEY_ALIAS);
  if (store.containsAlias(KEY_ALIAS)) return (SecretKey) store.getKey(KEY_ALIAS, null);
  KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(
    KEY_ALIAS,
    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
  )
    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
    .setRandomizedEncryptionRequired(true)
    .build());
  return gen.generateKey();
 }

 /** 使用 AndroidKeyStore AES-GCM 加密保存学号与密码。 */
 public static void saveCredentials(Context c, String account, String password) throws Exception {
  JSONObject payload = new JSONObject();
  payload.put("account", account);
  payload.put("password", password);
  byte[] plain = payload.toString().getBytes(StandardCharsets.UTF_8);

  Cipher cipher;
  try {
   SecretKey key = getOrCreateKey(false);
   cipher = Cipher.getInstance("AES/GCM/NoPadding");
   cipher.init(Cipher.ENCRYPT_MODE, key);
  } catch (UnrecoverableKeyException | InvalidKeyException e) {
   SecretKey key = getOrCreateKey(true);
   cipher = Cipher.getInstance("AES/GCM/NoPadding");
   cipher.init(Cipher.ENCRYPT_MODE, key);
  }

  byte[] encrypted = cipher.doFinal(plain);
  byte[] iv = cipher.getIV();
  AtomicFile target = credFile(c);
  FileOutputStream out = null;
  try {
   out = target.startWrite();
   DataOutputStream stream = new DataOutputStream(out);
   stream.writeInt(iv.length);
   stream.write(iv);
   stream.writeInt(encrypted.length);
   stream.write(encrypted);
   stream.flush();
   target.finishWrite(out);
  } catch (Exception e) {
   if (out != null) target.failWrite(out);
   throw e;
  }
 }

 /** 解密读取本机保存的学号与密码，不存在或失败返回 null。 */
 public static String[] readCredentials(Context c) {
  if (!hasCredentials(c)) return null;
  try (DataInputStream in = new DataInputStream(credFile(c).openRead())) {
   int ivLen = in.readInt();
   if (ivLen < 12 || ivLen > 32) throw new IOException("IV 长度异常");
   byte[] iv = new byte[ivLen];
   in.readFully(iv);
   int dataLen = in.readInt();
   if (dataLen < 16 || dataLen > 16384) throw new IOException("密文长度异常");
   byte[] data = new byte[dataLen];
   in.readFully(data);
   SecretKey key = getOrCreateKey(false);
   Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
   cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
   String text = new String(cipher.doFinal(data), StandardCharsets.UTF_8);
   JSONObject obj = new JSONObject(text);
   String acc = obj.optString("account", "");
   String pwd = obj.optString("password", "");
   if (acc.isEmpty() || pwd.isEmpty()) return null;
   return new String[]{acc, pwd};
  } catch (Exception e) {
   return null;
  }
 }

 /** 清除加密凭据与 KeyStore 密钥（保留已有课表）。 */
 public static void clearCredentials(Context c) {
  credFile(c).delete();
  try {
   KeyStore store = KeyStore.getInstance("AndroidKeyStore");
   store.load(null);
   if (store.containsAlias(KEY_ALIAS)) store.deleteEntry(KEY_ALIAS);
  } catch (Exception ignored) {}
 }

 /** 关闭自动同步并删除已保存的账号密码。 */
 public static void disableAndClear(Context c) {
  Context app = c.getApplicationContext();
  clearCredentials(app);
  prefs(app).edit()
    .putBoolean("jwAutoSyncEnabled", false)
    .putBoolean("jwAutoSyncAuthFailed", false)
    .remove("jwAutoSyncAccountMask")
    .putString("jwAutoSyncMessage", "已清除保存的账号密码并关闭自动同步，原有课表已保留。")
    .putLong("jwAutoSyncTick", System.nanoTime())
    .apply();
 }

 /** 登录验证并开启记住密码自动同步（后台线程执行网络操作，主线程回写结果与回调）。 */
 public static void loginAndEnable(Context c, String account, String password, Runnable onDone) {
  final Context app = c.getApplicationContext();
  final String acc = account == null ? "" : account.trim();
  final String pwd = password == null ? "" : password;
  if (acc.isEmpty() || pwd.isEmpty()) {
   setMessage(app, "请输入教务系统学号和密码。");
   if (onDone != null) MAIN.post(onDone);
   return;
  }
  if (!BUSY.compareAndSet(false, true)) {
   setMessage(app, "正在同步教务系统，请稍候…");
   if (onDone != null) MAIN.post(onDone);
   return;
  }
  setMessage(app, "正在登录教务系统并获取个人课表…");
  new Thread(() -> {
   try {
    JSONObject clean = fetchAndValidate(acc, pwd);
    saveCredentials(app, acc, pwd);
    int count = clean.getJSONArray("courses").length();
    int slots = countSlots(clean);
    MAIN.post(() -> {
     try {
      PersonalImport.save(app, clean.toString());
      prefs(app).edit()
        .putBoolean("jwAutoSyncEnabled", true)
        .putBoolean("jwAutoSyncAuthFailed", false)
        .putString("jwAutoSyncAccountMask", maskAccount(acc))
        .putLong("jwAutoSyncLastAttempt", System.currentTimeMillis())
        .putLong("jwAutoSyncLastSuccess", System.currentTimeMillis())
        .putString("jwAutoSyncMessage", "登录成功并已加密保存密码，已同步 " + count + " 条排课规则（" + slots + " 个时段）。")
        .putLong("jwAutoSyncTick", System.nanoTime())
        .commit();
     } catch (Exception e) {
      setMessage(app, "课表保存失败：" + e.getMessage());
     } finally {
      BUSY.set(false);
      notifyTick(app);
      if (onDone != null) onDone.run();
     }
    });
   } catch (Exception e) {
    final String err = formatError(e);
    MAIN.post(() -> {
     setMessage(app, err);
     BUSY.set(false);
     notifyTick(app);
     if (onDone != null) onDone.run();
    });
   }
  }, "jw-auto-login").start();
 }

 /** 供 MainActivity.onResume 调用：每次进入或回到前台立即静默检查更新（带 5 秒防抖）。 */
 public static void syncIfNeeded(Context c) {
  Context app = c.getApplicationContext();
  if (!isEnabled(app) || isAuthFailed(app) || !hasCredentials(app)) return;
  long now = System.currentTimeMillis();
  long lastAttempt = prefs(app).getLong("jwAutoSyncLastAttempt", 0L);
  if (now - lastAttempt < AUTO_COOLDOWN_MS) return;
  syncNow(app, false, null);
 }

 /** 立即执行或静默检查个人课表更新；manual=true 时忽略防抖与认证熔断。 */
 public static void syncNow(Context c, boolean manual, Runnable onDone) {
  final Context app = c.getApplicationContext();
  if (!isEnabled(app) || !hasCredentials(app)) {
   if (manual) {
    setMessage(app, "尚未开启记住密码自动同步，请先登录教务系统。");
    emitToast("尚未开启记住密码自动同步，请先登录教务系统", false, true);
   }
   if (onDone != null) MAIN.post(onDone);
   return;
  }
  if (!manual && isAuthFailed(app)) {
   if (onDone != null) MAIN.post(onDone);
   return;
  }
  if (!BUSY.compareAndSet(false, true)) {
   if (manual) {
    setMessage(app, "正在同步教务系统，请稍候…");
    emitToast("正在同步教务课表，请稍候…", true, false);
   }
   if (onDone != null) MAIN.post(onDone);
   return;
  }
  prefs(app).edit()
    .putLong("jwAutoSyncLastAttempt", System.currentTimeMillis())
    .putString("jwAutoSyncMessage", manual ? "正在后台登录并同步教务课表…" : "正在静默检查教务课表更新…")
    .putLong("jwAutoSyncTick", System.nanoTime())
    .apply();
  emitToast(manual ? "正在同步教务课表…" : "正在自动同步课表…", true, false);

  new Thread(() -> {
   try {
    String[] cred = readCredentials(app);
    if (cred == null) throw new AuthException("本机保存的凭据已失效，请重新输入学号密码。");
    JSONObject clean = fetchAndValidate(cred[0], cred[1]);
    String nextJson = clean.toString();
    int count = clean.getJSONArray("courses").length();
    int slots = countSlots(clean);

    MAIN.post(() -> {
     try {
      SharedPreferences p = prefs(app);
      boolean active = PersonalImport.active(app);
      String existing = p.getString("jwPersonal", "");
      boolean changed = !active || !sameCourses(existing, nextJson);
      if (changed) {
       PersonalImport.save(app, nextJson);
      }
      String msg = changed
        ? ("教务课表已自动更新：" + count + " 条排课规则（" + slots + " 个时段），自建课程已保留。")
        : ("同步完成，个人课表暂无变化（" + count + " 条排课规则）。");
      p.edit()
        .putBoolean("jwAutoSyncAuthFailed", false)
        .putLong("jwAutoSyncLastSuccess", System.currentTimeMillis())
        .putString("jwAutoSyncMessage", msg)
        .putLong("jwAutoSyncTick", System.nanoTime())
        .commit();
      emitToast(
        changed ? ("课表已自动更新（共 " + count + " 条排课）") : "课表已是最新，暂无变化",
        false,
        false
      );
     } catch (Exception e) {
      setMessage(app, "课表校验或保存失败：" + e.getMessage());
      emitToast("课表校验或保存失败", false, true);
     } finally {
      BUSY.set(false);
      notifyTick(app);
      if (onDone != null) onDone.run();
     }
    });
   } catch (AuthException auth) {
    final String msg = auth.getMessage() + "（已暂停自动重试，原有课表已保留）";
    MAIN.post(() -> {
     prefs(app).edit()
       .putBoolean("jwAutoSyncAuthFailed", true)
       .putString("jwAutoSyncMessage", msg)
       .putLong("jwAutoSyncTick", System.nanoTime())
       .commit();
     emitToast("教务登录已失效，请重新验证", false, true);
     BUSY.set(false);
     notifyTick(app);
     if (onDone != null) onDone.run();
    });
   } catch (Exception e) {
    final String msg = (manual ? "同步失败：" : "自动检查失败（下次打开重试）：") + formatError(e);
    MAIN.post(() -> {
     setMessage(app, msg);
     emitToast("同步失败，已保留本地课表", false, true);
     BUSY.set(false);
     notifyTick(app);
     if (onDone != null) onDone.run();
    });
   }
  }, "jw-auto-sync").start();
 }

 private static JSONObject fetchAndValidate(String account, String password) throws Exception {
  JSONObject raw = fetchPersonalTimetable(account, password);
  return PersonalImport.validate(raw.toString());
 }

 private static boolean sameCourses(String aJson, String bJson) {
  if (aJson == null || aJson.isEmpty()) return false;
  try {
   JSONObject a = PersonalImport.validate(aJson);
   JSONObject b = PersonalImport.validate(bJson);
   return Objects.equals(a.getJSONArray("courses").toString(), b.getJSONArray("courses").toString());
  } catch (Exception e) {
   return false;
  }
 }

 private static int countSlots(JSONObject clean) {
  int total = 0;
  JSONArray arr = clean.optJSONArray("courses");
  if (arr == null) return 0;
  for (int i = 0; i < arr.length(); i++) {
   JSONObject c = arr.optJSONObject(i);
   if (c != null && c.optJSONArray("weeks") != null) total += c.optJSONArray("weeks").length();
  }
  return total;
 }

 private static String formatError(Exception e) {
  String msg = e.getMessage();
  if (msg == null || msg.trim().isEmpty()) return e.getClass().getSimpleName();
  return msg;
 }

 /**
  * 强智教务密码混淆编码规则：
  * 将 "学号%%%密码" 的前 20 个字符依次插入 scode 前 sxh[i] 个字符，剩余部分直接拼接。
  */
 public static String encodeCredentials(String account, String password, String sessData) throws AuthException {
  if (sessData == null || !sessData.contains("#")) {
   throw new AuthException("教务登录会话参数异常");
  }
  String[] parts = sessData.split("#", 2);
  String scode = parts[0];
  String sxh = parts[1].trim();
  String code = account + "%%%" + password;
  StringBuilder encoded = new StringBuilder(code.length() + scode.length());
  for (int i = 0; i < code.length(); i++) {
   if (i < 20 && i < sxh.length()) {
    char d = sxh.charAt(i);
    if (d < '0' || d > '9') throw new AuthException("教务登录会话索引异常");
    int n = d - '0';
    if (scode.length() < n) throw new AuthException("教务登录会话长度不足");
    encoded.append(code.charAt(i)).append(scode, 0, n);
    scode = scode.substring(n);
   } else {
    encoded.append(code.substring(i));
    break;
   }
  }
  return encoded.toString();
 }

 /** 使用纯原生 HttpsURLConnection 登录教务系统并抓取个人课表页面。 */
 public static JSONObject fetchPersonalTimetable(String account, String password) throws Exception {
  Map<String, String> cookies = new LinkedHashMap<>();

  // 1. 初始化会话 Cookie
  HttpResult init = httpRequest(ORIGIN + "/", null, cookies);
  if (init.status >= 400) throw new IOException("无法访问教务首页（HTTP " + init.status + "）");

  // 2. 获取动态编码因子 scode#sxh
  HttpResult sess = httpRequest(ORIGIN + "/Logon.do?method=logon&flag=sess", Collections.emptyMap(), cookies);
  if (sess.status >= 400) throw new IOException("获取登录会话失败（HTTP " + sess.status + "）");
  String encoded = encodeCredentials(account, password, sess.body);

  // 3. 提交登录表单
  Map<String, String> loginFields = new LinkedHashMap<>();
  loginFields.put("userAccount", account);
  loginFields.put("userPassword", "");
  loginFields.put("encoded", encoded);
  HttpResult loginRes = httpRequest(ORIGIN + "/Logon.do?method=logon", loginFields, cookies);
  if (isLoginPage(loginRes.finalUrl, loginRes.body)) {
   throw new AuthException(extractLoginError(loginRes.body));
  }

  // 4. 获取我的课表页面 /jsxsd/xskb/xskb_list.do
  HttpResult xskb = httpRequest(ORIGIN + "/jsxsd/xskb/xskb_list.do", null, cookies);
  if (isLoginPage(xskb.finalUrl, xskb.body)) {
   throw new AuthException("教务会话未生效，请检查账号密码或登录限制。");
  }

  // 若教务默认选中非目标学期且可选，则切回 TARGET_SEMESTER
  String selectedTerm = detectSelectedSemester(xskb.body);
  if (!selectedTerm.isEmpty() && !TARGET_SEMESTER.equals(selectedTerm) && xskb.body.contains(TARGET_SEMESTER)) {
   Map<String, String> termFields = new LinkedHashMap<>();
   termFields.put("xnxq01id", TARGET_SEMESTER);
   xskb = httpRequest(ORIGIN + "/jsxsd/xskb/xskb_list.do", termFields, cookies);
  }

  return parseXskbHtml(xskb.body);
 }

 private static boolean isLoginPage(String url, String body) {
  if (url != null && url.contains("/Logon.do")) return true;
  if (body == null) return true;
  return body.contains("id=\"loginForm\"") || body.contains("id='loginForm'") || body.contains("name=\"userAccount\"");
 }

 private static String extractLoginError(String body) {
  if (body == null) return "教务登录失败，请核对学号和密码";
  Matcher m = Pattern.compile("<(?:font|span|div|p)[^>]*id=[\"']?(?:showMsg|errorMsg)[\"']?[^>]*>(.*?)</", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(body);
  if (m.find()) {
   String txt = stripHtml(m.group(1)).trim();
   if (!txt.isEmpty()) return txt;
  }
  if (body.contains("密码错误") || body.contains("用户名或密码")) return "学号或密码错误";
  if (body.contains("name=\"RANDOMCODE\"") || body.contains("id=\"SafeCodeImg\"")) return "教务系统要求输入验证码，请先通过网页登录验证一次";
  return "登录未通过，请核对教务学号和密码";
 }

 private static String detectSelectedSemester(String html) {
  Matcher sel = Pattern.compile("<select[^>]*id=[\"']?xnxq01id[\"']?[^>]*>(.*?)</select>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(html);
  if (!sel.find()) return "";
  Matcher opt = Pattern.compile("<option[^>]*selected[^>]*value=[\"']?([^\"'\\s>]+)[\"']?", Pattern.CASE_INSENSITIVE).matcher(sel.group(1));
  if (opt.find()) return opt.group(1).trim();
  Matcher opt2 = Pattern.compile("<option[^>]*value=[\"']?([^\"'\\s>]+)[\"']?[^>]*selected", Pattern.CASE_INSENSITIVE).matcher(sel.group(1));
  return opt2.find() ? opt2.group(1).trim() : "";
 }

 private static final class HttpResult {
  final int status;
  final String finalUrl;
  final String body;
  HttpResult(int status, String finalUrl, String body) {
   this.status = status;
   this.finalUrl = finalUrl;
   this.body = body;
  }
 }

 private static void checkAllowedUrl(URL url) throws IOException {
  if (!"https".equalsIgnoreCase(url.getProtocol()) || !"jw.gdcp.edu.cn".equalsIgnoreCase(url.getHost())) {
   throw new IOException("禁止访问非教务域名：" + url.getHost());
  }
 }

 private static HttpResult httpRequest(String targetUrl, Map<String, String> postFields, Map<String, String> cookies) throws IOException {
  URL url = new URL(targetUrl);
  String method = postFields == null ? "GET" : "POST";
  byte[] bodyBytes = null;
  if (postFields != null) {
   StringBuilder sb = new StringBuilder();
   for (Map.Entry<String, String> e : postFields.entrySet()) {
    if (sb.length() > 0) sb.append('&');
    sb.append(URLEncoder.encode(e.getKey(), "UTF-8")).append('=').append(URLEncoder.encode(e.getValue(), "UTF-8"));
   }
   bodyBytes = sb.toString().getBytes(StandardCharsets.UTF_8);
  }

  for (int hop = 0; hop < 8; hop++) {
   checkAllowedUrl(url);
   HttpsURLConnection conn = (HttpsURLConnection) url.openConnection();
   conn.setInstanceFollowRedirects(false);
   conn.setConnectTimeout(TIMEOUT_MS);
   conn.setReadTimeout(TIMEOUT_MS);
   conn.setRequestMethod(method);
   conn.setRequestProperty("User-Agent", USER_AGENT);
   conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
   conn.setRequestProperty("Referer", ORIGIN + "/");
   if (!cookies.isEmpty()) {
    StringBuilder ck = new StringBuilder();
    for (Map.Entry<String, String> e : cookies.entrySet()) {
     if (ck.length() > 0) ck.append("; ");
     ck.append(e.getKey()).append('=').append(e.getValue());
    }
    conn.setRequestProperty("Cookie", ck.toString());
   }
   if ("POST".equals(method) && bodyBytes != null) {
    conn.setDoOutput(true);
    conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
    conn.getOutputStream().write(bodyBytes);
   }

   int status = conn.getResponseCode();
   collectCookies(conn, cookies);

   if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
    String loc = conn.getHeaderField("Location");
    conn.disconnect();
    if (loc == null || loc.isEmpty()) throw new IOException("重定向目标为空");
    url = new URL(url, loc);
    method = "GET";
    bodyBytes = null;
    continue;
   }

   InputStream stream = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
   byte[] raw = readStream(stream);
   String contentType = conn.getContentType();
   conn.disconnect();
   String charset = (contentType != null && contentType.toLowerCase(Locale.ROOT).contains("gb")) ? "GB18030" : "UTF-8";
   String text = new String(raw, charset);
   return new HttpResult(status, url.toString(), text);
  }
  throw new IOException("教务系统重定向次数过多");
 }

 private static void collectCookies(HttpURLConnection conn, Map<String, String> cookies) {
  for (Map.Entry<String, List<String>> entry : conn.getHeaderFields().entrySet()) {
   if (entry.getKey() != null && "set-cookie".equalsIgnoreCase(entry.getKey())) {
    for (String header : entry.getValue()) {
     int semi = header.indexOf(';');
     String pair = semi >= 0 ? header.substring(0, semi).trim() : header.trim();
     int eq = pair.indexOf('=');
     if (eq > 0) {
      String name = pair.substring(0, eq).trim();
      String val = pair.substring(eq + 1).trim();
      if (val.isEmpty() || header.toLowerCase(Locale.ROOT).contains("max-age=0")) cookies.remove(name);
      else cookies.put(name, val);
     }
    }
   }
  }
 }

 private static byte[] readStream(InputStream in) throws IOException {
  if (in == null) return new byte[0];
  ByteArrayOutputStream out = new ByteArrayOutputStream();
  byte[] buf = new byte[8192];
  int n;
  while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
  return out.toByteArray();
 }

 // ==================== xskb_list.do 纯 Java 解析（与 jw-parser.js 完全等价） ====================

 private static final class FontNode {
  final String title;
  final String nameAttr;
  final String text;
  FontNode(String title, String nameAttr, String text) {
   this.title = title;
   this.nameAttr = nameAttr;
   this.text = text;
  }
 }

 private static final class CourseRule {
  final String name;
  final String teacher;
  final String position;
  final int day;
  final int[] sections;
  final Set<Integer> weeks = new TreeSet<>();
  CourseRule(String name, String teacher, String position, int day, int[] sections) {
   this.name = name;
   this.teacher = teacher;
   this.position = position;
   this.day = day;
   this.sections = sections;
  }
 }

 private static final Pattern TIMETABLE_PATTERN = Pattern.compile("<table\\b[^>]*\\bid\\s*=\\s*[\"']?timetable[\"']?[^>]*>(.*?)</table>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
 private static final Pattern DIV_OPEN_OR_CLOSE = Pattern.compile("<(/?)div\\b[^>]*>", Pattern.CASE_INSENSITIVE);
 private static final Pattern KBCONTENT_OPEN = Pattern.compile("<div\\b([^>]*\\bclass\\s*=\\s*[\"'][^\"']*\\bkbcontent\\b[^\"']*[\"'][^>]*)>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
 private static final Pattern ATTR_ID = Pattern.compile("\\bid\\s*=\\s*[\"']?([^\"'\\s>]+)", Pattern.CASE_INSENSITIVE);
 private static final Pattern ID_DAY = Pattern.compile("-(\\d)-[124]$");
 private static final Pattern FONT_TAG = Pattern.compile("<font\\b([^>]*)>(.*?)</font>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
 private static final Pattern ATTR_TITLE = Pattern.compile("\\btitle\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))", Pattern.CASE_INSENSITIVE);
 private static final Pattern ATTR_NAME = Pattern.compile("\\bname\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))", Pattern.CASE_INSENSITIVE);
 private static final Pattern SECTION_RANGE = Pattern.compile("\\[(\\d{1,2})-(\\d{1,2})节\\]");
 private static final Pattern WEEK_PART = Pattern.compile("^(\\d+)(?:-(\\d+))?(单|双)?$");

 /** 解析周次文本（例如 "5,9-13(周)[01-02节]"），返回排序去重后的周次数组。 */
 public static List<Integer> parseWeeks(String text) throws JSONException {
  String spec = text.replaceAll("[（(]周[）)].*$", "")
    .replaceAll("周.*$", "")
    .replaceAll("[（()）\\s]", "")
    .replace('，', ',');
  Set<Integer> result = new TreeSet<>();
  for (String part : spec.split(",")) {
   if (part.isEmpty()) continue;
   Matcher m = WEEK_PART.matcher(part);
   if (!m.matches()) throw new JSONException("无法识别周次：" + text);
   int a = Integer.parseInt(m.group(1));
   int b = m.group(2) == null ? a : Integer.parseInt(m.group(2));
   String parity = m.group(3);
   if (a < 1 || b > 20 || b < a) throw new JSONException("当前版本支持第1—20周");
   for (int w = a; w <= b; w++) {
    if (parity == null || ("单".equals(parity) ? (w % 2 == 1) : (w % 2 == 0))) {
     result.add(w);
    }
   }
  }
  if (result.isEmpty()) throw new JSONException("周次为空：" + text);
  return new ArrayList<>(result);
 }

 /** 解析 /jsxsd/xskb/xskb_list.do 的 HTML，输出符合 gdcp-personal-timetable v1 的 JSONObject。 */
 public static JSONObject parseXskbHtml(String html) throws JSONException {
  if (html == null || html.isEmpty()) throw new JSONException("课表页面为空");
  String selectedTerm = detectSelectedSemester(html);
  if (!selectedTerm.isEmpty() && !TARGET_SEMESTER.equals(selectedTerm)) {
   throw new JSONException("当前学期为 " + selectedTerm + "，非目标学期 " + TARGET_SEMESTER);
  }
  Matcher tableMatcher = TIMETABLE_PATTERN.matcher(html);
  if (!tableMatcher.find()) {
   throw new JSONException("未找到个人课表（#timetable）");
  }
  String tableHtml = tableMatcher.group(1);

  // 检查首行单元格数，防止误解析全校课表
  Matcher firstTr = Pattern.compile("<tr\\b[^>]*>(.*?)</tr>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(tableHtml);
  if (firstTr.find()) {
   int cells = 0;
   Matcher cellM = Pattern.compile("<t[dh]\\b", Pattern.CASE_INSENSITIVE).matcher(firstTr.group(1));
   while (cellM.find()) cells++;
   if (cells > 10) throw new JSONException("仅支持个人课表，不支持全校课表");
  }

  Map<String, CourseRule> merged = new LinkedHashMap<>();
  int errors = 0;
  Matcher kbMatcher = KBCONTENT_OPEN.matcher(tableHtml);
  while (kbMatcher.find()) {
   String attrs = kbMatcher.group(1);
   Matcher idAttr = ATTR_ID.matcher(attrs);
   String blockId = idAttr.find() ? idAttr.group(1) : "";
   int start = kbMatcher.end();
   int end = findClosingDiv(tableHtml, start);
   if (end < 0) continue;
   String blockHtml = tableHtml.substring(start, end);

   List<FontNode> fonts = new ArrayList<>();
   Matcher fm = FONT_TAG.matcher(blockHtml);
   while (fm.find()) {
    String fAttrs = fm.group(1);
    String title = extractAttr(ATTR_TITLE, fAttrs);
    String nameAttr = extractAttr(ATTR_NAME, fAttrs);
    String text = stripHtml(fm.group(2)).trim();
    fonts.add(new FontNode(title, nameAttr, text));
   }

   List<Integer> weekIndices = new ArrayList<>();
   for (int i = 0; i < fonts.size(); i++) {
    FontNode f = fonts.get(i);
    if (f.title != null && f.title.contains("周次") && SECTION_RANGE.matcher(f.text).find()) {
     weekIndices.add(i);
    }
   }

   for (int idxPos = 0; idxPos < weekIndices.size(); idxPos++) {
    int wfIndex = weekIndices.get(idxPos);
    FontNode wf = fonts.get(wfIndex);
    try {
     int prevWeek = -1;
     for (int j = wfIndex - 1; j >= 0; j--) {
      String t = fonts.get(j).title;
      if (t != null && t.contains("周次")) { prevWeek = j; break; }
     }
     StringBuilder nameBuf = new StringBuilder();
     String teacher = "";
     for (int j = prevWeek + 1; j < wfIndex; j++) {
      FontNode pf = fonts.get(j);
      if (pf.title == null && pf.nameAttr == null && !pf.text.isEmpty()) {
       nameBuf.append(pf.text);
      }
      if ("教师".equals(pf.title)) {
       teacher = pf.text;
      }
     }
     String name = nameBuf.toString().trim();
     if (name.isEmpty()) throw new JSONException("缺少课程名称");

     int nextWeek = fonts.size();
     for (int j = wfIndex + 1; j < fonts.size(); j++) {
      String t = fonts.get(j).title;
      if (t != null && t.contains("周次")) { nextWeek = j; break; }
     }
     String position = "";
     for (int j = wfIndex + 1; j < nextWeek; j++) {
      FontNode sf = fonts.get(j);
      if ("教室".equals(sf.title)) {
       position = sf.text;
       break;
      }
     }

     Matcher idDay = ID_DAY.matcher(blockId);
     if (!idDay.find()) throw new JSONException("无法确定星期");
     int day = Integer.parseInt(idDay.group(1));

     Matcher range = SECTION_RANGE.matcher(wf.text);
     if (!range.find()) throw new JSONException("无法确定节次");
     int a = Integer.parseInt(range.group(1));
     int b = Integer.parseInt(range.group(2));
     if (a < 1 || b > 12 || b < a) throw new JSONException("节次超出范围");
     int[] sections = new int[b - a + 1];
     for (int s = 0; s < sections.length; s++) sections[s] = a + s;

     List<Integer> ws = parseWeeks(wf.text);
     String key = name + "\u0000" + teacher + "\u0000" + position + "\u0000" + day + "\u0000" + Arrays.toString(sections);
     CourseRule rule = merged.get(key);
     if (rule == null) {
      rule = new CourseRule(name, teacher, position, day, sections);
      merged.put(key, rule);
     }
     rule.weeks.addAll(ws);
    } catch (Exception ex) {
     errors++;
    }
   }
  }

  if (errors > 0) throw new JSONException("有 " + errors + " 条课程无法解析，未导入任何数据");
  if (merged.isEmpty()) throw new JSONException("未解析到任何个人课程");

  JSONArray courses = new JSONArray();
  for (CourseRule r : merged.values()) {
   JSONObject item = new JSONObject();
   item.put("name", r.name);
   item.put("teacher", r.teacher);
   item.put("position", r.position);
   item.put("day", r.day);
   JSONArray secArr = new JSONArray();
   for (int s : r.sections) secArr.put(s);
   JSONArray wkArr = new JSONArray();
   for (int w : r.weeks) wkArr.put(w);
   item.put("sections", secArr);
   item.put("weeks", wkArr);
   courses.put(item);
  }
  JSONObject result = new JSONObject();
  result.put("format", "gdcp-personal-timetable");
  result.put("version", 1);
  result.put("semester", TARGET_SEMESTER);
  result.put("courses", courses);
  return result;
 }

 private static int findClosingDiv(String html, int pos) {
  int depth = 1;
  Matcher m = DIV_OPEN_OR_CLOSE.matcher(html);
  m.region(pos, html.length());
  while (m.find()) {
   if ("/".equals(m.group(1))) {
    depth--;
    if (depth == 0) return m.start();
   } else {
    depth++;
   }
  }
  return -1;
 }

 private static String extractAttr(Pattern p, String attrs) {
  Matcher m = p.matcher(attrs);
  if (!m.find()) return null;
  for (int i = 1; i <= 3; i++) {
   if (m.group(i) != null) return decodeEntities(m.group(i)).trim();
  }
  return null;
 }

 private static String stripHtml(String s) {
  if (s == null) return "";
  return decodeEntities(s.replaceAll("<[^>]+>", ""));
 }

 private static String decodeEntities(String s) {
  return s.replace("&nbsp;", " ")
    .replace("&amp;", "&")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&#39;", "'");
 }
}
