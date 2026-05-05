package ru.itmo.TolstovaUrsu.cli;

import ru.itmo.TolstovaUrsu.cli.commands.*;
import ru.itmo.TolstovaUrsu.service.ReportService;
import ru.itmo.TolstovaUrsu.storage.AppStorage;
import ru.itmo.TolstovaUrsu.validation.ValidationException;

import java.util.*;

/**
 * Читает строки из консоли и передаёт управление нужной команде.
 *
 * Вся логика команд — в пакете cli/commands.
 * Здесь только: регистрация команд, разбор строки ввода, диспетчеризация.
 */
public class CommandInterpreter {

    private final Map<String, Command> commands = new LinkedHashMap<>();
    private final Scanner              scanner;

    public CommandInterpreter(ReportService service, AppStorage storage, Scanner scanner) {
        this.scanner = scanner;
        registerCommands(new CommandContext(service, storage, scanner));
    }

    /** Регистрирует все доступные команды. */
    private void registerCommands(CommandContext ctx) {
        register(new RepCreateSampleCommand(ctx));
        register(new RepAddLineCommand(ctx));
        register(new RepListCommand(ctx));
        register(new RepShowCommand(ctx));
        register(new RepLinesCommand(ctx));
        register(new RepUpdateLineCommand(ctx));
        register(new RepDelLineCommand(ctx));
        register(new RepFinalizeCommand(ctx));
        register(new RepSignCommand(ctx));
        register(new RepExportCommand(ctx));
        register(new SaveCommand(ctx));
        register(new LoadCommand(ctx));
    }

    private void register(Command command) {
        commands.put(command.name(), command);
    }

    /** Основной цикл: читаем команды до "exit". */
    public void run() {
        System.out.println("Система отчётов по анализам (ЛР2, предметная область 6)");
        System.out.println("Введите 'help' для списка команд, 'exit' для выхода.");
        System.out.println();

        while (true) {
            System.out.print("> ");
            String rawLine = scanner.nextLine().trim();
            if (rawLine.isBlank()) continue;

            String[] tokens = tokenize(rawLine);
            if (tokens.length == 0) continue;

            String commandName = tokens[0].toLowerCase();

            if ("exit".equals(commandName)) {
                System.out.println("AREVUAR!");
                return;
            }
            if ("help".equals(commandName)) {
                printHelp();
                continue;
            }

            Command command = commands.get(commandName);
            if (command == null) {
                System.out.println("Неизвестная команда: '" + commandName
                        + "'. Введите 'help' для списка команд.");
                continue;
            }

            try {
                command.execute(tokens);
            } catch (ValidationException e) {
                System.out.println(e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Ошибка: ожидалось числовое значение.");
            }
        }
    }

    private void printHelp() {
        System.out.println("Доступные команды:");
        for (Command cmd : commands.values()) {
            System.out.printf("  %-55s%n", cmd.usage());
        }
        System.out.println("  help");
        System.out.println("  exit");
    }

    /**
     * Разбивает строку на токены с учётом кавычек.
     * "Water report #1" считается одним токеном.
     */
    private String[] tokenize(String line) {
        List<String> tokens  = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ' ' && !inQuotes) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }
        if (!current.isEmpty()) tokens.add(current.toString());
        return tokens.toArray(new String[0]);
    }
}
