package app.messages;

import akka.actor.typed.ActorRef;
import java.util.List;

public record Task(String op, List<Integer> data, String text, ActorRef<Response> replyTo)
        implements Command {}
