package campus.config;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Windows 单机演示专用。仅使用自己的数据目录和端口，不接管系统 MySQL。 */
public final class LocalDatabase {
  private LocalDatabase() {}

  private static Path findServer() {
    List<Path> roots = new ArrayList<>();
    if (System.getenv("MYSQL_HOME") != null) roots.add(Path.of(System.getenv("MYSQL_HOME")));
    roots.add(Path.of("mysql"));
    roots.add(Path.of("D:/mysql-9.7.0-winx64"));
    for (String ver : List.of("8.4", "8.0", "9.7", "9.5"))
      roots.add(Path.of("C:/Program Files/MySQL/MySQL Server " + ver));
    for (String p : System.getenv("PATH").split(File.pathSeparator))
      if (p.contains("mysql") || p.contains("MySQL")) roots.add(Path.of(p).resolve(".."));
    return roots.stream()
        .map(p -> p.toAbsolutePath().normalize().resolve("bin/mysqld.exe"))
        .filter(Files::isRegularFile)
        .findFirst()
        .orElseThrow(
            () ->
                new IllegalStateException(
                    "Set MYSQL_HOME to a MySQL Server 8.0.16+ directory or use the external"
                        + " database profile."));
  }

  private static Process launch(Path server, Path dir, String... options) throws IOException {
    var cmd =
        new ArrayList<>(
            List.of(
                server.toString(),
                "--no-defaults",
                "--console",
                "--basedir=" + server.getParent().getParent(),
                "--datadir=" + dir.resolve("data"),
                "--innodb-buffer-pool-size=64M",
                "--skip-log-bin",
                "--mysqlx=OFF"));
    cmd.addAll(Arrays.asList(options));
    return new ProcessBuilder(cmd)
        .directory(dir.toFile())
        .redirectErrorStream(true)
        .redirectOutput(ProcessBuilder.Redirect.appendTo(dir.resolve("mysql.log").toFile()))
        .start();
  }

  public static Map<String, String> start(Path directory, int port) throws Exception {
    Path dir = directory.toAbsolutePath().normalize(), server = findServer();
    Files.createDirectories(dir);
    // Windows 下部分 MySQL 版本会截断含中文的 datadir，使用独立的 ASCII 路径。
    if (!java.nio.charset.StandardCharsets.US_ASCII.newEncoder().canEncode(dir.toString())) {
      Path link = dir.resolve("instance.id");
      if (!Files.exists(link))
        Files.writeString(link, UUID.randomUUID().toString(), StandardOpenOption.CREATE_NEW);
      String instance = UUID.fromString(Files.readString(link).strip()).toString();
      String base = System.getenv().getOrDefault("SWAP_DATA_HOME", System.getenv("LOCALAPPDATA"));
      dir = Path.of(base, "SwapCourse", instance).toAbsolutePath().normalize();
      if (!java.nio.charset.StandardCharsets.US_ASCII.newEncoder().canEncode(dir.toString()))
        throw new IOException("Set SWAP_DATA_HOME to a writable ASCII path");
      Files.createDirectories(dir);
    }
    System.out.println("Database files: " + dir);
    try (var socket = new ServerSocket(port, 1, InetAddress.getByName("127.0.0.1"))) {
      port = socket.getLocalPort();
    }
    Path credentials = dir.resolve("local.key"), setup = dir.resolve("init.sql");
    if (!Files.exists(credentials)) {
      if (Files.exists(dir.resolve("data")))
        throw new IOException("Existing data directory has no matching key");
      Files.writeString(
          credentials,
          UUID.randomUUID() + "Aa1!" + UUID.randomUUID(),
          StandardOpenOption.CREATE_NEW);
    }
    String secret = Files.readString(credentials).strip();
    if (!secret.matches("[0-9a-f-]{36}Aa1![0-9a-f-]{36}"))
      throw new IOException("Invalid local.key");
    if (!Files.exists(dir.resolve("data/mysql"))) {
      System.out.println("Preparing an isolated MySQL instance...");
      if (launch(server, dir, "--initialize-insecure").waitFor() != 0)
        throw new IOException("See " + dir.resolve("mysql.log"));
    }
    String password = secret.substring(0, 36) + "Bb2!";
    Files.writeString(
        setup,
        "ALTER USER 'root'@'localhost' IDENTIFIED BY '"
            + secret
            + "';\n"
            + "CREATE DATABASE IF NOT EXISTS swap_course CHARACTER SET utf8mb4;\n"
            + "CREATE USER IF NOT EXISTS 'swap'@'127.0.0.1' IDENTIFIED BY '"
            + password
            + "';\n"
            + "GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES, INDEX ON swap_course.* TO"
            + " 'swap'@'127.0.0.1';\n");
    var child =
        launch(
            server,
            dir,
            "--bind-address=127.0.0.1",
            "--port=" + port,
            "--init-file=" + setup,
            "--secure-file-priv=NULL");
    String url =
        "jdbc:mysql://127.0.0.1:"
            + port
            + "/swap_course?characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true&connectTimeout=3000";
    Runtime.getRuntime()
        .addShutdownHook(
            new Thread(
                () -> {
                  if (!child.isAlive()) return;
                  try (var c = DriverManager.getConnection(url, "root", secret);
                      var stmt = c.createStatement()) {
                    stmt.execute("SHUTDOWN");
                  } catch (SQLException ignored) {
                    /* 服务器关闭时连接可先行断开 */
                  }
                  try {
                    if (!child.waitFor(10, TimeUnit.SECONDS)) child.destroy();
                  } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                  }
                }));
    for (int i = 0; i < 120 && child.isAlive(); i++) {
      Thread.sleep(500);
      try (var c = DriverManager.getConnection(url, "swap", password)) {
        Files.deleteIfExists(setup);
        System.out.println(
            "MySQL " + c.getMetaData().getDatabaseProductVersion() + " ready on 127.0.0.1:" + port);
        return Map.of(
            "spring.datasource.url",
            url,
            "spring.datasource.username",
            "swap",
            "spring.datasource.password",
            password);
      } catch (SQLException e) {
        if (i == 119) throw e;
      }
    }
    throw new IOException("MySQL startup failed. Check " + dir.resolve("mysql.log"));
  }
}
