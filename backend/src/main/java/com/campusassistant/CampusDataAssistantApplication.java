package com.campusassistant;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.MapPropertySource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@SpringBootApplication
public class CampusDataAssistantApplication {

    public static void main(String[] args) {
        Map<String, Object> dotenvProperties = loadDotenvProperties();
        SpringApplication application =
                new SpringApplication(CampusDataAssistantApplication.class);

        if (!dotenvProperties.isEmpty()) {
            application.addInitializers(context ->
                    context.getEnvironment().getPropertySources().addFirst(
                            new MapPropertySource("projectDotEnv", dotenvProperties)
                    )
            );
        }
        application.run(args);
    }

    private static Map<String, Object> loadDotenvProperties() {
        Path backendEnv = Path.of(".env");
        Path projectEnv = Path.of("..", ".env");

        Path envDirectory;
        if (Files.isRegularFile(backendEnv)) {
            envDirectory = backendEnv.toAbsolutePath().getParent();
        } else if (Files.isRegularFile(projectEnv)) {
            envDirectory = projectEnv.toAbsolutePath().getParent();
        } else {
            System.err.println("No .env file found in backend/ or project root.");
            return Map.of();
        }

        try {
            Dotenv dotenv = Dotenv.configure()
                    .directory(envDirectory.toString())
                    .ignoreIfMissing()
                    .ignoreIfMalformed()
                    .load();

            Map<String, Object> properties = new HashMap<>();
            dotenv.entries().forEach(entry ->
                    properties.put(entry.getKey(), entry.getValue())
            );

            putIfPresent(properties, "openai.api.key",
                    dotenv.get("OPENROUTER_API_KEY"));
            putIfPresent(properties, "openai.model",
                    dotenv.get("OPENROUTER_MODEL"));
            putIfPresent(properties, "openai.api.url",
                    dotenv.get("OPENROUTER_API_URL"));

            System.out.println("Loaded project .env from: " + envDirectory);
            System.out.println("OpenRouter key present in .env: "
                    + (dotenv.get("OPENROUTER_API_KEY") != null
                    && !dotenv.get("OPENROUTER_API_KEY").isBlank()));
            return properties;
        } catch (Exception e) {
            System.err.println("Could not load .env: " + e.getMessage());
            return Map.of();
        }
    }

    private static void putIfPresent(
            Map<String, Object> properties, String propertyName, String value) {
        if (value != null && !value.isBlank()) {
            properties.put(propertyName, value.trim());
        }
    }
}