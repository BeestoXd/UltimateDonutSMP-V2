package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** /crate keyall for the whole network: every server gives the keys to its own players and answers. */
public final class NetworkKeyAll {

    /** How long the sender waits for the other servers. */
    private static final long ANSWER_TICKS = 40L;
    private static final int NO_SUCH_CRATE = -1;

    record Request(UUID id, String crateId, int amount) {
    }

    /**
     * @param granted how many players got their keys there, or a negative number when that server has no
     *                crate with this name
     */
    public record Answer(UUID request, String serverId, int granted) {

        public boolean knowsTheCrate() {
            return granted >= 0;
        }
    }

    private final UltimateDonutSmp2 plugin;
    private final Map<UUID, List<Answer>> waiting = new ConcurrentHashMap<>();

    NetworkKeyAll(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    /** Asks the other servers and hands over their answers after {@link #ANSWER_TICKS}. */
    public void ask(String crateId, int amount, Consumer<List<Answer>> whenAnswered) {
        Request request = new Request(UUID.randomUUID(), crateId, amount);
        List<Answer> answers = new CopyOnWriteArrayList<>();
        waiting.put(request.id(), answers);
        plugin.getCrossServerManager().tellServers(CrossServerManager.TYPE_KEY_ALL, format(request));
        plugin.getSpigotScheduler().runGlobalLater(() -> {
            waiting.remove(request.id());
            whenAnswered.accept(List.copyOf(answers));
        }, ANSWER_TICKS);
    }

    void receive(String argument) {
        Request request = parseRequest(argument);
        if (request == null) {
            return;
        }
        int granted = plugin.getCrateManager().getCrate(request.crateId()) == null
                ? NO_SUCH_CRATE
                : plugin.getKeyAllManager().grantCrateKeys(request.crateId(), request.amount(), false);
        plugin.getCrossServerManager().tellServers(CrossServerManager.TYPE_KEY_ALL_ANSWER,
                format(new Answer(request.id(), plugin.getCrossServerManager().serverId(), granted)));
    }

    void receiveAnswer(String argument) {
        Answer answer = parseAnswer(argument);
        List<Answer> answers = answer == null ? null : waiting.get(answer.request());
        if (answers != null) {
            answers.add(answer);
        }
    }

    static String format(Request request) {
        return request.id() + "," + NetworkRoster.encode(request.crateId()) + "," + request.amount();
    }

    static String format(Answer answer) {
        return answer.request() + "," + NetworkRoster.encode(answer.serverId()) + "," + answer.granted();
    }

    static Request parseRequest(String argument) {
        String[] parts = argument.split(",");
        try {
            Request request = new Request(
                    UUID.fromString(parts[0]), NetworkRoster.decode(parts[1]), Integer.parseInt(parts[2]));
            return request.amount() > 0 ? request : null;
        } catch (RuntimeException malformed) {
            return null;
        }
    }

    static Answer parseAnswer(String argument) {
        String[] parts = argument.split(",");
        try {
            return new Answer(UUID.fromString(parts[0]), NetworkRoster.decode(parts[1]), Integer.parseInt(parts[2]));
        } catch (RuntimeException malformed) {
            return null;
        }
    }
}
