
import config.ApplicationConfig;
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

public class Main {

    private static final Logger logger =
            LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {

        try {
            // Загружаем внешнюю конфигурацию
            ApplicationConfig config = ApplicationConfig.load();

            logger.info("Фитнес-клуб запущен!");
            logger.info("Среда: {}", config.getEnvironment());
            logger.info("Максимум участников тренировки: {}",
                    config.getMaxTrainingParticipants());
            logger.info("Максимум активных записей клиента: {}",
                    config.getMaxActiveBookingsPerClient());

            // Общий реестр метрик Prometheus
            PrometheusMeterRegistry registry =
                    new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

            // Репозиторий тренировок
            TrainingRepository repository =
                    new InMemoryTrainingRepository();

            Trainer trainer = new Trainer(1, "Anna");

            // Тренировка для демонстрации ограничения вместимости
            Training yoga = new Training(
                    1,
                    "Yoga",
                    trainer,
                    config.getMaxTrainingParticipants()
            );

            repository.save(yoga);

            // Создаём дополнительные тренировки
            // для демонстрации ограничения записей клиента
            int maxBookings = config.getMaxActiveBookingsPerClient();

            for (int i = 2; i <= maxBookings + 2; i++) {
                Training training = new Training(
                        i,
                        "Training " + i,
                        trainer,
                        config.getMaxTrainingParticipants()
                );

                repository.save(training);
            }

            // Передаём конфигурацию в FitnessCenter
            FitnessCenter fitnessCenter =
                    new FitnessCenter(repository, registry, config);

            // Демонстрация ограничения вместимости
            logger.info("Демонстрация ограничения вместимости");

            for (int i = 1;
                 i <= config.getMaxTrainingParticipants();
                 i++) {

                fitnessCenter.registerClient(
                        1,
                        new Client(100 + i, "Client" + i)
                );
            }

            // Следующая запись должна быть отклонена
            fitnessCenter.registerClient(
                    1,
                    new Client(999, "Overflow Client")
            );

            // Демонстрация ограничения активных записей клиента
            logger.info("Демонстрация ограничения записей клиента");

            Client testClient = new Client(500, "Test Client");

            for (int i = 2; i <= maxBookings + 1; i++) {
                fitnessCenter.registerClient(i, testClient);
            }

            // Попытка превысить лимит
            fitnessCenter.registerClient(maxBookings + 2, testClient);

            logger.info("Демонстрационные операции выполнены!");

            // HTTP-сервер метрик
            MetricsServer metricsServer = new MetricsServer(registry);
            metricsServer.start();

            logger.info("Мониторинг запущен!");

        } catch (IllegalArgumentException e) {
            logger.error("Ошибка конфигурации: {}", e.getMessage(), e);
        } catch (IOException e) {
            logger.error("Ошибка запуска сервера метрик", e);
        }
    }
}
