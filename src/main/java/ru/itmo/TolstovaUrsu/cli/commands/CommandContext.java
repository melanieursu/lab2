package ru.itmo.TolstovaUrsu.cli.commands;

import ru.itmo.TolstovaUrsu.service.ReportService;
import ru.itmo.TolstovaUrsu.storage.AppStorage;

import java.util.Scanner;

public final class CommandContext {

    private final ReportService service;
    private final AppStorage    storage;
    private final Scanner       scanner;

    public CommandContext(ReportService service, AppStorage storage, Scanner scanner) {
        this.service = service;
        this.storage = storage;
        this.scanner = scanner;
    }

    public ReportService getService() { return service; }
    public AppStorage    getStorage() { return storage; }
    public Scanner       getScanner() { return scanner; }
}
