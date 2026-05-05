package ru.itmo.TolstovaUrsu.cli.commands;

import ru.itmo.TolstovaUrsu.validation.ValidationException;

/** Подписывает отчёт (переводит FINAL → SIGNED). */
public class RepSignCommand extends BaseCommand {

    private static final String DEFAULT_SIGNER = "ursu";

    public RepSignCommand(CommandContext ctx) {
        super(ctx);
    }

    @Override public String name()  { return "rep_sign"; }
    @Override public String usage() { return "rep_sign <report_id>"; }

    @Override
    public void execute(String[] tokens) throws ValidationException {
        if (!requireTokens(tokens, 2)) return;

        long reportId = parseLong(tokens[1], "report_id");
        ctx.getService().signReport(reportId, DEFAULT_SIGNER);
        System.out.println("OK report " + reportId + " SIGNED by " + DEFAULT_SIGNER);
    }
}
