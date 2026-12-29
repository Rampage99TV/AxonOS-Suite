package it.axonos.check.analysis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class ClashFinder {

    private static final int MIN_CHOICE_GROUPS = 3;
    private static final int LARGE_GROUP = 5;
    private static final int CHOICE_SHARE = 4;

    private final int[] parent;
    private final List<RecipeFacts> recipes;

    private ClashFinder(List<RecipeFacts> recipes) {
        this.recipes = recipes;
        this.parent = new int[recipes.size()];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = i;
        }
    }

    public static List<Finding> find(Collection<RecipeFacts> all) {
        Map<String, List<RecipeFacts>> byType = new LinkedHashMap<>();
        for (RecipeFacts recipe : all) {
            byType.computeIfAbsent(recipe.type(), key -> new ArrayList<>()).add(recipe);
        }
        List<Finding> result = new ArrayList<>();
        byType.forEach((type, recipes) -> result.addAll(new ClashFinder(recipes).findIn(type)));
        result.sort(Comparator.comparing(Finding::reason).thenComparing(Finding::subject).thenComparing(finding -> finding.details().get(0)));
        return result;
    }

    private List<Finding> findIn(String type) {
        joinIdentical();
        joinOverlapping();
        Map<Integer, List<RecipeFacts>> groups = new LinkedHashMap<>();
        for (int i = 0; i < parent.length; i++) {
            groups.computeIfAbsent(root(i), key -> new ArrayList<>()).add(recipes.get(i));
        }
        List<Finding> different = new ArrayList<>();
        List<Finding> same = new ArrayList<>();
        int involved = 0;
        for (List<RecipeFacts> group : groups.values()) {
            if (group.size() < 2) {
                continue;
            }
            if (group.stream().map(RecipeFacts::outputKey).distinct().count() == 1) {
                addSame(type, group, same);
                continue;
            }
            involved += group.size();
            different.add(Finding.clash(type, Finding.Reason.DIFFERENT_RESULT, group));
            sameWithin(type, group, same);
        }
        int largest = different.stream().mapToInt(finding -> finding.details().size()).max().orElse(0);
        boolean mainGroup = largest >= MIN_CHOICE_GROUPS && largest * 2 >= recipes.size();
        if (isChoice(mainGroup || largest >= LARGE_GROUP ? MIN_CHOICE_GROUPS : different.size(), involved)) {
            return same;
        }
        List<Finding> result = new ArrayList<>(different);
        same.stream().filter(finding -> different.stream().noneMatch(other -> other.details().containsAll(finding.details())))
            .forEach(result::add);
        return result;
    }

    private void sameWithin(String type, List<RecipeFacts> group, List<Finding> into) {
        Map<String, List<RecipeFacts>> byOutput = new LinkedHashMap<>();
        for (RecipeFacts recipe : group) {
            byOutput.computeIfAbsent(recipe.inputKey() + recipe.outputKey(), key -> new ArrayList<>()).add(recipe);
        }
        for (List<RecipeFacts> twins : byOutput.values()) {
            if (twins.size() > 1) {
                addSame(type, twins, into);
            }
        }
    }

    private static void addSame(String type, List<RecipeFacts> twins, List<Finding> into) {
        boolean weighted = twins.stream().allMatch(recipe -> recipe.shape() == RecipeFacts.Shape.OPAQUE)
            && twins.stream().map(recipe -> Finding.namespace(recipe.id())).distinct().count() == 1;
        if (!weighted) {
            into.add(Finding.clash(type, Finding.Reason.SAME_RESULT, twins));
        }
    }

    private boolean isChoice(int groups, int involved) {
        RecipeFacts.Shape shape = recipes.get(0).shape();
        return shape == RecipeFacts.Shape.CHOICE || recipes.stream().allMatch(recipe -> recipe.shape() == RecipeFacts.Shape.OPAQUE)
            && groups >= MIN_CHOICE_GROUPS && involved * CHOICE_SHARE >= recipes.size();
    }

    private void joinIdentical() {
        Map<String, Integer> first = new HashMap<>();
        for (int i = 0; i < parent.length; i++) {
            RecipeFacts recipe = recipes.get(i);
            if (recipe.inputKey().length() > 2) {
                Integer known = first.putIfAbsent(recipe.shape() + recipe.inputKey(), i);
                if (known != null) {
                    join(known, i);
                }
            }
        }
    }

    private void joinOverlapping() {
        Map<Integer, Map<String, List<Integer>>> index = new HashMap<>();
        for (int i = 0; i < parent.length; i++) {
            RecipeFacts recipe = recipes.get(i);
            if (!isPlain(recipe)) {
                continue;
            }
            List<Set<String>> filled = recipe.filledSlots();
            if (filled.isEmpty()) {
                continue;
            }
            Map<String, List<Integer>> sameSize = index.computeIfAbsent(filled.size(), key -> new HashMap<>());
            Set<Integer> candidates = new HashSet<>();
            for (String option : filled.stream().min(Comparator.comparingInt(Set::size)).orElseThrow()) {
                candidates.addAll(sameSize.getOrDefault(option, List.of()));
            }
            for (int other : candidates) {
                if (root(other) != root(i) && overlaps(recipes.get(other), recipe)) {
                    join(other, i);
                }
            }
            Set<String> options = new HashSet<>();
            filled.forEach(options::addAll);
            for (String option : options) {
                sameSize.computeIfAbsent(option, key -> new ArrayList<>()).add(i);
            }
        }
    }

    private static boolean isPlain(RecipeFacts recipe) {
        return recipe.shape() == RecipeFacts.Shape.SHAPED || recipe.shape() == RecipeFacts.Shape.SHAPELESS
            || recipe.shape() == RecipeFacts.Shape.ORDERED;
    }

    static boolean overlaps(RecipeFacts a, RecipeFacts b) {
        if (a.shape() == RecipeFacts.Shape.SHAPELESS || b.shape() == RecipeFacts.Shape.SHAPELESS) {
            List<Set<String>> left = a.filledSlots();
            List<Set<String>> right = b.filledSlots();
            return left.size() == right.size() && pairs(left, right);
        }
        if (a.width() != b.width() || a.slots().size() != b.slots().size()) {
            return false;
        }
        return aligned(a, b, false) || a.shape() == RecipeFacts.Shape.SHAPED && a.width() > 1 && aligned(a, b, true);
    }

    private static boolean aligned(RecipeFacts a, RecipeFacts b, boolean mirrored) {
        int width = a.width();
        for (int i = 0; i < a.slots().size(); i++) {
            int other = mirrored ? i / width * width + width - 1 - i % width : i;
            Set<String> left = a.slots().get(i);
            Set<String> right = b.slots().get(other);
            if (left.isEmpty() != right.isEmpty() || !left.isEmpty() && !intersects(left, right)) {
                return false;
            }
        }
        return true;
    }

    private static boolean pairs(List<Set<String>> left, List<Set<String>> right) {
        int[] match = new int[right.size()];
        java.util.Arrays.fill(match, -1);
        for (int i = 0; i < left.size(); i++) {
            if (!assign(i, left, right, match, new boolean[right.size()])) {
                return false;
            }
        }
        return true;
    }

    private static boolean assign(int slot, List<Set<String>> left, List<Set<String>> right, int[] match, boolean[] seen) {
        for (int other = 0; other < right.size(); other++) {
            if (!seen[other] && intersects(left.get(slot), right.get(other))) {
                seen[other] = true;
                if (match[other] < 0 || assign(match[other], left, right, match, seen)) {
                    match[other] = slot;
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean intersects(Set<String> a, Set<String> b) {
        Set<String> small = a.size() < b.size() ? a : b;
        Set<String> large = small == a ? b : a;
        for (String option : small) {
            if (large.contains(option)) {
                return true;
            }
        }
        return false;
    }

    private int root(int index) {
        while (parent[index] != index) {
            parent[index] = parent[parent[index]];
            index = parent[index];
        }
        return index;
    }

    private void join(int a, int b) {
        parent[root(b)] = root(a);
    }
}
