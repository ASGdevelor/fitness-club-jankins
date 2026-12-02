
package config;

public class ConfigCheckMain {

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                throw new IllegalArgumentException(
                        "Не указан путь к файлу конфигурации"
                );
            }

            ApplicationConfig config =
                    ApplicationConfig.load(args[0]);

            System.out.println("Конфигурация успешно загружена");
            System.out.println("Среда: " + config.getEnvironment());
            System.out.println(
                    "Максимум участников тренировки: "
                            + config.getMaxTrainingParticipants()
            );
            System.out.println(
                    "Максимум активных записей клиента: "
                            + config.getMaxActiveBookingsPerClient()
            );

        } catch (IllegalArgumentException exception) {
            System.err.println(
                    "Ошибка конфигурации: " + exception.getMessage()
            );
            System.exit(1);
        }
    }
}
