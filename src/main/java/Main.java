
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import model.Client;
import model.Trainer;
import model.Training;
import monitoring.MetricsServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import repository.InMemoryTrainingRepository;
import repository.TrainingRepository;
import service.FitnessCenter;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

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

            // общий реестр метрик Prometheus
            PrometheusMeterRegistry registry =
                    new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

            //  репозиторий тренировок
            TrainingRepository repository =
                    new InMemoryTrainingRepository();


            Trainer trainer = new Trainer(1, "Anna");


            Training yoga = new Training(1, "Yoga", trainer, 5);
            Training pilates = new Training(2, "Pilates", trainer, 2);


            repository.save(yoga);
            repository.save(pilates);

            // Prometheus
            FitnessCenter fitnessCenter =
                    new FitnessCenter(repository, registry);


            fitnessCenter.registerClient(
                    1, new Client(101, "Ivan"));


            fitnessCenter.registerClient(
                    1, new Client(101, "Ivan"));


            fitnessCenter.registerClient(
                    999, new Client(102, "Petr"));


            fitnessCenter.registerClient(
                    2, new Client(103, "Alex"));

            fitnessCenter.registerClient(
                    2, new Client(104, "Maria"));


            fitnessCenter.registerClient(
                    2, new Client(105, "Dmitry"));

            fitnessCenter.registerClient(1, new Client(106, "Olga"));

            logger.info("Демонстрационные операции выполнены!");

            // HTTP-сервер метрик
            MetricsServer metricsServer = new MetricsServer(registry);
            metricsServer.start();

            logger.info("Мониторинг запущен!");

        } catch (IOException e) {
            logger.error(
                    "Ошибка загрузки конфигурации или запуска сервера", e);
        }
    }
}
