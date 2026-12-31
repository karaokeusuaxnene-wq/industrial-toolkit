package com.toolkit.industry.brewery;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;

/**
 * 酿造配方图（纯数据，服务端/客户端共用，不硬编码任何药水表）。
 *
 * 建图方式：遍历注册表里所有药水 × 3 种容器（普通/喷溅/滞留），再遍历所有
 * {@code PotionBrewing#isIngredient} 为真的物品，用 {@code hasMix}/{@code mix} 探测出边。
 * 顶点 = (容器物品, 药水)，边 = 该瓶 + 该材料 → 新瓶（第一步是瓶内药水，第二步是材料）。
 * 这样原版酿造表与其它 mod 通过标准酿造注册的配方都会自动进入图里。
 */
public final class BrewGraph {
    /** 形态：基础 / 延长（红石）/ 强化（萤石）。 */
    public enum VariantKind {
        BASE(0), LONG(1), STRONG(2);

        private final int id;

        VariantKind(int id) {
            this.id = id;
        }

        public int id() {
            return id;
        }

        public static VariantKind byId(int id) {
            return switch (id) {
                case 1 -> LONG;
                case 2 -> STRONG;
                default -> BASE;
            };
        }
    }

    /** 图顶点：(容器物品, 药水)。Potion 是注册表单例，直接用引用相等。 */
    public record State(Item container, Potion potion) {
    }

    /** 一条酿造边：from 状态的瓶子 + ingredient 材料 → to 状态。 */
    public record Step(Item ingredient, State from, State to) {
    }

    /** 某个目标候选（含形态）的完整计划：路径与材料需求（每步 1 份，与瓶数无关）。 */
    public record Plan(State target, VariantKind kind, List<Step> steps, Map<Item, Integer> requirements) {
    }

    private static final List<Item> CONTAINERS = List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION);
    private static final Map<PotionBrewing, BrewGraph> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private final State water = new State(Items.POTION, Potions.WATER.value());
    private final Map<State, List<Step>> outgoing = new HashMap<>();
    /** BFS 树：state -> 到达它的那一步；water 对应 null。 */
    private final Map<State, Step> prev = new HashMap<>();
    /** 不改变容器、只改药水效果的材料（输入区允许放入的物品）。 */
    private final Set<Item> materials = new HashSet<>();
    private List<Potion> baseTargets = List.of();
    private Set<Potion> baseTargetSet = Set.of();

    private BrewGraph() {
    }

    // ------------------------------------------------------------ 缓存入口

    public static BrewGraph get(Level level) {
        return get(level.potionBrewing());
    }

    public static BrewGraph get(PotionBrewing brewing) {
        synchronized (CACHE) {
            BrewGraph graph = CACHE.get(brewing);
            if (graph == null) {
                graph = build(brewing);
                CACHE.put(brewing, graph);
            }
            return graph;
        }
    }

    // ------------------------------------------------------------ 建图

    private static BrewGraph build(PotionBrewing brewing) {
        BrewGraph g = new BrewGraph();

        // 1) 所有能当酿造材料的物品（按注册名排序，保证 BFS 结果确定）
        List<Item> ingredients = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) {
                continue;
            }
            if (brewing.isIngredient(new ItemStack(item))) {
                ingredients.add(item);
            }
        }
        ingredients.sort(Comparator.comparing(i -> BuiltInRegistries.ITEM.getKey(i).toString()));

        // 2) 所有药水（按注册名排序）
        List<Potion> potions = new ArrayList<>();
        BuiltInRegistries.POTION.forEach(potions::add);
        potions.sort(Comparator.comparing(p -> BuiltInRegistries.POTION.getKey(p).toString()));

        // 3) 探测每一条边
        for (Item container : CONTAINERS) {
            for (Potion potion : potions) {
                State from = new State(container, potion);
                ItemStack fromStack = potionStack(container, potion);
                for (Item ingredient : ingredients) {
                    ItemStack ingredientStack = new ItemStack(ingredient);
                    if (!brewing.hasMix(fromStack, ingredientStack)) {
                        continue;
                    }
                    // 注意原版 API 参数顺序不一致：hasMix(瓶内药水, 材料) 但 mix(材料, 瓶内药水)
                    ItemStack result = brewing.mix(ingredientStack, fromStack);
                    if (result.isEmpty()) {
                        continue;
                    }
                    Potion outPotion = potionOf(result);
                    Item outContainer = result.getItem();
                    if (outPotion == null || !CONTAINERS.contains(outContainer)) {
                        continue;
                    }
                    State to = new State(outContainer, outPotion);
                    if (to.equals(from)) {
                        continue;
                    }
                    g.outgoing.computeIfAbsent(from, k -> new ArrayList<>()).add(new Step(ingredient, from, to));
                    if (outContainer == container) {
                        // 同容器转换 = 真正的"材料"（火药/龙息会换容器，不算）
                        g.materials.add(ingredient);
                    }
                }
            }
        }
        Comparator<Step> stepOrder = Comparator
                .comparing((Step s) -> BuiltInRegistries.ITEM.getKey(s.ingredient()).toString())
                .thenComparing(s -> BuiltInRegistries.POTION.getKey(s.to().potion()).toString());
        for (List<Step> list : g.outgoing.values()) {
            list.sort(stepOrder);
        }

        // 4) 从水瓶出发 BFS（邻接表已排序 → 结果确定）
        ArrayDeque<State> queue = new ArrayDeque<>();
        g.prev.put(g.water, null);
        queue.add(g.water);
        while (!queue.isEmpty()) {
            State cur = queue.poll();
            for (Step step : g.outgoing.getOrDefault(cur, List.of())) {
                if (!g.prev.containsKey(step.to())) {
                    g.prev.put(step.to(), step);
                    queue.add(step.to());
                }
            }
        }

        // 5) 目标药水族：可达、有效果、且不是红石/萤石从别的药水变出来的变体
        Set<Potion> variantPotions = new HashSet<>();
        for (List<Step> list : g.outgoing.values()) {
            for (Step step : list) {
                if (step.from().container() == Items.POTION && step.to().container() == Items.POTION
                        && (step.ingredient() == Items.REDSTONE || step.ingredient() == Items.GLOWSTONE_DUST)) {
                    variantPotions.add(step.to().potion());
                }
            }
        }
        List<Potion> bases = new ArrayList<>();
        for (Potion potion : potions) {
            State state = new State(Items.POTION, potion);
            if (!g.prev.containsKey(state) || potion.getEffects().isEmpty() || variantPotions.contains(potion)) {
                continue;
            }
            bases.add(potion);
        }
        bases.sort(Comparator.comparing(p -> BuiltInRegistries.POTION.getKey(p).toString()));
        g.baseTargets = List.copyOf(bases);
        g.baseTargetSet = Set.copyOf(bases);
        return g;
    }

    // ------------------------------------------------------------ 查询

    public State water() {
        return water;
    }

    /** 可选目标药水族（按注册名排序，只含普通药水瓶容器）。 */
    public List<Potion> baseTargets() {
        return baseTargets;
    }

    public boolean isBaseTarget(Potion potion) {
        return potion != null && baseTargetSet.contains(potion);
    }

    /** 输入区是否允许放入该物品当材料。 */
    public boolean isMaterial(Item item) {
        return materials.contains(item);
    }

    /** 从水瓶到目标状态的最短步骤链；不可达返回 null。水瓶本身返回空列表。 */
    public List<Step> pathTo(State target) {
        if (target == null || !prev.containsKey(target)) {
            return null;
        }
        LinkedList<Step> path = new LinkedList<>();
        State cur = target;
        while (true) {
            Step step = prev.get(cur);
            if (step == null) {
                break;
            }
            path.addFirst(step);
            cur = step.from();
        }
        return path;
    }

    /** 查某基础药水的延长/强化变体状态（沿红石/萤石边），没有则 null。 */
    public State findVariant(Potion base, VariantKind kind) {
        if (base == null) {
            return null;
        }
        if (kind == VariantKind.BASE) {
            return new State(Items.POTION, base);
        }
        Item ingredient = kind == VariantKind.LONG ? Items.REDSTONE : Items.GLOWSTONE_DUST;
        State from = new State(Items.POTION, base);
        for (Step step : outgoing.getOrDefault(from, List.of())) {
            if (step.ingredient() == ingredient && step.to().container() == Items.POTION) {
                return step.to();
            }
        }
        return null;
    }

    /** 目标 + 形态编号 → 实际产物药水（找不到变体时退回基础药水）。 */
    public Potion variantPotion(Potion base, VariantKind kind) {
        if (base == null || kind == VariantKind.BASE) {
            return base;
        }
        State state = findVariant(base, kind);
        return state != null ? state.potion() : base;
    }

    /**
     * 目标药水的形态候选（按优先级）：延长 → 强化 → 基础（preferStrong 时强化在前）。
     * 只保留在图中确实可达的候选。
     */
    public List<Plan> candidates(Potion target, boolean preferStrong) {
        if (target == null) {
            return List.of();
        }
        Map<State, Plan> plans = new LinkedHashMap<>();
        VariantKind[] order = preferStrong
                ? new VariantKind[] {VariantKind.STRONG, VariantKind.LONG, VariantKind.BASE}
                : new VariantKind[] {VariantKind.LONG, VariantKind.STRONG, VariantKind.BASE};
        for (VariantKind kind : order) {
            State state = kind == VariantKind.BASE ? new State(Items.POTION, target) : findVariant(target, kind);
            if (state == null || plans.containsKey(state)) {
                continue;
            }
            List<Step> steps = pathTo(state);
            if (steps == null) {
                continue;
            }
            Map<Item, Integer> requirements = new LinkedHashMap<>();
            for (Step step : steps) {
                requirements.merge(step.ingredient(), 1, Integer::sum);
            }
            plans.put(state, new Plan(state, kind, List.copyOf(steps), Collections.unmodifiableMap(requirements)));
        }
        return new ArrayList<>(plans.values());
    }

    // ------------------------------------------------------------ 物品/文本工具

    public static ItemStack potionStack(Item container, Potion potion) {
        return PotionContents.createItemStack(container, BuiltInRegistries.POTION.wrapAsHolder(potion));
    }

    public static ItemStack potionStack(Potion potion) {
        return potionStack(Items.POTION, potion);
    }

    public static ItemStack waterBottle() {
        return PotionContents.createItemStack(Items.POTION, Potions.WATER);
    }

    public static Potion potionOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) {
            return null;
        }
        return contents.potion().map(Holder::value).orElse(null);
    }

    public static boolean isWaterBottle(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(Items.POTION) && potionOf(stack) == Potions.WATER.value();
    }

    /** 药水显示名（对应原版 "夜视药水" / "Potion of Night Vision" 这类翻译）。 */
    public static Component potionName(Potion potion) {
        return potionStack(potion).getHoverName();
    }

    public static int maxDurationTicks(Potion potion) {
        int max = 0;
        if (potion != null) {
            for (MobEffectInstance effect : potion.getEffects()) {
                max = Math.max(max, effect.getDuration());
            }
        }
        return max;
    }

    /** tick → "m:ss"（8:00 = 9600 tick）。 */
    public static String formatDuration(int ticks) {
        int seconds = Math.max(0, ticks) / 20;
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
