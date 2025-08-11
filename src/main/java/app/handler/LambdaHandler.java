package app.handler;

import app.actors.SupervisorActor;
import app.messages.*;

import akka.actor.typed.ActorRef;
import akka.actor.typed.javadsl.AskPattern;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;

public class LambdaHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Duration ASK_TIMEOUT = Duration.ofSeconds(2);

    static class InputDto {
        public String op;
        public List<Integer> data;
        public String text;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent req, Context ctx) {
        try {
            InputDto in = MAPPER.readValue(req.getBody(), InputDto.class);
            validate(in);

            ActorRef<Command> supervisor = SupervisorActor.ActorSystemHolder.system();
            var future = AskPattern.<Command, Response>ask(
                    supervisor,
                    replyTo -> new Task(in.op, in.data, in.text, replyTo),
                    ASK_TIMEOUT,
                    SupervisorActor.ActorSystemHolder.system().scheduler()
            );

            Response res = future.toCompletableFuture().join();

            if (res instanceof TaskResult r) {
                String body = MAPPER.writeValueAsString(Map.of(
                        "status", "ok",
                        "result", r.result(),
                        "workerId", r.workerId()
                ));
                return response(200, body);
            } else if (res instanceof TaskFailed f) {
                return response(500, MAPPER.writeValueAsString(Map.of("status","error","message",f.reason())));
            } else {
                return response(500, MAPPER.writeValueAsString(Map.of("status","error","message","unknown response")));
            }
        } catch (CompletionException ce) {
            // Crash de worker / timeout, no exponemos stacktrace (OWASP)
            return response(500, jsonError("processing_failed"));
        } catch (Exception e) {
            return response(400, jsonError("invalid_request"));
        }
    }

    private void validate(InputDto in) {
        if (in == null || in.op == null) throw new IllegalArgumentException("op required");
        if ("sum".equalsIgnoreCase(in.op) && (in.data == null || in.data.isEmpty())) {
            throw new IllegalArgumentException("data required for sum");
        }
        if ("upper".equalsIgnoreCase(in.op) && (in.text == null)) {
            throw new IllegalArgumentException("text required for upper");
        }
    }

    private APIGatewayProxyResponseEvent response(int status, String body) {
        return new APIGatewayProxyResponseEvent()
                .withStatusCode(status)
                .withHeaders(Map.of("Content-Type","application/json"))
                .withBody(body);
    }

    private String jsonError(String code) {
        try { return MAPPER.writeValueAsString(Map.of("status","error","code",code)); }
        catch (Exception ignored) { return "{\"status\":\"error\"}"; }
    }
}
