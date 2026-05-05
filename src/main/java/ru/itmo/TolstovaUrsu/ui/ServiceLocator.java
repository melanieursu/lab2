package ru.itmo.TolstovaUrsu.ui;

import ru.itmo.TolstovaUrsu.service.ReportService;
import ru.itmo.TolstovaUrsu.storage.AppStorage;

public class ServiceLocator {

    private static ReportService service;
    private static AppStorage    storage;

    public static void init(ReportService svc, AppStorage sto) {
        service = svc;
        storage = sto;
    }

    public static ReportService getService() { return service; }
    public static AppStorage    getStorage() { return storage; }
}
