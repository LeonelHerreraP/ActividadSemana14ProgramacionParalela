package app.actors;

import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.*;
import app.messages.*;

import java.util.UUID;

public class WorkerActor extends AbstractBehavior<Command> {
    private final String workerId = UUID.randomUUID().toString();

    public static Behavior<Command> create() {
        return Behaviors.setup(WorkerActor::new);
    }

    private WorkerActor(ActorContext<Command> ctx) { super(ctx); }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder().onMessage(Task.class, this::onTask).build();
    }

    private Behavior<Command> onTask(Task t) {
        getContext().getLog().info("Worker {} processing op={}", workerId, t.op());
        if ("fail".equalsIgnoreCase(t.op())) {
            // 1) responder explícitamente error
            t.replyTo().tell(new TaskFailed("simulated_crash"));
            // 2) y luego forzar el reinicio para evidenciar tolerancia a fallos
            throw new RuntimeException("Simulated crash by request.");
        }
        Object result = switch (t.op()) {
            case "sum" -> (t.data() == null ? 0 :
                    t.data().stream().mapToInt(Integer::intValue).sum());
            case "upper" -> (t.text() == null ? "" : t.text().toUpperCase());
            default -> "unknown-op";
        };
        t.replyTo().tell(new TaskResult(result, workerId));
        return this;
    }
}
