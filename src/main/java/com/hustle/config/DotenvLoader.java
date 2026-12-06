package com.hustle.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

public class DotenvLoader implements EnvironmentPostProcessor, Ordered {
  @Override
  public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
    Map<String, Object> values = new LinkedHashMap<>();
    Path cwd = Path.of("").toAbsolutePath().normalize();
    List<Path> dirs = cwd.getParent() == null
        ? List.of(cwd, cwd.resolve("hustlebackend"))
        : List.of(cwd.getParent(), cwd, cwd.resolve("hustlebackend"));
    for (Path dir : dirs) {
      read(dir.resolve(".env"), values);
      read(dir.resolve(".env.local"), values);
    }
    if (values.isEmpty()) return;
    MapPropertySource source = new MapPropertySource("dotenv", values);
    if (environment.getPropertySources().contains(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME)) {
      environment.getPropertySources().addAfter(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, source);
    } else {
      environment.getPropertySources().addFirst(source);
    }
  }

  private static void read(Path file, Map<String, Object> values) {
    if (!Files.isRegularFile(file)) return;
    List<String> lines;
    try {
      lines = Files.readAllLines(file);
    } catch (IOException exception) {
      throw new IllegalStateException("Could not read " + file, exception);
    }
    for (String raw : lines) {
      String line = raw.trim();
      if (line.isEmpty() || line.startsWith("#")) continue;
      if (line.startsWith("export ")) line = line.substring(7).trim();
      int split = line.indexOf('=');
      if (split < 1) continue;
      String key = line.substring(0, split).trim();
      String value = line.substring(split + 1).trim();
      if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'")))) {
        value = value.substring(1, value.length() - 1);
      }
      values.put(key, value);
    }
  }

  @Override
  public int getOrder() {
    return Ordered.LOWEST_PRECEDENCE;
  }
}
