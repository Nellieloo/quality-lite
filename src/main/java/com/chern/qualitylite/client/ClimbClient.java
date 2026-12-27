package com.chern.qualitylite.client;

import com.chern.qualitylite.Climb;
import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.QLNet;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Function;

/** Hanging on a ledge: hold the key in the air in front of an edge, A and D move along it, jump pulls you up. */
public final class ClimbClient {
    private static final IKeyConflictContext IN_AIR = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            return Minecraft.getInstance().screen == null;
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return other == this;   // the left button stays the attack button, no red mark in the controls list
        }
    };
    public static final KeyMapping KEY = new KeyMapping("key.qualitylite.climb", IN_AIR, InputConstants.Type.MOUSE,
            GLFW.GLFW_MOUSE_BUTTON_LEFT, "key.categories.qualitylite");

    private static final int UP_TICKS = 10;
    private static byte state = Climb.NONE;
    private static Direction wall = Direction.NORTH;
    private static int ticks;
    private static boolean jumpWasDown, noGravityBefore;

    /** What other players are doing, by entity id. */
    private static final class Remote {
        byte state;
        float yaw;
        int age, ttl;
    }

    private static final Map<Integer, Remote> OTHERS = new HashMap<>();

    /** The pose of a climbing player: side is -1 or 1 when the body is turned along the wall (wall on the right / left). */
    public record View(byte state, float yaw, int side, float age) {}

    /** EMF animations of a resource pack must not play while a player hangs. */
    static void registerEmf() {
        try {
            Function<Object, Boolean> climbing = e -> e instanceof Player p && view(p, 0F) != null;
            Class.forName("traben.entity_model_features.EMFAnimationApi").getMethod("registerPauseCondition", Function.class).invoke(null, climbing);
        } catch (Throwable ignored) {
            // no EMF, or a version without the pause API
        }
    }

    public static View view(Player player, float partial) {
        Minecraft mc = Minecraft.getInstance();
        byte s;
        float yaw, age;
        if (player == mc.player) {
            if (state == Climb.NONE) return null;
            s = state;
            yaw = wall.toYRot();
            age = ticks + partial;
        } else {
            Remote r = OTHERS.get(player.getId());
            if (r == null) return null;
            s = r.state;
            yaw = r.yaw;
            age = r.age + partial;
        }
        int side = 0;
        if (s == Climb.HANG) {
            float turned = Mth.wrapDegrees((player == mc.player ? player.getYRot() : player.yHeadRot) - yaw);
            if (Math.abs(turned) > 70F) side = turned > 0 ? 1 : -1;
        }
        return new View(s, yaw, side, age);
    }

    public static void received(int entity, byte s, float yaw) {
        if (s == Climb.NONE) {
            OTHERS.remove(entity);
            return;
        }
        Remote r = OTHERS.computeIfAbsent(entity, id -> new Remote());
        if (r.state != s) r.age = 0;
        r.state = s;
        r.yaw = yaw;
        r.ttl = 30;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            state = Climb.NONE;
            OTHERS.clear();
            jumpWasDown = false;
            return;
        }
        if (mc.isPaused()) return;
        boolean jump = mc.options.keyJump.isDown();
        boolean jumpPressed = jump && !jumpWasDown;
        jumpWasDown = jump;

        if (state == Climb.NONE) {
            tryStart();
        } else {
            ticks++;
            if (state == Climb.UP) climbUp(player);
            else hang(mc, player, jumpPressed);
            if (state != Climb.NONE && ticks % 10 == 0) send();
        }
        if (state != Climb.NONE) turnBody(player);

        for (Iterator<Map.Entry<Integer, Remote>> it = OTHERS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Remote> entry = it.next();
            Remote r = entry.getValue();
            Entity other = mc.level.getEntity(entry.getKey());
            r.age++;
            if (--r.ttl <= 0 || !(other instanceof Player p)) {
                it.remove();
                continue;
            }
            turnBody(p);
        }
    }

    private static void turnBody(Player player) {
        View view = view(player, 0F);
        if (view == null) return;
        float yaw = view.yaw() + view.side() * 90F;
        player.yBodyRot = yaw;
    }

    private static boolean able(LocalPlayer player) {
        return QLConfig.climbEnabled && player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isSleeping()
                && !player.isFallFlying() && !player.getAbilities().flying && !player.isInWater() && !player.isInLava();
    }

    /** @return whether the player grabbed an edge just now */
    private static boolean tryStart() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        // on the ground the left button keeps digging: an edge is only caught in the air
        if (player == null || mc.screen != null || !KEY.isDown() || !able(player) || player.onGround() || player.onClimbable()
                || player.isShiftKeyDown() || player.getDeltaMovement().y >= 0.2 || !QLNet.serverHas(QLNet.ClimbMessage.TYPE)) return false;
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) return false;
        Direction dir = player.getDirection();
        double gap = Climb.find(player, dir, player.position());
        if (Double.isNaN(gap)) return false;
        wall = dir;
        state = Climb.HANG;
        ticks = 0;
        noGravityBefore = player.isNoGravity();
        if (mc.gameMode != null) {
            mc.gameMode.stopDestroyBlock();
            if (player.isUsingItem()) mc.gameMode.releaseUsingItem(player);
        }
        hold(player);
        snap(player, gap);
        send();
        return true;
    }

    private static void hold(LocalPlayer player) {
        player.setNoGravity(true);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(false);
        player.setSprinting(false);
        player.setShiftKeyDown(false);
        player.setPose(Pose.STANDING);
        player.resetFallDistance();
    }

    private static void snap(LocalPlayer player, double gap) {
        if (gap > 0.002) player.setPos(player.getX() + wall.getStepX() * (gap - 0.001), player.getY(), player.getZ() + wall.getStepZ() * (gap - 0.001));
    }

    private static void hang(Minecraft mc, LocalPlayer player, boolean jumpPressed) {
        double gap = able(player) ? Climb.find(player, wall, player.position()) : Double.NaN;
        if (Double.isNaN(gap) || mc.screen == null && !KEY.isDown()) {
            stop(player);
            return;
        }
        hold(player);
        snap(player, gap);
        if (mc.screen != null || Math.abs(Mth.wrapDegrees(player.getYRot() - wall.toYRot())) > 70F) return;
        if (jumpPressed && ticks > 2) {
            state = Climb.UP;
            ticks = 0;
            player.setNoGravity(noGravityBefore);
            player.setDeltaMovement(0.0, 0.6, 0.0);
            send();
            return;
        }
        boolean left = mc.options.keyLeft.isDown(), right = mc.options.keyRight.isDown();
        if (left == right) return;
        Direction side = left ? wall.getCounterClockWise() : wall.getClockWise();
        Vec3 step = new Vec3(side.getStepX() * 0.1, 0.0, side.getStepZ() * 0.1);
        // only as far as the edge goes
        if (!Double.isNaN(Climb.find(player, wall, player.position().add(step)))
                && player.level().noCollision(player, player.getBoundingBox().move(step))) {
            player.setDeltaMovement(step);
        }
    }

    private static void climbUp(LocalPlayer player) {
        if (ticks >= UP_TICKS || !player.isAlive() || ticks > 3 && player.onGround()) {
            stop(player);
            return;
        }
        // over the edge, even without the forward key
        player.setDeltaMovement(wall.getStepX() * 0.12, player.getDeltaMovement().y, wall.getStepZ() * 0.12);
        player.resetFallDistance();
    }

    private static void stop(LocalPlayer player) {
        if (state == Climb.HANG) player.setNoGravity(noGravityBefore);
        state = Climb.NONE;
        player.resetFallDistance();
        send();
    }

    private static void send() {
        if (QLNet.serverHas(QLNet.ClimbMessage.TYPE)) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new QLNet.ClimbMessage(0, state, wall.toYRot()));
    }

    /** While hanging the movement keys do not move the player themselves. */
    public static void input(Player player, Input input) {
        if (player != Minecraft.getInstance().player || state == Climb.NONE) return;
        input.jumping = false;
        if (state != Climb.HANG) return;
        input.forwardImpulse = 0F;
        input.leftImpulse = 0F;
        input.up = input.down = input.left = input.right = false;
        input.shiftKeyDown = false;
    }

    /** A click on the grab button grabs the edge instead of hitting the block behind it. */
    public static boolean click(KeyMapping key) {
        if (!QLConfig.climbEnabled || !key.getKey().equals(KEY.getKey())) return false;
        return state != Climb.NONE || tryStart();
    }

    private ClimbClient() {}
}
