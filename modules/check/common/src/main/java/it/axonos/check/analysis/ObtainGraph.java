package it.axonos.check.analysis;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class ObtainGraph {

    public static final String BLOCK = "block/";

    private static final class Slot {
        private final Set<String> options;
        private final List<Rule> rules = new ArrayList<>();
        private boolean satisfied;

        private Slot(Set<String> options) {
            this.options = options;
        }
    }

    private static final class Rule {
        private final List<Slot> slots;
        private final Set<String> outputs;
        private int pending;

        private Rule(List<Slot> slots, Set<String> outputs) {
            this.slots = slots;
            this.outputs = outputs;
            this.pending = slots.size();
        }
    }

    private final Map<Set<String>, Slot> slots = new HashMap<>();
    private final Map<String, List<Slot>> slotsByNode = new HashMap<>();
    private final Map<String, List<Rule>> rulesByOutput = new HashMap<>();
    private final List<Rule> free = new ArrayList<>();
    private final Set<String> sources = new HashSet<>();
    private final Set<String> forbidden = new HashSet<>();
    private final Set<String> obtained = new HashSet<>();

    public void source(String node) {
        sources.add(node);
    }

    public void forbid(String node) {
        forbidden.add(node);
    }

    public void rule(Collection<Set<String>> inputs, Set<String> outputs) {
        if (outputs.isEmpty()) {
            return;
        }
        List<Slot> needed = new ArrayList<>();
        for (Set<String> options : new HashSet<>(inputs)) {
            needed.add(slot(options));
        }
        Rule rule = new Rule(needed, Set.copyOf(outputs));
        for (Slot slot : needed) {
            slot.rules.add(rule);
        }
        for (String output : rule.outputs) {
            rulesByOutput.computeIfAbsent(output, key -> new ArrayList<>()).add(rule);
        }
        if (needed.isEmpty()) {
            free.add(rule);
        }
    }

    private Slot slot(Set<String> options) {
        Slot known = slots.get(options);
        if (known != null) {
            return known;
        }
        Slot slot = new Slot(Set.copyOf(options));
        slots.put(slot.options, slot);
        for (String option : slot.options) {
            slotsByNode.computeIfAbsent(option, key -> new ArrayList<>()).add(slot);
        }
        return slot;
    }

    public void solve(Set<String> assumed) {
        obtained.clear();
        slots.values().forEach(slot -> {
            slot.satisfied = false;
            slot.rules.forEach(rule -> rule.pending = rule.slots.size());
        });
        Deque<String> queue = new ArrayDeque<>();
        for (String node : assumed) {
            if (obtained.add(node)) {
                queue.add(node);
            }
        }
        for (String node : sources) {
            obtain(node, queue);
        }
        for (Rule rule : free) {
            rule.outputs.forEach(output -> obtain(output, queue));
        }
        spread(queue, new ArrayList<>());
    }

    public int unlockedBy(String node) {
        if (obtained.contains(node)) {
            return 0;
        }
        Deque<String> queue = new ArrayDeque<>(List.of(node));
        obtained.add(node);
        List<Slot> touched = new ArrayList<>();
        List<String> gained = spread(queue, touched);
        gained.forEach(obtained::remove);
        obtained.remove(node);
        for (Slot slot : touched) {
            slot.satisfied = false;
            slot.rules.forEach(rule -> rule.pending++);
        }
        return (int) gained.stream().filter(other -> !other.startsWith(BLOCK)).count();
    }

    private List<String> spread(Deque<String> queue, List<Slot> touched) {
        List<String> gained = new ArrayList<>();
        while (!queue.isEmpty()) {
            for (Slot slot : slotsByNode.getOrDefault(queue.poll(), List.of())) {
                if (slot.satisfied) {
                    continue;
                }
                slot.satisfied = true;
                touched.add(slot);
                for (Rule rule : slot.rules) {
                    if (--rule.pending == 0) {
                        for (String output : rule.outputs) {
                            if (obtain(output, queue)) {
                                gained.add(output);
                            }
                        }
                    }
                }
            }
        }
        return gained;
    }

    private boolean obtain(String node, Deque<String> queue) {
        if (forbidden.contains(node) || !obtained.add(node)) {
            return false;
        }
        queue.add(node);
        return true;
    }

    public boolean isObtained(String node) {
        return obtained.contains(node);
    }

    public List<Set<String>> missingFor(String node, Set<String> self) {
        Rule closest = null;
        for (Rule rule : rulesByOutput.getOrDefault(node, List.of())) {
            if (rule.slots.stream().anyMatch(slot -> !slot.satisfied && self.containsAll(slot.options))) {
                continue;
            }
            if (closest == null || rule.pending < closest.pending) {
                closest = rule;
            }
        }
        if (closest == null) {
            return List.of();
        }
        return closest.slots.stream().filter(slot -> !slot.satisfied).map(slot -> slot.options).toList();
    }
}
