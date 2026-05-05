package ru.itmo.TolstovaUrsu.cli.commands;

import ru.itmo.TolstovaUrsu.validation.ValidationException;

/**
 * Единый интерфейс для всех команд CLI.
 *
 * Каждая команда:
 *  — знает своё имя (name),
 *  — умеет выполниться (execute),
 *  — умеет объяснить использование (usage).
 */
public interface Command {

    /** Имя команды в нижнем регистре, например "rep_list". */
    String name();

    /**
     * Выполнить команду.
     *
     * @param tokens  токены строки ввода; tokens[0] — имя команды
     * @throws ValidationException  если данные некорректны
     */
    void execute(String[] tokens) throws ValidationException;

    /** Краткое описание для help. */
    String usage();
}
