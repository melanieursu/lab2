package ru.itmo.TolstovaUrsu;

import ru.itmo.TolstovaUrsu.cli.CommandInterpreter;
import ru.itmo.TolstovaUrsu.service.ReportService;
import ru.itmo.TolstovaUrsu.storage.AppStorage;
import ru.itmo.TolstovaUrsu.ui.LabApp;
import ru.itmo.TolstovaUrsu.ui.ServiceLocator;

import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        boolean cliMode  = false;
        String  autoLoad = null;

        for (int i = 0; i < args.length; i++) {
            if ("--cli".equals(args[i]))  cliMode  = true;
            if ("--load".equals(args[i]) && i + 1 < args.length)
                autoLoad = args[i + 1];
        }

        ReportService service = new ReportService();
        AppStorage    storage = new AppStorage(service);

        // регистрируем для javafx ui
        ServiceLocator.init(service, storage);

        // автозагрузка при старте
        if (autoLoad != null) {
            try {
                storage.load(autoLoad);
                System.out.println("Данные загружены из " + autoLoad);
            } catch (Exception e) {
                System.err.println("Не удалось загрузить файл: " + e.getMessage());
            }
        }

        if (cliMode) {
            Scanner scanner = new Scanner(System.in);
            CommandInterpreter interpreter = new CommandInterpreter(service, storage, scanner);
            interpreter.run();
            scanner.close();
        } else {
            LabApp.startUI(args);
        }
    }
}
