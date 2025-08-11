package app.messages;

public record TaskResult(Object result, String workerId) implements Response {}
