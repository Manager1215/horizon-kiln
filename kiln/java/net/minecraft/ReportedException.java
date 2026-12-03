package net.minecraft;

/** Kiln's stand-in for {@code ReportedException}: an exception carrying its crash report. */
public class ReportedException extends RuntimeException {
    private final CrashReport report;

    public ReportedException(CrashReport report) {
        super(report.getTitle(), report.getException());
        this.report = report;
    }

    public CrashReport getReport() {
        return report;
    }

    /** What went wrong: the report's exception, as vanilla's (a log names the cause, not only the report's title). */
    @Override
    public Throwable getCause() {
        return report.getException();
    }

    @Override
    public String getMessage() {
        return report.getTitle();
    }
}
