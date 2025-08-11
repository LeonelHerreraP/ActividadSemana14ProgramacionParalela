package app;

import akka.actor.typed.ActorSystem;
import akka.actor.typed.javadsl.AskPattern;
import app.actors.SupervisorActor;
import app.messages.*;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletionStage;

public class Main {
    public static void main(String[] args) {
        ActorSystem<Command> system = ActorSystem.create(SupervisorActor.create(), "local-system");

        send(system, new Task("sum", List.of(1, 2, 3), null, null));
        send(system, new Task("upper", null, "hola mundo", null));
        send(system, new Task("fail", null, null, null));
        send(system, new Task("sum", List.of(10, 20), null, null));

        try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
        system.terminate();
    }

    private static void send(ActorSystem<Command> system, Task t) {
        CompletionStage<Response> future = AskPattern.ask(
                system,
                reply -> new Task(t.op(), t.data(), t.text(), reply),
                Duration.ofSeconds(2),
                system.scheduler()
        );

        future.whenComplete((res, ex) -> {
            if (ex != null) {
                System.out.println("❌ Error: " + ex.getMessage());
            } else if (res instanceof TaskResult r) {
                System.out.println("✅ Resultado: " + r.result() + " (worker " + r.workerId() + ")");
            } else if (res instanceof TaskFailed f) {
                System.out.println("⚠ Falló tarea: " + f.reason());
            }
        });
    }
}
