package campus;

import campus.config.LocalDatabase;
import java.nio.file.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Swap {
  public static void main(String[] args) throws Exception {
    boolean local = Boolean.getBoolean("swap.local");
    Path stop = Path.of("local-mysql", "STOP");
    if (local) {
      var props = LocalDatabase.start(stop.getParent(), Integer.getInteger("swap.port", 33387));
      props.forEach(System::setProperty);
      Files.deleteIfExists(stop);
    }
    var context = SpringApplication.run(Swap.class, args);
    if (local) {
      // stop.cmd 只通知同一目录中的实例，先关闭 Web 服务，再由关闭钩子停止独立的数据库。
      while (context.isActive() && !Files.exists(stop)) Thread.sleep(600);
      if (context.isActive()) context.close();
      System.exit(0);
    }
  }
}
