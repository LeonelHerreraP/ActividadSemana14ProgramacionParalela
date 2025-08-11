package app.actors;

import akka.actor.typed.ActorRef;
import akka.actor.typed.ActorSystem;
import akka.actor.typed.Behavior;
import akka.actor.typed.SupervisorStrategy;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.PoolRouter;
import akka.actor.typed.javadsl.Routers;
import akka.actor.typed.receptionist.Receptionist;
import akka.actor.typed.receptionist.ServiceKey;

import app.messages.Command;
import app.messages.Task;

import java.time.Duration;

public class SupervisorActor {
    public static final ServiceKey<Command> SERVICE_KEY =
            ServiceKey.create(Command.class, "worker-service");

    public static Behavior<Command> create() {
        return Behaviors.setup(ctx -> {
            var strategy = SupervisorStrategy.restart()
                    .withLimit(3, Duration.ofMinutes(1))
                    .withLoggingEnabled(true);

            // Pool de 4 workers con supervisión
            PoolRouter<Command> pool = Routers.pool(
                    4,
                    Behaviors.supervise(WorkerActor.create()).onFailure(strategy)
            ).withRoundRobinRouting();

            Behavior<Command> poolBehavior = pool;
            ActorRef<Command> router = ctx.spawn(poolBehavior, "worker-pool");

            ctx.getSystem().receptionist().tell(Receptionist.register(SERVICE_KEY, router));

            return Behaviors.receive(Command.class)
                    .onMessage(Task.class, task -> { router.tell(task); return Behaviors.same(); })
                    .build();
        });
    }

    // Singleton para Lambda (reutiliza ActorSystem entre invocaciones)
    public static final class ActorSystemHolder {
        private static final ActorSystem<Command> SYSTEM =
                ActorSystem.create(SupervisorActor.create(), "actor-system");
        private ActorSystemHolder() {}
        public static ActorSystem<Command> system() { return SYSTEM; }
    }
}
