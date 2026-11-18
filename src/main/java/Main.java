
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import monitoring.MetricsServer;
import service.FitnessCenter;
import repository.InMemoryTrainingRepository;
import repository.TrainingRepository;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

public class Main {

    private static final Logger logger =
            LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {

        Properties properties = new Properties();

        try (InputStream input = Main.class
                .getClassLoader()
                .getResourceAsStream("application.properties")) {

            if (input == null) {
                logger.error("Файл application.properties не найден!");
                return;
            }

            properties.load(input);

            logger.info("Фитнес-клуб запущен!");
            logger.info("Название: {}", properties.getProperty("app.name"));
            logger.info("Среда: {}", properties.getProperty("app.environment"));

            //  общий реестр метрик Prometheus
            PrometheusMeterRegistry registry =
                    new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

            // Создаём репозиторий тренировок
            TrainingRepository repository =
                    new InMemoryTrainingRepository();


            FitnessCenter fitnessCenter =
                    new FitnessCenter(repository, registry);


            MetricsServer metricsServer = new MetricsServer(registry);
            metricsServer.start();

            logger.info("Мониторинг запущен!");

        } catch (IOException e) {
            logger.error("Ошибка загрузки конфигурации или запуска сервера", e);
        }
    }
}
