package com.chern.qualitylite;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.event.config.ModConfigEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The single config file (config/qualitylite.toml). Values are copied into plain static fields on (re)load
 * so hot paths never touch the spec.
 */
public final class QLConfig {
    public static final int MAX_STACK = 1024;

    public enum CriteriaDetail { OFF, DEFAULT, SPOILER, ALL }
    public enum BarMode { AUTO, DARK, LIGHT }
    public enum WheelDirection { NORMAL, INVERTED }
    /** What a player has chosen for tree felling: off, on, or only while sneaking. */
    public enum ChopMode { OFF, ON, SNEAK }
    /** The "chops done / needed" message above the hotbar: AUTO shows it unless Jade is installed. */
    public enum ProgressMessage { AUTO, ALWAYS, NEVER }
    public enum ChopAlgorithm { LOGARITHMIC, LINEAR }
    public enum ToastAnimation { STANDARD, PLAYFUL, QUIRKY, OLD_LIKE }

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue BS_ENABLED;
    private static final ForgeConfigSpec.IntValue BS_BLOCKS, BS_ITEMS, BS_BOOKS, BS_POTIONS, BS_FOOD;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> BS_OVERRIDES;

    private static final ForgeConfigSpec.BooleanValue SS_ENABLED;
    private static final ForgeConfigSpec.IntValue SS_SPEED;

    private static final ForgeConfigSpec.BooleanValue BA_ENABLED, BA_FADE;
    private static final ForgeConfigSpec.IntValue BA_SCALE;
    private static final ForgeConfigSpec.ConfigValue<String> BA_ICON_DONE, BA_ICON_TODO, BA_TITLE_DONE, BA_TITLE_TODO;
    private static final ForgeConfigSpec.EnumValue<CriteriaDetail> BA_CRITERIA;

    private static final ForgeConfigSpec.BooleanValue BED_ENABLED;

    private static final ForgeConfigSpec.BooleanValue BF_ENABLED;
    private static final ForgeConfigSpec.DoubleValue BF_WATER_MIN, BF_GRASS_DIRT;
    private static final ForgeConfigSpec.IntValue BF_HAY;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> BF_WATER_PCT;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> BF_BREAK;

    private static final ForgeConfigSpec.BooleanValue CV_ENABLED;

    private static final ForgeConfigSpec.BooleanValue CF_ENABLED;
    private static final ForgeConfigSpec.DoubleValue CF_RADIUS;
    private static final ForgeConfigSpec.IntValue CF_SECONDS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> CF_BLOCKS, CF_EFFECTS;

    private static final ForgeConfigSpec.BooleanValue DW_ENABLED;
    private static final ForgeConfigSpec.BooleanValue HZ_ENABLED, WG_ENABLED;
    private static final ForgeConfigSpec.BooleanValue NS_SLOT, MA_YIELD, MA_OVERLAYS;
    private static final ForgeConfigSpec.BooleanValue CT_ENABLED, CT_WEAPONS, RN_ENABLED, RN_SPECTATOR, DC_ENABLED, DC_BLOCKS, DC_ENTITIES, CW_ENABLED, CW_YIELD, CW_INVENTORY, CW_TABLE, CW_ROTATE, CW_BALANCE, CW_CLEAR;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> CT_EXCLUDE, DC_ITEMS, MA_SKIP;
    private static final ForgeConfigSpec.BooleanValue FT_ENABLED;
    private static final ForgeConfigSpec.EnumValue<ToastAnimation> FT_ANIM;
    private static final ForgeConfigSpec.ConfigValue<String> FT_STYLE, FT_TASK, FT_GOAL, FT_CHALLENGE;
    private static final ForgeConfigSpec.DoubleValue FT_SECONDS;
    private static final ForgeConfigSpec.IntValue FT_VOLUME;
    private static final ForgeConfigSpec.BooleanValue IM_ENABLED, IM_CONT, IM_OTHER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> IM_BLOCK;
    private static final ForgeConfigSpec.BooleanValue AE_KEEP, AE_NOGROW, AE_FREE, AE_TAG;
    private static final ForgeConfigSpec.IntValue AE_RENAME;
    private static final ForgeConfigSpec.BooleanValue EM_KEEP, EM_HOVER, EM_REROLL, EM_BOOK, EM_ALL;
    private static final ForgeConfigSpec.IntValue EM_LEVELS, EM_LAPIS;
    private static final ForgeConfigSpec.BooleanValue ZU_LAVA, ZU_NOVIL, ZU_NOBABYVIL, ZU_INSOMNIA, ZU_NOSKIP, ZU_SMOOTH, ZU_EXP;
    private static final ForgeConfigSpec.EnumValue<BabyZombies> ZU_BABY;
    private static final ForgeConfigSpec.IntValue ZU_SPEED;
    private static final ForgeConfigSpec.DoubleValue ZU_DAY, ZU_NIGHT, ZU_PLANTS;
    private static final ForgeConfigSpec.BooleanValue CHAT_ANIM;
    private static final ForgeConfigSpec.BooleanValue OB_ENABLED, OB_ARMOR_ON;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> OB_HEALTH, OB_ABS, OB_ARM;
    private static final ForgeConfigSpec.BooleanValue HK_ENABLED;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> HK_KEYS, HK_CATS;
    private static final ForgeConfigSpec.BooleanValue EI_ENABLED, EI_NAME, EI_MOD, EI_ID;
    private static final ForgeConfigSpec.IntValue EI_WIDTH;
    private static final ForgeConfigSpec.BooleanValue MA_ENABLED, MA_CONTAINERS, BZ_ENABLED, MB_ENABLED;
    private static final ForgeConfigSpec.IntValue MA_SPEED, MA_OFFSET, BZ_SCALE, MB_RADIUS;
    private static final ForgeConfigSpec.IntValue HZ_SCALE, WG_STRENGTH;
    private static final ForgeConfigSpec.EnumValue<BarMode> DW_MODE;

    private static final ForgeConfigSpec.BooleanValue RH_ENABLED, ABP_ENABLED, SC_ENABLED, CA_ENABLED, TB_ENABLED, SIT_ENABLED, LIE_ENABLED, CLIMB_ENABLED;
    private static final ForgeConfigSpec.IntValue CA_BLINKS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> TB_TYPES;

    private static final ForgeConfigSpec.BooleanValue HB_ENABLED;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> HB_BOARD, HB_STAY;

    private static final ForgeConfigSpec.BooleanValue TC_ENABLED, TC_NEED_LEAVES, TC_BREAK_LEAVES, TC_CREATIVE, TC_NEED_AXE,
            TC_JADE_LEFT, TC_JADE_PROGRESS, TC_DROP_AT_HIT;
    private static final ForgeConfigSpec.EnumValue<ProgressMessage> TC_PROGRESS;
    private static final ForgeConfigSpec.EnumValue<ChopMode> TC_MODE;
    private static final ForgeConfigSpec.EnumValue<ChopAlgorithm> TC_ALGO;
    private static final ForgeConfigSpec.IntValue TC_MAX_LOGS, TC_MAX_LEAVES, TC_LEAF_DIST;
    private static final ForgeConfigSpec.DoubleValue TC_LOG_A, TC_LIN_PER, TC_LIN_BASE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> TC_LOGS, TC_LOG_EXC, TC_LEAVES;

    private static final ForgeConfigSpec.BooleanValue WP_HOURS, PING_ENABLED, PING_BARS, IH_ENABLED, AE_ENABLED;
    private static final ForgeConfigSpec.BooleanValue WP_ENABLED, CH_ENABLED, UB_ENABLED, UB_WART, UB_CHORUS, RT_ENABLED,
            HS_ENABLED, AF_ENABLED, AF_PROVOKE, AF_BAIT;
    private static final ForgeConfigSpec.IntValue UB_HEIGHT, HS_LIGHT_RADIUS, HS_LIGHT_LEVEL, HS_STUN, AF_MEMORY,
            AF_BAIT_RADIUS, AF_BAIT_COOLDOWN;
    private static final ForgeConfigSpec.DoubleValue HS_SPEED, HS_FAIL, HS_EXPLODE, AF_BAIT_AMOUNT;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> UB_PLANTS, RT_ITEMS, HS_IMMUNE, HS_REVENGE;
    private static final ForgeConfigSpec.BooleanValue HS_REVENGE_SOUND;

    private static final ForgeConfigSpec.BooleanValue SV_ENABLED, MS_ENABLED, MS_QUARK, MS_LEVEL, NP_ENABLED, FS_ENABLED, FS_EFFECTS, RB_ENABLED, RB_BIRTHS,
            RB_CAMPFIRE, RB_FAST, BX_ENABLED, BX_EGGS, BX_DEATH, BX_GRAVITY, BI_ENABLED;
    private static final ForgeConfigSpec.IntValue RB_MAX, RB_EXTRA, RB_BIRTH_SECONDS, RB_FAST_PCT;
    private static final ForgeConfigSpec.DoubleValue RB_SCALE;

    private static final ForgeConfigSpec.BooleanValue MT_ENABLED, MT_RMB, MT_LMB_ITEM, MT_LMB_SHIFT, MT_WHEEL;
    private static final ForgeConfigSpec.EnumValue<WheelDirection> MT_WHEEL_DIR;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Bigger stacks. Must be identical on the server and on every client (same file, same values).")
                .push("bigger_stacks");
        BS_ENABLED = b.comment("Master switch for this feature (off by default).").define("enabled", false);
        BS_BLOCKS = b.comment("Stack size of block items (vanilla stack size above 1 only).")
                .defineInRange("blocks", 128, 1, MAX_STACK);
        BS_ITEMS = b.comment("Stack size of all other items (vanilla stack size above 1 only).")
                .defineInRange("items", 128, 1, MAX_STACK);
        BS_BOOKS = b.comment("Stack size of book, enchanted book, writable book and written book.")
                .defineInRange("books", 64, 1, MAX_STACK);
        BS_POTIONS = b.comment("Stack size of drinkable, splash and lingering potions.")
                .defineInRange("potions", 16, 1, MAX_STACK);
        BS_FOOD = b.comment("Stack size of food (vanilla stack size above 1 only).")
                .defineInRange("food", 128, 1, MAX_STACK);
        BS_OVERRIDES = b.comment(
                "Per-item overrides, first matching line wins, they beat the categories above and also apply to",
                "items that do not stack in vanilla. Format: \"<what>=<size>\" where <what> is",
                "  an item id        \"minecraft:ender_pearl=16\"",
                "  an item tag       \"#forge:ores=256\"",
                "  a whole mod       \"somemod:*=64\"",
                "Example: [\"world_liquor:wine=16\", \"minecraft:ender_pearl=16\"]")
                .defineListAllowEmpty("overrides", List.of(), o -> o instanceof String);
        b.pop();

        b.comment("Smooth item movement animation in inventories (client only).").push("smooth_swapping");
        SS_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        SS_SPEED = b.comment("Animation speed in percent: 100 = a third of a second, 500 = a fifteenth of a second.")
                .defineInRange("speed_percent", 500, 10, 500);
        b.pop();

        b.comment("Full-screen advancements window (client only).").push("better_advancements");
        BA_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        BA_SCALE = b.comment("How much of the screen the window fills, in percent.")
                .defineInRange("ui_scaling", 100, 50, 100);
        BA_FADE = b.comment("Darken the background when hovering over an advancement (vanilla behaviour).")
                .define("fade_on_hover", true);
        BA_ICON_TODO = b.comment("Tint of the frame of an advancement you have not obtained (#RRGGBB).")
                .define("icon_color_uncompleted", "#FFFFFF");
        BA_ICON_DONE = b.comment("Tint of the frame of an obtained advancement (#RRGGBB).")
                .define("icon_color_completed", "#FFFFFF");
        BA_TITLE_TODO = b.comment("Colour of the title of an unobtained advancement in its tooltip (#RRGGBB).")
                .define("title_color_uncompleted", "#FFFFFF");
        BA_TITLE_DONE = b.comment("Colour of the title of an obtained advancement in its tooltip (#RRGGBB).")
                .define("title_color_completed", "#FFFFFF");
        BA_CRITERIA = b.comment(
                "Criteria list in the tooltip of advancements with several criteria:",
                "OFF = vanilla, DEFAULT = only the obtained ones, SPOILER = only the missing ones, ALL = both.")
                .defineEnum("criteria_detail", CriteriaDetail.DEFAULT);
        b.pop();

        b.comment("Beds do not explode in the Nether and the End: you just get the \"can't sleep\" message.")
                .push("beds_dont_explode");
        BED_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("Fall damage and falling mechanics.").push("break_my_fall");
        BF_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        BF_WATER_MIN = b.comment("Minimum fall distance to take damage when landing in water (a 1 block jump is about 2.1).")
                .defineInRange("water_min_distance", 2.2, 0.0, 256.0);
        BF_WATER_PCT = b.comment(
                "Share of the fall damage taken in water, by water depth, in percent: 100 = full damage, 0 = none.",
                "Entries are 1, 2, 3, ... blocks deep, the last one also applies to anything deeper.",
                "Vanilla is [0]: water always cancels fall damage.")
                .defineList("water_damage_percent", List.of(100, 50, 0, 0, 0), o -> o instanceof Integer i && i >= 0 && i <= 100);
        BF_HAY = b.comment("Share of the fall damage taken on hay bales, in percent (vanilla 20).")
                .defineInRange("hay_bale_damage_percent", 20, 0, 100);
        BF_GRASS_DIRT = b.comment("Fall distance at which a grass block turns into dirt when landed on; -1 = never.")
                .defineInRange("grass_to_dirt_distance", 2.9, -1.0, 256.0);
        BF_BREAK = b.comment(
                "Blocks that break when an entity lands on them (or in them, for plants and snow).",
                "Format: \"<what>=<min fall distance>\" or \"<what>=<min fall distance>,nodrop\", <what> is a block id,",
                "a block tag (\"#minecraft:leaves\") or a whole mod (\"somemod:*\"). First matching line wins.",
                "Add \"#minecraft:leaves=2.2,nodrop\" to make leaves break as well.")
                .defineListAllowEmpty("break_on_fall", List.of(
                        "minecraft:ice=2.2",
                        "#forge:glass=2.2",
                        "#forge:glass_panes=2.2",
                        "minecraft:snow=2.2,nodrop",
                        "minecraft:grass=2.2",
                        "minecraft:fern=2.2",
                        "minecraft:tall_grass=2.9",
                        "minecraft:large_fern=2.9",
                        "#minecraft:small_flowers=2.2",
                        "#minecraft:tall_flowers=2.2",
                        "minecraft:melon=2.2",
                        "minecraft:suspicious_sand=2.2",
                        "minecraft:suspicious_gravel=2.2"), o -> o instanceof String);
        b.pop();

        b.comment("Hides the particles of your own potion effects while you are in first person (client only).")
                .push("clean_view");
        CV_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("Lit campfires (and any other blocks you list) heal and buff players standing nearby.")
                .push("comfortable_campfires");
        CF_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        CF_RADIUS = b.comment("Radius in blocks around the block in which players get the effects.")
                .defineInRange("radius", 6.0, 0.5, 32.0);
        CF_BLOCKS = b.comment(
                "Blocks that give the effects. A block id, a block tag (\"#minecraft:campfires\") or a whole mod",
                "(\"somemod:*\"). Blocks with a \"lit\" property only work while lit, any other block always works.",
                "Example: [\"#minecraft:campfires\", \"somemod:big_campfire\", \"minecraft:fire\"]")
                .defineListAllowEmpty("blocks", List.of("#minecraft:campfires"), o -> o instanceof String);
        CF_EFFECTS = b.comment(
                "Effects given to players in range. Format: \"<effect id>=<level>\", level 1 = I, 2 = II, and so on",
                "(the level can be left out). Effects of other mods work too.",
                "Example: [\"minecraft:regeneration=1\", \"minecraft:resistance=1\", \"somemod:comfort=2\"]")
                .defineListAllowEmpty("effects", List.of("minecraft:regeneration=1"), o -> o instanceof String);
        CF_SECONDS = b.comment("How long the effects last after the last refresh, in seconds.")
                .defineInRange("effect_duration_seconds", 5, 1, 600);
        b.pop();

        b.comment("No light square over the slot under the pointer in inventories: the item grows there instead (client only).").push("no_slot_highlight");
        NS_SLOT = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("The item under the mouse pointer in inventories grows a little (client only).").push("item_hover_zoom");
        HZ_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        HZ_SCALE = b.comment("Size of the item under the pointer in percent.").defineInRange("scale_percent", 125, 100, 200);
        b.pop();

        b.comment("The item carried on the mouse pointer sways when you move it quickly (client only).").push("item_wiggle");
        WG_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        WG_STRENGTH = b.comment("How much it sways, in percent.").defineInRange("strength_percent", 100, 10, 300);
        b.pop();

        b.comment("Buttons slide in one after another from below and fade in when a screen opens; the window of a container slides up (client only).").push("menu_animation");
        MA_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        MA_SPEED = b.comment("Speed in percent: 100 = a button takes 0.2 s (45 ms between buttons), 200 = twice as fast.").defineInRange("speed_percent", 200, 10, 1000);
        MA_OFFSET = b.comment("How far below its place a button starts, in pixels.").defineInRange("offset_pixels", 15, 0, 100);
        MA_YIELD = b.comment("Stay off when EaseGUI is installed (it does the same, and the two together look jerky).").define("disable_with_easegui", true);
        MA_OVERLAYS = b.comment("What other mods draw over a container (the item list and search of EMI) slides up with the window.",
                "Off: it stays in place.").define("overlays", false);
        MA_SKIP = b.comment("Screens that do not slide up: the beginnings of their class names (the screens of Curios and Cosmetic Armor Reworked).")
                .defineListAllowEmpty("skip_screens", List.of("top.theillusivec4.curios.", "lain.mods.cos."), o -> o instanceof String);
        MA_CONTAINERS = b.comment("The window of inventories and chests slides up as well.").define("containers", true);
        b.pop();

        b.comment("A button under the pointer grows a little (client only).").push("button_hover_zoom");
        BZ_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        BZ_SCALE = b.comment("Size of the button under the pointer in percent.").defineInRange("scale_percent", 106, 100, 130);
        b.pop();

        b.comment("Blur behind screens drawn over a world, as in newer versions of the game (client only).").push("menu_blur");
        MB_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        MB_RADIUS = b.comment("Blur radius in pixels (0 = no blur).").defineInRange("radius", 5, 0, 20);
        b.pop();

        b.comment("A swing of a weapon goes through blocks without collision (tall grass, flowers...) and hits the mob behind them (client only).").push("cut_through");
        CT_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        CT_WEAPONS = b.comment("Only while holding something that deals damage (a sword, an axe...); off: with anything in hand.").define("weapons_only", true);
        CT_EXCLUDE = b.comment("Blocks that are never cut through (id, #tag or mod:*): things you press or turn.")
                .defineListAllowEmpty("excluded_blocks", List.of("#minecraft:buttons", "minecraft:lever", "#minecraft:pressure_plates", "#minecraft:signs"), o -> o instanceof String);
        b.pop();

        b.comment("Name tags are not drawn through blocks (client only).").push("realistic_nametag");
        RN_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        RN_SPECTATOR = b.comment("Also in spectator mode (off: name tags are drawn as usual there).").define("in_spectator", false);
        b.pop();

        b.comment("The crosshair is only there while you hold something you aim with, or look at a block or a mob (client only).",
                "A key in the controls menu (\"Toggle dynamic crosshair\") switches this off for the rest of the game.").push("dynamic_crosshair");
        DC_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        DC_ITEMS = b.comment("Items that keep the crosshair on (id, #tag or mod:*).")
                .defineListAllowEmpty("aiming_items", List.of("minecraft:bow", "minecraft:crossbow", "minecraft:trident", "minecraft:snowball", "minecraft:egg",
                        "minecraft:ender_pearl", "minecraft:fishing_rod", "minecraft:splash_potion", "minecraft:lingering_potion", "minecraft:wind_charge"), o -> o instanceof String);
        DC_BLOCKS = b.comment("Show the crosshair while looking at a block.").define("show_on_blocks", true);
        DC_ENTITIES = b.comment("Show the crosshair while looking at a mob or any other entity.").define("show_on_entities", true);
        b.pop();

        b.comment("Three small buttons next to the crafting grid of the inventory and of the crafting table (client only).").push("crafting_tweaks");
        CW_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        CW_YIELD = b.comment("Stay off when the Crafting Tweaks mod is installed (two sets of buttons would be drawn over each other).").define("disable_with_crafting_tweaks", true);
        CW_INVENTORY = b.comment("The buttons next to the 2x2 crafting grid of the inventory (off by default: they are of little use there and may cover the buttons of other mods).").define("in_inventory", false);
        CW_TABLE = b.comment("The buttons next to the 3x3 grid of the crafting table.").define("in_crafting_table", true);
        CW_ROTATE = b.comment("The button that turns the items of the grid one step around.").define("rotate", true);
        CW_BALANCE = b.comment("The button that spreads the items of a kind evenly over the slots that hold them.").define("balance", true);
        CW_CLEAR = b.comment("The button that puts the items of the grid back into the inventory.").define("clear", true);
        b.pop();

        b.comment("Advancement toasts with their own look and four animations (idea of Fancy Toasts, client only).",
                "The picture of a toast is textures/gui/toast/<style>.png (256x256): a resource pack can replace it or add a style.").push("fancy_toasts");
        FT_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        FT_ANIM = b.comment("STANDARD: the toast of the original comes together piece by piece. PLAYFUL: bouncy, overshoots. QUIRKY: a bounce and a tilt.",
                "OLD_LIKE: a plain slide from above. All of them come out at the top centre of the screen.").defineEnum("animation", ToastAnimation.STANDARD);
        FT_STYLE = b.comment("The picture: default, og, modern, nature, neon, steamy, terracraft or landspaper (or one of a resource pack).").define("style", "default");
        FT_SECONDS = b.comment("How long a toast stays, in seconds (multiplied by the notification time of the video settings).").defineInRange("display_seconds", 5.0, 1.0, 60.0);
        FT_VOLUME = b.comment("Volume of the toast sounds, in percent.").defineInRange("sound_volume", 100, 0, 100);
        FT_TASK = b.comment("Sound of a task toast (a sound event id, empty = none).").define("task_sound", "");
        FT_GOAL = b.comment("Sound of a goal toast.").define("goal_sound", "");
        FT_CHALLENGE = b.comment("Sound of a challenge toast.").define("challenge_sound", "minecraft:ui.toast.challenge_complete");
        b.pop();

        b.comment("The description of an effect in a tooltip when the pointer is over its icon in the inventory (idea of Effect Insights, client only).",
                "Descriptions are read from the language files: \"<effect key>.desc\", \"<effect key>.description\" or \"description.<effect key>\".").push("effect_insights");
        EI_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        EI_NAME = b.comment("The name and the time left at the top (always there when the effect widgets are small).").define("name_and_duration", true);
        EI_MOD = b.comment("The name of the mod the effect comes from.").define("mod_name", false);
        EI_ID = b.comment("The id of the effect.").define("effect_id", false);
        EI_WIDTH = b.comment("The width at which the description is wrapped, in pixels.").defineInRange("width", 180, 100, 400);
        b.pop();

        b.comment("Hide keys of the game and of other mods (idea of Hide Key Binding, client only): a hidden key is not in the controls list, does not react,",
                "and keeps the key it was bound to. Easier to set on the controls screen (the button at the top right) or with the config button of the mod list.").push("hide_key_binding");
        HK_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        HK_KEYS = b.comment("Names of the keys that are hidden (as on the controls screen list, such as key.sprint or key.create.toolbox).")
                .defineListAllowEmpty("hidden_keys", List.of(), o -> o instanceof String);
        HK_CATS = b.comment("Categories that are hidden with all their keys (such as key.categories.creative).")
                .defineListAllowEmpty("hidden_categories", List.of(), o -> o instanceof String);
        b.pop();

        b.comment("Walk, run, jump and sneak with a screen open (idea of InvMove, client only). Nothing moves while you type into a text field,",
                "the search of EMI and REI included.").push("inv_move");
        IM_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        IM_CONT = b.comment("Inventories, chests, crafting tables and the like.").define("containers", true);
        IM_OTHER = b.comment("Other screens (not the pause menu, which stops the game).").define("other_screens", false);
        IM_BLOCK = b.comment("Screens where you cannot move: the id of the menu of a container (minecraft:anvil) or the beginning of the class name of a screen",
                "(net.minecraft.client.gui.screens.inventory.EnchantmentScreen). The player inventory is minecraft:inventory.")
                .defineListAllowEmpty("blocked_screens", List.of(), o -> o instanceof String);
        b.pop();

        b.comment("Easy Anvils (idea of the mod of the same name, written anew): items stay in the anvil and lie on it, repairs cost the same every time,",
                "renaming is cheap, name tags are renamed with Shift + right click.").push("easy_anvils");
        AE_KEEP = b.comment("Items left in the anvil stay in it (and lie on top of it) when you close the screen, instead of being thrown out.").define("keep_items", true);
        AE_NOGROW = b.comment("Repairing and combining no longer makes the next repair more expensive (the prior work penalty stops growing).").define("no_cost_growth", true);
        AE_FREE = b.comment("A repair that adds no enchantments costs no experience.").define("free_repairs", false);
        AE_RENAME = b.comment("Fixed price of renaming an item in levels: 0 is free, -1 is the vanilla price (it depends on the prior work penalty).",
                "A rename never makes later enchanting more expensive.").defineInRange("rename_cost", 1, -1, 39);
        AE_TAG = b.comment("Shift + right click with a name tag in the hand opens a window to rename it, no anvil needed (the mod must be on the server too).")
                .define("name_tag_shift_click", true);
        b.pop();

        b.comment("Easy Magic (idea of the mod of the same name, written anew): the enchanting table keeps its items and a button rerolls the offers.").push("easy_magic");
        EM_KEEP = b.comment("The item and the lapis lazuli stay in the enchanting table when you close it, instead of being thrown out.").define("keep_items", true);
        EM_HOVER = b.comment("They float above the table (client only).").define("hover_items", true);
        EM_REROLL = b.comment("A button in the enchanting screen, in place of the book, rerolls the offered enchantments.").define("reroll", true);
        EM_BOOK = b.comment("Keep the vanilla book in the screen: the button is not drawn, a click on the book area rerolls (client only).").define("keep_book", false);
        EM_LEVELS = b.comment("Levels a reroll costs (0 is free).").defineInRange("reroll_level_cost", 1, 0, 30);
        EM_LAPIS = b.comment("Lapis lazuli a reroll costs (0 is free).").defineInRange("reroll_lapis_cost", 0, 0, 64);
        EM_ALL = b.comment("The tooltip of an offer lists every enchantment of it, not only the one clue. The server decides: on a server this works only if",
                "the config of the server has it on, a client cannot turn it on by itself.").define("show_all_enchantments", false);
        b.pop();

        b.comment("Overflowing Bars (idea of the mod of the same name, written anew): health and armor are one row of ten icons, the rest is drawn over it in the next colour (client only).").push("overflowing_bars");
        OB_ENABLED = b.comment("Master switch: the health bar (and absorption in a row of its own) is replaced.").define("enabled", true);
        OB_ARMOR_ON = b.comment("The armor bar is replaced as well.").define("armor", true);
        OB_HEALTH = b.comment("Colours of the layers of health, 20 points each (#RRGGBB); after the last one they repeat.")
                .defineListAllowEmpty("health_colors", List.of("#FF3030", "#FF9A1F", "#F2E22A", "#4FD14F", "#2EC8D8", "#4A6BFF", "#A64AFF", "#FF5FC8"), o -> o instanceof String);
        OB_ABS = b.comment("Colours of the layers of absorption.")
                .defineListAllowEmpty("absorption_colors", List.of("#FFC21A", "#FFF06B", "#FFFFFF"), o -> o instanceof String);
        OB_ARM = b.comment("Colours of the layers of armor.")
                .defineListAllowEmpty("armor_colors", List.of("#FFFFFF", "#7FD6FF", "#6CF28A", "#F2E22A", "#FF9A1F", "#FF4B4B", "#C66BFF"), o -> o instanceof String);
        b.pop();

        b.comment("Cauldrons are not filled with lava from pointed dripstone (idea of No Lava Dripping).").push("no_lava_dripping");
        ZU_LAVA = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("Zombies, sleeping, the length of the day and growth of plants (every option is off by default = like in vanilla).").push("zombie_update");
        ZU_BABY = b.comment("ALLOW = like in vanilla, NONE = no baby zombies at all (idea of No Baby Zombies),",
                "RUNNERS = a baby zombie is replaced with an adult one that runs as fast as a baby (no chicken jockeys then).")
                .defineEnum("baby_zombies", BabyZombies.ALLOW);
        ZU_NOVIL = b.comment("Zombie villagers do not spawn (they still appear when a zombie kills a villager).").define("no_zombie_villagers", false);
        ZU_NOBABYVIL = b.comment("Baby zombie villagers do not spawn (adults are born instead).").define("no_baby_zombie_villagers", false);
        ZU_INSOMNIA = b.comment("Phantoms do not spawn: the game rule doInsomnia is kept off.").define("no_phantoms", false);
        ZU_NOSKIP = b.comment("A bed cannot be used to skip the night: the player cannot fall asleep, but the spawn point is set.").define("no_night_skip", false);
        ZU_SMOOTH = b.comment("Smooth sleep: the night is not skipped at once, every sleeping player makes it pass faster instead.").define("smooth_sleep", false);
        ZU_SPEED = b.comment("Smooth sleep: how many extra ticks of time pass every tick for each sleeping player.").defineInRange("smooth_sleep_speed", 10, 1, 200);
        ZU_DAY = b.comment("Length of the day compared to vanilla (2.0 = twice as long, 0.5 = twice as short).").defineInRange("day_length", 1.0, 0.1, 20.0);
        ZU_NIGHT = b.comment("Length of the night compared to vanilla.").defineInRange("night_length", 1.0, 0.1, 20.0);
        ZU_PLANTS = b.comment("Growth speed of crops, saplings, sugar cane, cactus, bamboo, kelp, nether wart and the like (1.0 = vanilla, 2.0 = twice as fast, 0.5 = twice as slow).")
                .defineInRange("plant_growth_speed", 1.0, 0.05, 20.0);
        b.pop();

        b.comment("The warning about experimental settings is not shown when a world is created (idea of Yeetus Experimentus, client only).").push("no_experimental_warning");
        ZU_EXP = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("Dark title bar of the game window on Windows (client only).").push("dark_window_bar");
        DW_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        DW_MODE = b.comment("AUTO = follow the Windows app theme, DARK = always dark, LIGHT = always light.")
                .defineEnum("mode", BarMode.AUTO);
        b.pop();

        b.comment("Hides the outline around the block you are looking at (client only).",
                "A key in the controls menu (\"Toggle block outline\", not bound by default) brings it back.")
                .push("remove_mouseover_highlight");
        RH_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("Hold the use key and look at a new block: it is placed right away, however fast you move",
                "(client only). Off at the start of every game: switch it on with the key in the controls menu",
                "(\"Toggle accurate block placement\", no key assigned by default).",
                "Some servers treat this as cheating, check the rules before using it there.")
                .push("accurate_block_placement");
        ABP_ENABLED = b.comment("Makes the feature and its key available (the placement itself starts switched off).").define("enabled", true);
        b.pop();

        b.comment("Monsters and boats. Entries in the lists are an entity id, an entity tag (\"#minecraft:skeletons\")",
                "or a whole mod (\"somemod:*\").").push("harder_monster_boats");
        HB_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        HB_BOARD = b.comment("Monsters that are still allowed to climb into a boat. Every other monster simply cannot get in.")
                .defineListAllowEmpty("monsters_may_board", List.of("minecraft:zombie_villager", "minecraft:vex"),
                        o -> o instanceof String);
        HB_STAY = b.comment("Mobs that stay in a boat when hurt. Every other mob (except players) jumps out of the boat when damaged.")
                .defineListAllowEmpty("stay_in_boat_when_hurt", List.of("minecraft:zombie_villager"), o -> o instanceof String);
        b.pop();

        b.comment("Tree felling: breaking a log chops it, and after enough chops the whole tree falls (leaves decay).",
                "Every player picks a mode with a key in the controls menu: off / on / only while sneaking.")
                .push("tree_chop");
        TC_ENABLED = b.comment("Master switch for this feature (server side).").define("enabled", true);
        TC_MODE = b.comment("Mode a player has until they change it with the key: OFF, ON or SNEAK (felling only while sneaking).")
                .defineEnum("default_mode", ChopMode.ON);
        TC_LOGS = b.comment("Blocks that count as tree trunks. A block id, a block tag (\"#minecraft:logs\") or a whole mod (\"somemod:*\").")
                .defineListAllowEmpty("logs", List.of("#minecraft:logs", "minecraft:mushroom_stem"), o -> o instanceof String);
        TC_LOG_EXC = b.comment("Blocks that are never felled, even if the list above matches them. Same format.")
                .defineListAllowEmpty("log_exceptions", List.of(), o -> o instanceof String);
        TC_LEAVES = b.comment("Blocks that count as leaves (they are what makes a pile of logs a tree). Same format.")
                .defineListAllowEmpty("leaves", List.of("#minecraft:leaves", "minecraft:nether_wart_block",
                        "minecraft:warped_wart_block", "minecraft:shroomlight", "minecraft:red_mushroom_block",
                        "minecraft:brown_mushroom_block"), o -> o instanceof String);
        TC_NEED_LEAVES = b.comment("Only felled when the logs touch leaves that are not player-placed (keeps log houses safe).")
                .define("trees_must_have_leaves", true);
        TC_MAX_LOGS = b.comment("Largest number of connected log blocks that count as one tree.")
                .defineInRange("max_tree_blocks", 1024, 1, 8096);
        TC_BREAK_LEAVES = b.comment("Leaves of a felled tree decay (those held by another tree stay).")
                .define("break_leaves", true);
        TC_LEAF_DIST = b.comment("How far from the logs, in blocks, leaves are looked for after a tree falls.")
                .defineInRange("max_leaf_distance", 7, 0, 16);
        TC_MAX_LEAVES = b.comment("Largest number of leaf blocks handled per felled tree.")
                .defineInRange("max_leaves_blocks", 1024, 1, 8096);
        TC_ALGO = b.comment("How many chops a tree needs. LOGARITHMIC: big trees need more chops, but fewer per block",
                "(about 1 chop for 1 log, 4 for 5 logs, 7 for 10, 25 for 100). LINEAR: base_chops + chops_per_block * logs.")
                .defineEnum("chops_algorithm", ChopAlgorithm.LOGARITHMIC);
        TC_LOG_A = b.comment("LOGARITHMIC only: higher values need more chops for big trees.")
                .defineInRange("logarithmic_scale", 10.0, 0.1, 10000.0);
        TC_LIN_PER = b.comment("LINEAR only: chops needed per log block.").defineInRange("linear_chops_per_block", 1.0, 0.0, 7.0);
        TC_LIN_BASE = b.comment("LINEAR only: chops needed whatever the size of the tree.")
                .defineInRange("linear_base_chops", 0.0, -10000.0, 10000.0);
        TC_CREATIVE = b.comment("Chop (instead of break at once) in creative mode too.").define("chop_in_creative", false);
        TC_NEED_AXE = b.comment("Only chop with an axe in hand (without one logs break normally).")
                .define("require_axe", false);
        TC_PROGRESS = b.comment("The message \"Chops: done / needed\" above the hotbar after each chop (client side).",
                "AUTO: shown, unless Jade is installed (its tooltip shows the same). ALWAYS or NEVER.")
                .defineEnum("progress_message", ProgressMessage.AUTO);
        TC_JADE_PROGRESS = b.comment("Jade tooltip of a log: the line \"Chops: done / needed\".")
                .define("jade_show_progress", true);
        TC_JADE_LEFT = b.comment("Jade tooltip of a log: the line \"Chops left: N\" (with both on, one line: \"Chops left: N (done / needed)\").")
                .define("jade_show_chops_left", false);
        TC_DROP_AT_HIT = b.comment("When a tree falls, everything it drops (logs, sticks, saplings, apples) lands in the block that was",
                "chopped last instead of being scattered around the tree.").define("drop_at_hit_block", true);
        b.pop();

        b.comment("Multiplayer server list (client only): modded servers are never shown as \"Incompatible FML modded",
                "server\". Only the label changes, a server that really cannot be joined still refuses you.")
                .push("my_server_is_compatible");
        SC_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("The advancement in the chat message \"X has made the advancement [Name]\" can be clicked (client only):",
                "the advancements screen opens on its tab, scrolled to it, and it blinks.").push("clickable_advancements");
        CA_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        CA_BLINKS = b.comment("How many times the advancement blinks (done / not done). 0 = no blinking.")
                .defineInRange("blinks", 3, 0, 10);
        b.pop();

        b.comment("Anything worn on the legs protects from sweet berry bushes (server side).").push("thorny_bush_protection");
        TB_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        TB_TYPES = b.comment("Damage types that the leg armor blocks. Another mod's thorny plant can be added here.")
                .defineListAllowEmpty("damage_types", List.of("minecraft:sweet_berry_bush"), o -> o instanceof String);
        b.pop();

        b.comment("Sit down anywhere with a key (default Z). Sitting uses an invisible seat under the player; sneak or",
                "the same key stands up. While this is off the key is hidden from the controls list.").push("sitting");
        SIT_ENABLED = b.comment("Master switch for this feature (both sides).").define("enabled", true);
        b.pop();

        b.comment("Lie down (crawl) anywhere with a key (default X): the crawling pose on level ground, slow and low.",
                "The same key gets up. While this is off the key is hidden from the controls list.").push("lying");
        LIE_ENABLED = b.comment("Master switch for this feature (both sides).").define("enabled", true);
        b.pop();

        b.comment("Hanging on a ledge (idea of Ledge Climb): in the air in front of an edge hold the key (the left mouse button by default),",
                "A and D move along the edge, jump pulls you up, letting go of the key drops you. While this is off the key is hidden.").push("ledge_climb");
        CLIMB_ENABLED = b.comment("Master switch for this feature (both sides).").define("enabled", true);
        b.pop();

        b.comment("Shows how long you have played each world in the world selection screen (client only).").push("world_play_time");
        WP_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        WP_HOURS = b.comment("Show the time in hours only (\"52.3 h\") instead of days and hours (\"2 d 4 h\").",
                "Clicking the time in the world list switches it too.").define("hours_only", false);
        b.pop();

        b.comment("The ping of every player as a number in the player list (idea of Better Ping Display, client only).").push("better_ping");
        PING_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        PING_BARS = b.comment("Keep the vanilla signal bars next to the number.").define("show_bars", true);
        b.pop();

        b.comment("Items you have just received are marked until you point at them (idea of Item Highlighter, client only).")
                .push("item_highlighter");
        IH_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("Food can be eaten even with a full hunger bar (idea of Always Eat). Both sides need it.").push("always_eat");
        AE_ENABLED = b.comment("Master switch for this feature.").define("enabled", false);
        b.pop();

        b.comment("A new chat message pushes the chat up smoothly, the input line slides in when the chat opens (client only).").push("chat_animation");
        CHAT_ANIM = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("A small player head in front of chat messages (client only). The player is found by the name at the start",
                "of the message, it works with the usual \"<name> text\" format and with most server formats.").push("chat_heads");
        CH_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("Bone meal works on plants it normally ignores (server side).").push("universal_bone_meal");
        UB_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        UB_PLANTS = b.comment("Plants that grow one block taller with each bone meal (up to max_stack_height). Block ids.")
                .defineListAllowEmpty("stacking_plants", List.of("minecraft:cactus", "minecraft:sugar_cane"), o -> o instanceof String);
        UB_HEIGHT = b.comment("How tall such a plant may get with bone meal.").defineInRange("max_stack_height", 3, 2, 16);
        UB_WART = b.comment("Nether wart ages a step with each bone meal.").define("nether_wart", true);
        UB_CHORUS = b.comment("Chorus flowers grow and branch with bone meal (chorus plants pass it on to the flower).").define("chorus", true);
        b.pop();

        b.comment("A raider that dies during a raid (an evoker) does not drop a totem of undying (server side).")
                .push("no_raid_totems");
        RT_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        RT_ITEMS = b.comment("Items that raiders from a raid do not drop.")
                .defineListAllowEmpty("items", List.of("minecraft:totem_of_undying"), o -> o instanceof String);
        b.pop();

        b.comment("Spawners that cannot be shut down with torches, take longer to break, bite back and wear out (server side).")
                .push("harder_spawners");
        HS_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        HS_SPEED = b.comment("Breaking a spawner takes this many times longer (1 = vanilla).")
                .defineInRange("break_time_multiplier", 4.0, 1.0, 100.0);
        HS_REVENGE = b.comment("Revenge: effects the spawner puts on a player who is breaking it (while they do, and 3 seconds after).",
                "Format \"<effect id>=<level>\", level 1 = I. An empty list = no revenge. Other mods' effects work too.",
                "Example: [\"minecraft:mining_fatigue=2\", \"minecraft:blindness=1\", \"minecraft:poison=1\"]")
                .defineListAllowEmpty("revenge_effects", List.of("minecraft:mining_fatigue=1", "minecraft:blindness=1"), o -> o instanceof String);
        HS_REVENGE_SOUND = b.comment("The spawner groans and smokes while it is being broken (the sounds of the original mod).")
                .define("revenge_sound", true);
        HS_LIGHT_RADIUS = b.comment("Bright blocks (and lava or other light-giving fluids from a bucket) cannot be placed this close to a spawner,",
                "the spawner puts them out. 0 = off.").defineInRange("no_light_radius", 8, 0, 16);
        HS_LIGHT_LEVEL = b.comment("A block counts as bright when it gives at least this much light.")
                .defineInRange("no_light_min_level", 8, 1, 15);
        HS_FAIL = b.comment("Chance in percent that a spawner fails with each mob it spawns (0.2 = once in 500 spawns on average, 0 = never).")
                .defineInRange("fail_chance_percent", 0.2, 0.0, 100.0);
        HS_IMMUNE = b.comment("Mobs whose spawners never fail. Entity ids, #tags or somemod:*.")
                .defineListAllowEmpty("never_fail_mobs", List.of("minecraft:pig", "minecraft:cow", "minecraft:sheep",
                        "minecraft:parrot", "minecraft:blaze"), o -> o instanceof String);
        HS_STUN = b.comment("A failing spawner is stunned for this many minutes (1-27) instead of breaking. 0 = it breaks.")
                .defineInRange("stun_minutes", 0, 0, 27);
        HS_EXPLODE = b.comment("Chance in percent that a spawner explodes when it fails (only when it breaks).")
                .defineInRange("explode_percent", 33.0, 0.0, 100.0);
        b.pop();

        b.comment("Mobs go after whoever hurts them most instead of whoever hit them last (server side).").push("aggro_fix");
        AF_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        AF_MEMORY = b.comment("How long, in seconds, a mob remembers damage.").defineInRange("memory_seconds", 30, 1, 600);
        AF_PROVOKE = b.comment("The Provocation enchantment: damage counts (1 + level) times as much for who a mob goes after.",
                "Levels of the main hand and off hand add up. Off: it cannot be found, bought or applied, and does nothing.")
                .define("provocation_enchantment", true);
        AF_BAIT = b.comment("The Baiting enchantment: using the item draws the attention of hostile mobs around.",
                "Off: it cannot be found, bought or applied, and does nothing.").define("baiting_enchantment", true);
        AF_BAIT_RADIUS = b.comment("Baiting: radius in blocks.").defineInRange("baiting_radius", 16, 2, 64);
        AF_BAIT_COOLDOWN = b.comment("Baiting: cooldown of the item in ticks.").defineInRange("baiting_cooldown_ticks", 200, 0, 12000);
        AF_BAIT_AMOUNT = b.comment("Baiting: how much damage worth of attention it draws, per enchantment level.")
                .defineInRange("baiting_amount_per_level", 10.0, 0.0, 1000.0);
        b.pop();

        b.comment("A screen to look through the screenshots you have taken (client only). Opens from a button on the title screen",
                "and on the pause screen, or with a key (\"Screenshots\" in the controls menu).").push("screenshot_viewer");
        SV_ENABLED = b.comment("Master switch for this feature. Off: no button, and the key is hidden from the controls list.")
                .define("enabled", true);
        b.pop();

        b.comment("Item tooltips of tools show how fast they mine (client only).").push("mining_speed_info");
        MS_ENABLED = b.comment("Show the mining speed in the tooltip of tools.").define("enabled", true);
        MS_QUARK = b.comment("With Quark's attribute tooltips: put the values into Quark's row, with icons and arrows against the tool in your hand.",
                "Off (or without Quark): two plain grey lines.").define("quark_tooltips", true);
        MS_LEVEL = b.comment("Also show the harvest level (0 wood, 1 stone, 2 iron, 3 diamond, 4 netherite).").define("harvest_level", true);
        b.pop();

        b.comment("A nether portal remembers where you came from: going back through the same portal brings you out of the portal",
                "you entered, not a neighbour's (server side).").push("nether_portal_fix");
        NP_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("Snow layers fall when the block under them goes away, instead of breaking (server side).").push("falling_snow");
        FS_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        FS_EFFECTS = b.comment("Snow particles and a sound when a falling layer lands. Layers that land on snow are always added to it.")
                .define("effects", true);
        b.pop();

        b.comment("Bees: smaller, more of them, bigger hives, faster honey (both sides; the size is also drawn by the client).")
                .push("realistic_bees");
        RB_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        RB_SCALE = b.comment("Size of a bee compared to vanilla (1 = vanilla). The hitbox follows.")
                .defineInRange("bee_size", 0.75, 0.1, 3.0);
        RB_MAX = b.comment("How many bees a hive or nest holds (vanilla 3).").defineInRange("max_bees_per_hive", 6, 1, 20);
        RB_EXTRA = b.comment("Whenever a bee spawns on its own, this many more bees spawn next to it.")
                .defineInRange("extra_spawns_per_bee", 2, 0, 20);
        RB_BIRTHS = b.comment("A hive full of honey that still has room for more bees uses the honey up to hatch a baby bee.")
                .define("hive_births", true);
        RB_BIRTH_SECONDS = b.comment("Hive births: on average this many seconds pass until a suitable hive hatches a bee.")
                .defineInRange("birth_interval_seconds", 180, 5, 3600);
        RB_FAST = b.comment("More bees in the hive make it fill with honey faster.").define("more_bees_more_honey", true);
        RB_FAST_PCT = b.comment("How many percent faster per bee in the hive besides the first one.")
                .defineInRange("honey_speedup_percent_per_bee", 25, 0, 200);
        RB_CAMPFIRE = b.comment("Bees take no damage from campfires.").define("campfire_safe_bees", true);
        b.pop();

        b.comment("Fixes of bee bugs (server and client side).").push("bee_fix");
        BX_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        BX_EGGS = b.comment("Bees do not trample turtle eggs (MC-248332).").define("turtle_eggs", true);
        BX_DEATH = b.comment("A dying bee falls over all the way, like the other arthropods (MC-234364, client side).")
                .define("death_animation", true);
        BX_GRAVITY = b.comment("A bee that is not flying anywhere stays in the air instead of dropping (MC-190042).")
                .define("hover_when_idle", true);
        b.pop();

        b.comment("Tooltip of a beehive or bee nest item: how many bees it holds and how much honey (client only).")
                .push("bee_info");
        BI_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        b.pop();

        b.comment("Inventory helpers with the mouse (client only).").push("mouse_tweaks");
        MT_ENABLED = b.comment("Master switch for this feature.").define("enabled", true);
        MT_RMB = b.comment("Hold the right button with an item on the cursor and drag over slots: one item goes into each slot.")
                .define("rmb_drag", true);
        MT_LMB_ITEM = b.comment("Hold the left button with an item on the cursor and drag over slots holding the same item: they are picked up.")
                .define("lmb_drag_with_item", true);
        MT_LMB_SHIFT = b.comment("Hold shift and the left button with an empty cursor and drag over slots: each one is quick-moved.")
                .define("lmb_drag_shift_move", true);
        MT_WHEEL = b.comment("Mouse wheel over a slot: one item at a time moves to the other inventory (or comes back from it).")
                .define("wheel", true);
        MT_WHEEL_DIR = b.comment("NORMAL: wheel up sends one item out of the slot, wheel down pulls one in. INVERTED: the other way round.")
                .defineEnum("wheel_direction", WheelDirection.NORMAL);
        b.pop();

        SPEC = b.build();
    }

    // ---- snapshot read by the rest of the mod --------------------------------------------------
    public static volatile boolean loaded;

    public static volatile boolean stacksEnabled;
    public static volatile int blocks = 64, items = 64, books = 64, potions = 64, food = 64;
    public static volatile Rule[] rules = new Rule[0];
    /** Largest stack size any rule may produce; used wherever vanilla hard-codes 64 for containers. */
    public static volatile int containerLimit = 64;

    public static volatile boolean swapEnabled;
    public static volatile int swapSpeedPercent = 500;

    public static volatile boolean advEnabled;
    public static volatile int advScale = 100;
    public static volatile boolean advFade = true;
    public static volatile int advIconDone = 0xFFFFFF, advIconTodo = 0xFFFFFF, advTitleDone = 0xFFFFFF, advTitleTodo = 0xFFFFFF;
    public static volatile CriteriaDetail advCriteria = CriteriaDetail.DEFAULT;

    public static volatile boolean bedsSafe;

    public static volatile boolean fallEnabled;
    public static volatile double waterMinDistance = 2.2, grassToDirt = 2.9;
    public static volatile int[] waterPercent = {100, 50, 0};
    public static volatile float hayMultiplier = 0.2F;
    public static volatile BlockRule[] breakRules = new BlockRule[0];

    public static volatile boolean cleanView;

    public static volatile boolean campfireEnabled;
    public static volatile double campfireRadius = 6;
    public static volatile int campfireTicks = 100;
    public static volatile BlockRule[] campfireBlocks = new BlockRule[0];
    public static volatile EffectRule[] campfireEffects = new EffectRule[0];

    public static volatile boolean darkBarEnabled;
    public static volatile boolean hoverZoomEnabled, wiggleEnabled;
    public static volatile boolean noSlotHighlight, menuAnimYield = true, menuAnimOverlays;
    public static volatile boolean cutThrough, cutThroughWeapons, realisticNametag, nametagSpectator, dynamicCrosshair, crosshairBlocks, crosshairEntities;
    public static volatile boolean craftingInventory, craftingTable = true, craftingYield = true, craftingTweaks, craftingRotate, craftingBalance, craftingClear;
    public static volatile boolean fancyToasts = true;
    public static volatile ToastAnimation toastAnim = ToastAnimation.STANDARD;
    public static volatile String toastStyle = "default";
    public static volatile String[] toastSounds = {"", "", "minecraft:ui.toast.challenge_complete"};
    public static volatile double toastSeconds = 5.0;
    public static volatile int toastVolume = 100;
    public static volatile boolean invMove = true, invMoveContainers = true, invMoveOthers;
    public static volatile java.util.List<String> invMoveBlocked = java.util.List.of();
    public static volatile boolean anvilKeep = true, anvilNoGrowth = true, anvilFreeRepair, anvilNameTag = true;
    public static volatile int anvilRenameCost = 1;
    public static volatile boolean magicKeep = true, magicHover = true, magicReroll = true, magicKeepBook, magicShowAll;
    public static volatile int magicRerollLevels = 1, magicRerollLapis;
    public enum BabyZombies { ALLOW, NONE, RUNNERS }
    public static volatile boolean noLavaDripping = true, noZombieVillagers, noBabyZombieVillagers, noPhantoms, noNightSkip,
            smoothSleep, noExperimentalWarning = true;
    public static volatile BabyZombies babyZombies = BabyZombies.ALLOW;
    public static volatile int smoothSleepSpeed = 10;
    public static volatile double dayLength = 1.0, nightLength = 1.0, plantGrowth = 1.0;
    public static volatile boolean obEnabled = true, obArmorOn = true;
    public static volatile boolean chatAnimation;
    public static volatile boolean playHoursOnly, betterPing, pingBars = true, itemHighlighter, alwaysEat;

    /** The click on the time in the world list: flips the format and keeps it in the file. */
    public static void togglePlayHours() {
        playHoursOnly = !playHoursOnly;
        WP_HOURS.set(playHoursOnly);
        WP_HOURS.save();
    }
    public static volatile int[] obHealth = {0xFF3030}, obAbsorption = {0xFFC21A}, obArmor = {0xFFFFFF};

    private static int[] colors(List<? extends String> list, int fallback) {
        java.util.ArrayList<Integer> out = new java.util.ArrayList<>();
        for (String c : list) {
            try {
                out.add(Integer.parseInt(c.trim().replace("#", ""), 16) & 0xFFFFFF);
            } catch (NumberFormatException ignored) {
            }
        }
        if (out.isEmpty()) out.add(fallback);
        return out.stream().mapToInt(Integer::intValue).toArray();
    }
    public static volatile boolean hideKeys = true;
    public static volatile java.util.Set<String> hiddenKeyNames = java.util.Set.of(), hiddenCategories = java.util.Set.of();
    public static volatile boolean effectInsights = true, effectInsightsName = true, effectInsightsMod, effectInsightsId;
    public static volatile int effectInsightsWidth = 180;
    public static volatile java.util.List<String> noSlideScreens = java.util.List.of();
    public static volatile BlockRule[] cutThroughExcluded = new BlockRule[0];
    public static volatile Rule[] crosshairItems = new Rule[0];
    public static volatile boolean menuAnimEnabled, containerAnim, buttonZoomEnabled, menuBlur;
    public static volatile int menuAnimSpeed = 200, menuAnimOffset = 15, buttonZoomPercent = 106, blurRadius = 5;
    public static volatile int hoverZoomPercent = 125, wigglePercent = 100;
    public static volatile BarMode darkBarMode = BarMode.AUTO;

    public static volatile boolean outlineHidden, accuratePlacement, serverCompatible;
    public static volatile boolean clickableAdvancements, thornyEnabled, sittingEnabled, lyingEnabled, climbEnabled;
    public static volatile int advBlinks = 3;
    public static volatile boolean worldPlayTime, chatHeads, boneMealEnabled, boneMealWart, boneMealChorus, raidTotems,
            spawnersEnabled, aggroEnabled, aggroProvocation, aggroBaiting;
    public static volatile int boneMealHeight = 3, spawnerLightRadius = 8, spawnerLightLevel = 8,
            spawnerStun, aggroMemoryTicks = 600, baitRadius = 16, baitCooldown = 200;
    public static volatile EffectRule[] spawnerRevengeEffects = new EffectRule[0];
    public static volatile boolean spawnerRevengeSound = true;
    public static volatile boolean screenshotViewer, miningSpeedInfo, miningSpeedQuark, miningSpeedLevel, portalFix, fallingSnow, fallingSnowEffects, realisticBees, beeBirths,
            beeCampfireSafe, beeFastHoney, beeFixEnabled, beeFixEggs, beeFixDeath, beeFixGravity, beeInfo;
    public static volatile int beesPerHive = 6, beeExtraSpawns = 2, beeBirthTicks = 3600, beeFastPercent = 25;
    public static volatile double beeScale = 0.75;
    public static volatile double spawnerSpeed = 4, spawnerFail = 0.2, spawnerExplode = 33, baitAmount = 10;
    public static volatile java.util.Set<ResourceLocation> boneMealPlants = java.util.Set.of(), raidTotemItems = java.util.Set.of();
    public static volatile EntityRule[] spawnerImmune = new EntityRule[0];
    public static volatile java.util.Set<ResourceLocation> thornyTypes = java.util.Set.of();

    public static volatile boolean chopEnabled, chopNeedLeaves, chopBreakLeaves, chopCreative, chopNeedAxe, chopJadeLeft, chopJadeProgress, chopDropAtHit;
    public static volatile ProgressMessage chopProgressMessage = ProgressMessage.AUTO;
    public static volatile ChopMode chopDefaultMode = ChopMode.ON;
    public static volatile ChopAlgorithm chopAlgorithm = ChopAlgorithm.LOGARITHMIC;
    public static volatile int chopMaxLogs = 1024, chopMaxLeaves = 1024, chopLeafDistance = 7;
    public static volatile double chopA = 10, chopLinearPer = 1, chopLinearBase = 0;
    public static volatile BlockRule[] chopLogs = new BlockRule[0], chopLogExceptions = new BlockRule[0], chopLeaves = new BlockRule[0];

    public static volatile boolean boatsEnabled;
    public static volatile EntityRule[] boatBoard = new EntityRule[0], boatStay = new EntityRule[0];

    public static volatile boolean mouseTweaks, mtRmb, mtLmbItem, mtLmbShift, mtWheel;
    public static volatile WheelDirection mtWheelDir = WheelDirection.NORMAL;

    /** One line of an entity list: id, #tag or mod:*. */
    public record EntityRule(ResourceLocation id, TagKey<EntityType<?>> tag, String namespace) {
        public boolean matches(EntityType<?> type) {
            if (tag != null) return type.is(tag);
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            return id != null ? id.equals(key) : namespace.equals(key.getNamespace());
        }

        public static boolean any(EntityRule[] rules, EntityType<?> type) {
            for (EntityRule r : rules) if (r.matches(type)) return true;
            return false;
        }
    }

    /** One "effect=level" line; amplifier is level - 1. */
    public record EffectRule(ResourceLocation id, int amplifier) {}

    /** One "what=distance[,nodrop]" line. */
    public record BlockRule(ResourceLocation id, TagKey<Block> tag, String namespace, float distance, boolean drops) {
        public boolean matches(BlockState state) {
            if (tag != null) return state.is(tag);
            ResourceLocation key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            return id != null ? id.equals(key) : namespace.equals(key.getNamespace());
        }
    }

    /** One "what=size" line. */
    public record Rule(ResourceLocation id, TagKey<Item> tag, String namespace, int size) {
        boolean matches(Item item, ResourceLocation key) {
            if (id != null) return id.equals(key);
            if (tag != null) return item.builtInRegistryHolder().is(tag);
            return namespace.equals(key.getNamespace());
        }
    }

    static void onLoad(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) return;
        reload();
    }

    private static void reload() {
        stacksEnabled = BS_ENABLED.get();
        blocks = BS_BLOCKS.get();
        items = BS_ITEMS.get();
        books = BS_BOOKS.get();
        potions = BS_POTIONS.get();
        food = BS_FOOD.get();
        List<Rule> parsed = new ArrayList<>();
        for (String line : BS_OVERRIDES.get()) {
            Rule r = parse(line);
            if (r != null) parsed.add(r);
        }
        rules = parsed.toArray(new Rule[0]);
        int limit = 64;
        if (stacksEnabled) {
            limit = Math.max(limit, Math.max(Math.max(blocks, items), Math.max(Math.max(books, potions), food)));
            for (Rule r : rules) limit = Math.max(limit, r.size());
        }
        containerLimit = limit;

        swapEnabled = SS_ENABLED.get();
        swapSpeedPercent = SS_SPEED.get();

        advEnabled = BA_ENABLED.get();
        advScale = BA_SCALE.get();
        advFade = BA_FADE.get();
        advIconDone = color(BA_ICON_DONE.get());
        advIconTodo = color(BA_ICON_TODO.get());
        advTitleDone = color(BA_TITLE_DONE.get());
        advTitleTodo = color(BA_TITLE_TODO.get());
        advCriteria = BA_CRITERIA.get();

        bedsSafe = BED_ENABLED.get();

        fallEnabled = BF_ENABLED.get();
        waterMinDistance = BF_WATER_MIN.get();
        grassToDirt = BF_GRASS_DIRT.get();
        hayMultiplier = BF_HAY.get() / 100F;
        List<? extends Integer> pct = BF_WATER_PCT.get();
        int[] water = new int[Math.max(1, pct.size())];
        for (int i = 0; i < pct.size(); i++) water[i] = pct.get(i);
        waterPercent = water;
        List<BlockRule> blockRules = new ArrayList<>();
        for (String line : BF_BREAK.get()) {
            BlockRule r = parseBlockRule(line);
            if (r != null) blockRules.add(r);
        }
        breakRules = blockRules.toArray(new BlockRule[0]);

        cleanView = CV_ENABLED.get();

        campfireEnabled = CF_ENABLED.get();
        campfireRadius = CF_RADIUS.get();
        campfireTicks = CF_SECONDS.get() * 20;
        campfireBlocks = blockMatchers(CF_BLOCKS.get(), "comfortable_campfires.blocks");
        List<EffectRule> effects = new ArrayList<>();
        for (String line : CF_EFFECTS.get()) {
            EffectRule r = parseEffect(line);
            if (r != null) effects.add(r);
        }
        campfireEffects = effects.toArray(new EffectRule[0]);

        hoverZoomEnabled = HZ_ENABLED.get();
        hoverZoomPercent = HZ_SCALE.get();
        wiggleEnabled = WG_ENABLED.get();
        wigglePercent = WG_STRENGTH.get();
        cutThrough = CT_ENABLED.get();
        cutThroughWeapons = CT_WEAPONS.get();
        cutThroughExcluded = blockMatchers(CT_EXCLUDE.get(), "cut_through.excluded_blocks");
        realisticNametag = RN_ENABLED.get();
        nametagSpectator = RN_SPECTATOR.get();
        dynamicCrosshair = DC_ENABLED.get();
        crosshairBlocks = DC_BLOCKS.get();
        crosshairEntities = DC_ENTITIES.get();
        crosshairItems = itemMatchers(DC_ITEMS.get(), "dynamic_crosshair.aiming_items");
        craftingTweaks = CW_ENABLED.get();
        craftingYield = CW_YIELD.get();
        craftingInventory = CW_INVENTORY.get();
        craftingTable = CW_TABLE.get();
        noSlideScreens = java.util.List.copyOf(MA_SKIP.get());
        craftingRotate = CW_ROTATE.get();
        craftingBalance = CW_BALANCE.get();
        craftingClear = CW_CLEAR.get();
        fancyToasts = FT_ENABLED.get();
        toastAnim = FT_ANIM.get();
        toastStyle = FT_STYLE.get();
        toastSeconds = FT_SECONDS.get();
        toastVolume = FT_VOLUME.get();
        invMove = IM_ENABLED.get();
        invMoveContainers = IM_CONT.get();
        invMoveOthers = IM_OTHER.get();
        invMoveBlocked = java.util.List.copyOf(IM_BLOCK.get());
        anvilKeep = AE_KEEP.get();
        anvilNoGrowth = AE_NOGROW.get();
        anvilFreeRepair = AE_FREE.get();
        anvilRenameCost = AE_RENAME.get();
        anvilNameTag = AE_TAG.get();
        magicKeep = EM_KEEP.get();
        magicHover = EM_HOVER.get();
        magicReroll = EM_REROLL.get();
        magicKeepBook = EM_BOOK.get();
        magicRerollLevels = EM_LEVELS.get();
        magicRerollLapis = EM_LAPIS.get();
        magicShowAll = EM_ALL.get();
        noLavaDripping = ZU_LAVA.get();
        babyZombies = ZU_BABY.get();
        noZombieVillagers = ZU_NOVIL.get();
        noBabyZombieVillagers = ZU_NOBABYVIL.get();
        noPhantoms = ZU_INSOMNIA.get();
        noNightSkip = ZU_NOSKIP.get();
        smoothSleep = ZU_SMOOTH.get();
        smoothSleepSpeed = ZU_SPEED.get();
        dayLength = ZU_DAY.get();
        nightLength = ZU_NIGHT.get();
        plantGrowth = ZU_PLANTS.get();
        noExperimentalWarning = ZU_EXP.get();
        obEnabled = OB_ENABLED.get();
        obArmorOn = OB_ARMOR_ON.get();
        obHealth = colors(OB_HEALTH.get(), 0xFF3030);
        obAbsorption = colors(OB_ABS.get(), 0xFFC21A);
        obArmor = colors(OB_ARM.get(), 0xFFFFFF);
        hideKeys = HK_ENABLED.get();
        hiddenKeyNames = java.util.Set.copyOf(HK_KEYS.get());
        hiddenCategories = java.util.Set.copyOf(HK_CATS.get());
        effectInsights = EI_ENABLED.get();
        effectInsightsName = EI_NAME.get();
        effectInsightsMod = EI_MOD.get();
        effectInsightsId = EI_ID.get();
        effectInsightsWidth = EI_WIDTH.get();
        toastSounds = new String[]{FT_TASK.get(), FT_GOAL.get(), FT_CHALLENGE.get()};
        noSlotHighlight = NS_SLOT.get();
        menuAnimEnabled = MA_ENABLED.get();
        menuAnimSpeed = MA_SPEED.get();
        menuAnimOffset = MA_OFFSET.get();
        containerAnim = MA_CONTAINERS.get();
        menuAnimYield = MA_YIELD.get();
        menuAnimOverlays = MA_OVERLAYS.get();
        buttonZoomEnabled = BZ_ENABLED.get();
        buttonZoomPercent = BZ_SCALE.get();
        menuBlur = MB_ENABLED.get();
        blurRadius = MB_RADIUS.get();

        darkBarEnabled = DW_ENABLED.get();
        darkBarMode = DW_MODE.get();

        outlineHidden = RH_ENABLED.get();
        accuratePlacement = ABP_ENABLED.get();
        serverCompatible = SC_ENABLED.get();
        clickableAdvancements = CA_ENABLED.get();
        advBlinks = CA_BLINKS.get();
        thornyEnabled = TB_ENABLED.get();
        sittingEnabled = SIT_ENABLED.get();
        lyingEnabled = LIE_ENABLED.get();
        climbEnabled = CLIMB_ENABLED.get();
        worldPlayTime = WP_ENABLED.get();
        playHoursOnly = WP_HOURS.get();
        betterPing = PING_ENABLED.get();
        pingBars = PING_BARS.get();
        itemHighlighter = IH_ENABLED.get();
        alwaysEat = AE_ENABLED.get();
        chatHeads = CH_ENABLED.get();
        chatAnimation = CHAT_ANIM.get();
        boneMealEnabled = UB_ENABLED.get();
        boneMealPlants = idSet(UB_PLANTS.get(), "universal_bone_meal.stacking_plants");
        boneMealHeight = UB_HEIGHT.get();
        boneMealWart = UB_WART.get();
        boneMealChorus = UB_CHORUS.get();
        raidTotems = RT_ENABLED.get();
        raidTotemItems = idSet(RT_ITEMS.get(), "no_raid_totems.items");
        spawnersEnabled = HS_ENABLED.get();
        spawnerSpeed = HS_SPEED.get();
        spawnerRevengeEffects = effectRules(HS_REVENGE.get(), "harder_spawners.revenge_effects");
        spawnerRevengeSound = HS_REVENGE_SOUND.get();
        screenshotViewer = SV_ENABLED.get();
        miningSpeedInfo = MS_ENABLED.get();
        miningSpeedQuark = MS_QUARK.get();
        miningSpeedLevel = MS_LEVEL.get();
        portalFix = NP_ENABLED.get();
        fallingSnow = FS_ENABLED.get();
        fallingSnowEffects = FS_EFFECTS.get();
        realisticBees = RB_ENABLED.get();
        beeScale = RB_SCALE.get();
        beesPerHive = RB_MAX.get();
        beeExtraSpawns = RB_EXTRA.get();
        beeBirths = RB_BIRTHS.get();
        beeBirthTicks = RB_BIRTH_SECONDS.get() * 20;
        beeFastHoney = RB_FAST.get();
        beeFastPercent = RB_FAST_PCT.get();
        beeCampfireSafe = RB_CAMPFIRE.get();
        beeFixEnabled = BX_ENABLED.get();
        beeFixEggs = BX_EGGS.get();
        beeFixDeath = BX_DEATH.get();
        beeFixGravity = BX_GRAVITY.get();
        beeInfo = BI_ENABLED.get();
        spawnerLightRadius = HS_LIGHT_RADIUS.get();
        spawnerLightLevel = HS_LIGHT_LEVEL.get();
        spawnerFail = HS_FAIL.get();
        spawnerImmune = entityRules(HS_IMMUNE.get(), "harder_spawners.never_fail_mobs");
        spawnerStun = HS_STUN.get();
        spawnerExplode = HS_EXPLODE.get();
        aggroEnabled = AF_ENABLED.get();
        aggroMemoryTicks = AF_MEMORY.get() * 20;
        aggroProvocation = AF_PROVOKE.get();
        aggroBaiting = AF_BAIT.get();
        baitRadius = AF_BAIT_RADIUS.get();
        baitCooldown = AF_BAIT_COOLDOWN.get();
        baitAmount = AF_BAIT_AMOUNT.get();
        java.util.Set<ResourceLocation> thorny = new java.util.HashSet<>();
        for (String id : TB_TYPES.get()) {
            ResourceLocation key = ResourceLocation.tryParse(id.trim());
            if (key != null) thorny.add(key);
            else QualityLite.LOGGER.warn("Ignoring invalid thorny_bush_protection.damage_types entry '{}'", id);
        }
        thornyTypes = java.util.Set.copyOf(thorny);

        chopEnabled = TC_ENABLED.get();
        chopDefaultMode = TC_MODE.get();
        chopLogs = blockMatchers(TC_LOGS.get(), "tree_chop.logs");
        chopLogExceptions = blockMatchers(TC_LOG_EXC.get(), "tree_chop.log_exceptions");
        chopLeaves = blockMatchers(TC_LEAVES.get(), "tree_chop.leaves");
        chopNeedLeaves = TC_NEED_LEAVES.get();
        chopMaxLogs = TC_MAX_LOGS.get();
        chopBreakLeaves = TC_BREAK_LEAVES.get();
        chopLeafDistance = TC_LEAF_DIST.get();
        chopMaxLeaves = TC_MAX_LEAVES.get();
        chopAlgorithm = TC_ALGO.get();
        chopA = TC_LOG_A.get();
        chopLinearPer = TC_LIN_PER.get();
        chopLinearBase = TC_LIN_BASE.get();
        chopCreative = TC_CREATIVE.get();
        chopNeedAxe = TC_NEED_AXE.get();
        chopProgressMessage = TC_PROGRESS.get();
        chopJadeProgress = TC_JADE_PROGRESS.get();
        chopJadeLeft = TC_JADE_LEFT.get();
        chopDropAtHit = TC_DROP_AT_HIT.get();

        boatsEnabled = HB_ENABLED.get();
        boatBoard = entityRules(HB_BOARD.get(), "harder_monster_boats.monsters_may_board");
        boatStay = entityRules(HB_STAY.get(), "harder_monster_boats.stay_in_boat_when_hurt");

        mouseTweaks = MT_ENABLED.get();
        mtRmb = MT_RMB.get();
        mtLmbItem = MT_LMB_ITEM.get();
        mtLmbShift = MT_LMB_SHIFT.get();
        mtWheel = MT_WHEEL.get();
        mtWheelDir = MT_WHEEL_DIR.get();

        loaded = true;
        StackSizes.invalidate();
    }

    private static Rule parse(String line) {
        try {
            int eq = line.lastIndexOf('=');
            if (eq < 0) throw new IllegalArgumentException("missing '='");
            String what = line.substring(0, eq).trim();
            int size = Math.max(1, Math.min(MAX_STACK, Integer.parseInt(line.substring(eq + 1).trim())));
            if (what.startsWith("#")) {
                return new Rule(null, TagKey.create(BuiltInRegistries.ITEM.key(), new ResourceLocation(what.substring(1))), null, size);
            }
            if (what.endsWith(":*")) {
                return new Rule(null, null, what.substring(0, what.length() - 2), size);
            }
            return new Rule(new ResourceLocation(what), null, null, size);
        } catch (RuntimeException e) {
            QualityLite.LOGGER.warn("Ignoring invalid bigger_stacks.overrides entry '{}': {}", line, e.getMessage());
            return null;
        }
    }

    private static BlockRule parseBlockRule(String line) {
        try {
            int eq = line.lastIndexOf('=');
            if (eq < 0) throw new IllegalArgumentException("missing '='");
            String what = line.substring(0, eq).trim();
            String[] opts = line.substring(eq + 1).split(",");
            float distance = Float.parseFloat(opts[0].trim());
            boolean drops = true;
            for (int i = 1; i < opts.length; i++) {
                if (opts[i].trim().equalsIgnoreCase("nodrop")) drops = false;
                else throw new IllegalArgumentException("unknown option '" + opts[i].trim() + "'");
            }
            if (what.startsWith("#")) {
                return new BlockRule(null, TagKey.create(Registries.BLOCK, new ResourceLocation(what.substring(1))), null, distance, drops);
            }
            if (what.endsWith(":*")) return new BlockRule(null, null, what.substring(0, what.length() - 2), distance, drops);
            return new BlockRule(new ResourceLocation(what), null, null, distance, drops);
        } catch (RuntimeException e) {
            QualityLite.LOGGER.warn("Ignoring invalid break_my_fall.break_on_fall entry '{}': {}", line, e.getMessage());
            return null;
        }
    }

    private static EntityRule[] entityRules(List<? extends String> lines, String where) {
        List<EntityRule> out = new ArrayList<>();
        for (String line : lines) {
            try {
                String what = line.trim();
                if (what.startsWith("#")) {
                    out.add(new EntityRule(null, TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(what.substring(1))), null));
                } else if (what.endsWith(":*")) {
                    out.add(new EntityRule(null, null, what.substring(0, what.length() - 2)));
                } else {
                    out.add(new EntityRule(new ResourceLocation(what), null, null));
                }
            } catch (RuntimeException e) {
                QualityLite.LOGGER.warn("Ignoring invalid {} entry '{}': {}", where, line, e.getMessage());
            }
        }
        return out.toArray(new EntityRule[0]);
    }

    private static EffectRule[] effectRules(List<? extends String> lines, String where) {
        List<EffectRule> out = new ArrayList<>();
        for (String line : lines) {
            EffectRule r = parseEffect(line);
            if (r != null) out.add(r);
        }
        return out.toArray(new EffectRule[0]);
    }

    private static java.util.Set<ResourceLocation> idSet(List<? extends String> lines, String where) {
        java.util.Set<ResourceLocation> out = new java.util.HashSet<>();
        for (String line : lines) {
            ResourceLocation id = ResourceLocation.tryParse(line.trim());
            if (id != null) out.add(id);
            else QualityLite.LOGGER.warn("Ignoring invalid {} entry '{}'", where, line);
        }
        return java.util.Set.copyOf(out);
    }

    private static BlockRule[] blockMatchers(List<? extends String> lines, String where) {
        List<BlockRule> out = new ArrayList<>();
        for (String line : lines) {
            BlockRule r = parseBlockMatcher(line, where);
            if (r != null) out.add(r);
        }
        return out.toArray(new BlockRule[0]);
    }

    private static BlockRule parseBlockMatcher(String line, String where) {
        try {
            String what = line.trim();
            if (what.startsWith("#")) {
                return new BlockRule(null, TagKey.create(Registries.BLOCK, new ResourceLocation(what.substring(1))), null, 0, true);
            }
            if (what.endsWith(":*")) return new BlockRule(null, null, what.substring(0, what.length() - 2), 0, true);
            return new BlockRule(new ResourceLocation(what), null, null, 0, true);
        } catch (RuntimeException e) {
            QualityLite.LOGGER.warn("Ignoring invalid {} entry '{}': {}", where, line, e.getMessage());
            return null;
        }
    }

    private static EffectRule parseEffect(String line) {
        try {
            int eq = line.lastIndexOf('=');
            String id = (eq < 0 ? line : line.substring(0, eq)).trim();
            int level = eq < 0 ? 1 : Integer.parseInt(line.substring(eq + 1).trim());
            return new EffectRule(new ResourceLocation(id), Math.max(0, Math.min(255, level - 1)));
        } catch (RuntimeException e) {
            QualityLite.LOGGER.warn("Ignoring invalid comfortable_campfires.effects entry '{}': {}", line, e.getMessage());
            return null;
        }
    }

    private static int color(String s) {
        try {
            String t = s.trim();
            if (t.startsWith("#")) t = t.substring(1);
            return Integer.parseInt(t, 16) & 0xFFFFFF;
        } catch (RuntimeException e) {
            return 0xFFFFFF;
        }
    }

    /** Lines of an item list (id, #tag or mod:*). */
    public static Rule[] itemMatchers(List<? extends String> lines, String where) {
        List<Rule> out = new ArrayList<>();
        for (String line : lines) {
            String what = line.trim();
            try {
                if (what.startsWith("#")) {
                    out.add(new Rule(null, TagKey.create(Registries.ITEM, ResourceLocation.tryParse(what.substring(1))), null, 0));
                } else if (what.endsWith(":*")) {
                    out.add(new Rule(null, null, what.substring(0, what.length() - 2), 0));
                } else {
                    ResourceLocation id = ResourceLocation.tryParse(what);
                    if (id == null) throw new IllegalArgumentException("not an id");
                    out.add(new Rule(id, null, null, 0));
                }
            } catch (RuntimeException e) {
                QualityLite.LOGGER.warn("Ignoring invalid {} entry '{}': {}", where, line, e.getMessage());
            }
        }
        return out.toArray(new Rule[0]);
    }

    public static boolean anyItem(Rule[] rules, net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (Rule r : rules) if (r.matches(stack.getItem(), key)) return true;
        return false;
    }

    public static boolean anyBlock(BlockRule[] rules, BlockState state) {
        for (BlockRule r : rules) if (r.matches(state)) return true;
        return false;
    }

    private QLConfig() {}

    /** Writes the hidden keys and categories (from the screen of hidden keys) to the config file. */
    public static void setHiddenKeys(java.util.Collection<String> keys, java.util.Collection<String> categories) {
        java.util.List<String> k = new java.util.ArrayList<>(keys), c = new java.util.ArrayList<>(categories);
        java.util.Collections.sort(k);
        java.util.Collections.sort(c);
        hiddenKeyNames = java.util.Set.copyOf(k);
        hiddenCategories = java.util.Set.copyOf(c);
        try {
            HK_KEYS.set(k);
            HK_CATS.set(c);
            SPEC.save();
        } catch (RuntimeException e) {
            QualityLite.LOGGER.warn("The hidden keys could not be saved", e);
        }
    }
}
