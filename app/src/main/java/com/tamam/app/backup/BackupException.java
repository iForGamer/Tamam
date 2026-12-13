package com.tamam.app.backup;

public class BackupException extends Exception {

    public enum Problem {
        EMPTY,
        UNREADABLE,
        NOT_TAMAM,
        NEWER_VERSION,
        INVALID_DATA
    }

    private final Problem problem;

    public BackupException(Problem problem) {
        super(problem.name());
        this.problem = problem;
    }

    public Problem getProblem() {
        return problem;
    }
}
