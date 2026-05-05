package ru.itmo.TolstovaUrsu.storage;

import ru.itmo.TolstovaUrsu.service.ReportService;
import ru.itmo.TolstovaUrsu.storage.XmlFileStorage.LoadResult;

import java.io.File;

/**
 * Координирует сохранение и загрузку всех данных.
 *
 * Гарантирует атомарность загрузки:
 * данные в памяти заменяются ТОЛЬКО если файл прошёл валидацию.
 */
public class AppStorage {

    private final ReportService  service;
    private final XmlFileStorage xmlStorage = new XmlFileStorage();
    private final FileValidator  validator  = new FileValidator();

    public AppStorage(ReportService service) {
        this.service = service;
    }

    /** Сохранить все данные в XML-файл. */
    public void save(String path) throws Exception {
        File file = new File(path);
        xmlStorage.save(file, service.getAllReports(), service.getAllLines());
    }

    /**
     * Загрузить данные из XML-файла.
     * При любой ошибке данные в памяти НЕ меняются.
     */
    public void load(String path) throws Exception {
        File file = new File(path);

        if (!file.exists())
            throw new IllegalArgumentException(
                    "Ошибка загрузки: файл не найден — " + path);
        if (!file.canRead())
            throw new IllegalArgumentException(
                    "Ошибка загрузки: файл недоступен для чтения — " + path);

        // 1. Разобрать XML (ошибка = битый файл)
        LoadResult result;
        try {
            result = xmlStorage.load(file);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Ошибка загрузки: не удалось разобрать XML — " + e.getMessage());
        }

        // 2. Проверить целостность (до изменения данных в памяти)
        validator.validate(result);   // бросает FileValidationException при ошибке

        // 3. Только теперь заменяем данные в памяти
        service.replaceAll(result.reports, result.lines);
    }
}
