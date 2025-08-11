package app.messages;

public sealed interface Response permits TaskResult, TaskFailed {}
