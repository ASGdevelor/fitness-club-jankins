package config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.io.StringReader;

public class ApplicationConfig {

    private final String environment;
    private final int maxTrainingParticipants;
    private final int maxActiveBookingsPerClient;

    private ApplicationConfig(
            String environment,
            int maxTrainingParticipants,
            int maxActiveBookingsPerClient) {

        this.environment = environment;
        this.maxTrainingParticipants = maxTrainingParticipants;
        this.maxActiveBookingsPerClient = maxActiveBookingsPerClient;
    }

    public static ApplicationConfig load() {
        String configPath = System.getProperty("app.config");

        if (configPath == null || configPath.isBlank()) {
            configPath = System.getenv("APP_CONFIG");
        }

        if (configPath == null || configPath.isBlank()) {
            throw new IllegalArgumentException(
                    "Не указан файл конфигурации. Используйте -Dapp.config или APP_CONFIG");
        }

        return load(configPath);
    }

    public static ApplicationConfig load(String configPath) {
        Path path = Path.of(configPath);

        if (!Files.exists(path)) {
            throw new IllegalArgumentException(
                    "Файл конфигурации не найден: " + configPath);
        }

        Properties properties = new Properties();

        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);

            if (content.startsWith("\uFEFF")) {
                content = content.substring(1);
            }

            properties.load(new StringReader(content));

        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Не удалось прочитать конфигурацию: " + configPath, e);
        }

        String environment = getRequired(properties, "app.environment");

        if (!environment.equals("dev") && !environment.equals("test")) {
            throw new IllegalArgumentException(
                    "Неподдерживаемое окружение: " + environment);
        }

        int maxParticipants = getPositiveInt(
                properties, "max.training.participants");

        int maxBookings = getPositiveInt(
                properties, "max.active.bookings.per.client");

        return new ApplicationConfig(
                environment,
                maxParticipants,
                maxBookings);
    }

    private static String getRequired(Properties properties, String key) {
        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Отсутствует обязательная настройка: " + key);
        }

        return value.trim();
    }

    private static int getPositiveInt(Properties properties, String key) {
        String value = getRequired(properties, key);

        try {
            int number = Integer.parseInt(value);

            if (number <= 0 || number > 1000) {
                throw new IllegalArgumentException(
                        "Значение " + key + " должно быть от 1 до 1000");
            }

            return number;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Настройка " + key + " должна быть целым числом", e);
        }
    }

    public String getEnvironment() {
        return environment;
    }

    public int getMaxTrainingParticipants() {
        return maxTrainingParticipants;
    }

    public int getMaxActiveBookingsPerClient() {
        return maxActiveBookingsPerClient;
    }
}
