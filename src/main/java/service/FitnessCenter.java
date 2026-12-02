
package service;

import config.ApplicationConfig;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import model.Client;
import model.Training;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import repository.TrainingRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class FitnessCenter {

    private static final Logger logger =
            LoggerFactory.getLogger(FitnessCenter.class);

    private final TrainingRepository repository;
    private final ApplicationConfig config;
    private final String adminSecret;

    private final Counter operationsCounter;
    private final Counter successCounter;
    private final Counter errorCounter;
    private final Timer operationTimer;
    private final Counter noAvailableSeatsCounter;
    private final Counter clientBookingLimitCounter;

    public FitnessCenter(TrainingRepository repository) {
        this(repository, new SimpleMeterRegistry(), null);
    }

    public FitnessCenter(
            TrainingRepository repository,
            MeterRegistry registry) {
        this(repository, registry, null);
    }

    public FitnessCenter(
            TrainingRepository repository,
            MeterRegistry registry,
            ApplicationConfig config) {
        this(
                repository,
                registry,
                config,
                System.getenv("FITNESS_ADMIN_SECRET")
        );
    }

    public FitnessCenter(
            TrainingRepository repository,
            MeterRegistry registry,
            ApplicationConfig config,
            String adminSecret) {

        this.repository = repository;
        this.config = config;
        this.adminSecret = adminSecret;

        this.operationsCounter = Counter.builder("application.operations")
                .description("Total number of registration attempts")
                .register(registry);

        this.successCounter = Counter.builder(
                        "application.operations.success")
                .description("Number of successful registrations")
                .register(registry);

        this.errorCounter = Counter.builder("application.operations.error")
                .description("Number of unsuccessful registrations")
                .register(registry);

        this.noAvailableSeatsCounter = Counter.builder(
                        "application.registrations.no_available_seats")
                .description("Registration attempts when training is full")
                .register(registry);

        this.clientBookingLimitCounter = Counter.builder(
                        "application.registrations.client_booking_limit")
                .description(
                        "Registration attempts exceeding client booking limit")
                .register(registry);

        this.operationTimer = Timer.builder("application.operation.duration")
                .description("Registration operation duration")
                .register(registry);
    }

    public boolean registerClient(int trainingId, Client client) {
        operationsCounter.increment();

        return operationTimer.record(() ->
                registerClientInternal(trainingId, client));
    }

    private boolean registerClientInternal(int trainingId, Client client) {

        Training training = repository.findById(trainingId);

        if (training == null) {
            errorCounter.increment();
            logger.warn("Тренировка с ID {} не найдена", trainingId);
            return false;
        }

        boolean alreadyEnrolled = training.getParticipants().stream()
                .anyMatch(c -> c.getId() == client.getId());

        if (alreadyEnrolled) {
            errorCounter.increment();
            logger.warn("Клиент {} уже записан на тренировку ID: {}",
                    client.getName(), trainingId);
            return false;
        }

        int maxParticipants = training.getMaxParticipants();

        if (config != null) {
            maxParticipants = Math.min(
                    maxParticipants,
                    config.getMaxTrainingParticipants());
        }

        if (training.getParticipants().size() >= maxParticipants) {
            errorCounter.increment();
            noAvailableSeatsCounter.increment();
            logger.warn("Нет свободных мест на тренировке ID: {}", trainingId);
            return false;
        }

        if (config != null) {
            long activeBookings = repository.findAll().stream()
                    .flatMap(t -> t.getParticipants().stream())
                    .filter(c -> c.getId() == client.getId())
                    .count();

            if (activeBookings >= config.getMaxActiveBookingsPerClient()) {
                errorCounter.increment();
                clientBookingLimitCounter.increment();

                logger.warn(
                        "Клиент {} превысил лимит активных записей: {}",
                        client.getName(),
                        config.getMaxActiveBookingsPerClient());

                return false;
            }
        }

        training.getParticipants().add(client);

        successCounter.increment();

        logger.info("Клиент {} успешно записан на тренировку ID: {}",
                client.getName(), trainingId);

        return true;
    }

    public boolean cancelRegistration(
            int trainingId,
            int clientId,
            String suppliedSecret) {

        if (!isValidAdminSecret(suppliedSecret)) {
            logger.warn("Отмена записи отклонена: неверный административный секрет");
            return false;
        }

        Training training = repository.findById(trainingId);

        if (training == null) {
            logger.warn(
                    "Отмена записи отклонена: тренировка с ID {} не найдена",
                    trainingId);
            return false;
        }

        boolean removed = training.getParticipants().removeIf(
                client -> client.getId() == clientId);

        if (!removed) {
            logger.warn(
                    "Отмена записи отклонена: клиент {} не записан на тренировку {}",
                    clientId, trainingId);
            return false;
        }

        logger.info(
                "Администратор отменил запись клиента {} на тренировку {}",
                clientId, trainingId);

        return true;
    }

    private boolean isValidAdminSecret(String suppliedSecret) {
        if (adminSecret == null || adminSecret.isBlank()
                || suppliedSecret == null || suppliedSecret.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                adminSecret.getBytes(StandardCharsets.UTF_8),
                suppliedSecret.getBytes(StandardCharsets.UTF_8));
    }
}
