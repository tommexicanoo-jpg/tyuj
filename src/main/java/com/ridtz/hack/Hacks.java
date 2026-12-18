package com.ridtz.hack;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.player.RemotePlayer;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class Hacks {
    private Hacks() {}

    public static final List<Hack> ALL = List.of(
            new Freecam(),
            new AirJump(),
            new NoFall(),
            new Fly(),
            new Fullbright(),
            new AutoSprint()
    );

    private static boolean lastOpenKey = false;

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(c -> {
            for (Hack h : ALL) if (h.enabled) h.onStart();
        });
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            for (Hack h : ALL) if (h.enabled) h.onEnd();

            // Right Shift abre el menu
            boolean k = key(GLFW.GLFW_KEY_RIGHT_SHIFT);
            if (k && !lastOpenKey && c.player != null && c.mouseHandler.isMouseGrabbed()) {
                c.gui.setScreen(new ClickGui());
            }
            lastOpenKey = k;
        });
    }

    /** Lee el teclado directo de GLFW. */
    public static boolean key(int code) {
        long w = GLFW.glfwGetCurrentContext();
        return w != 0 && GLFW.glfwGetKey(w, code) == GLFW.GLFW_PRESS;
    }

    // ------------------------------------------------------------------

    static class Freecam extends Hack {
        Entity cam;
        Object owner;

        Freecam() { super("Freecam", "Vuela la camara sin mover tu personaje"); }

        @Override public void onEnable() {
            if (mc.player == null || mc.level == null) { enabled = false; return; }
            cam = EntityType.ARMOR_STAND.create(mc.level, EntitySpawnReason.LOAD);
            if (cam == null) { enabled = false; return; }
            owner = mc.player;
            cam.setNoGravity(true);
            Vec3 eye = mc.player.getEyePosition();
            cam.setPos(eye.x, eye.y - cam.getEyeHeight(), eye.z);
            cam.setYRot(mc.player.getYRot());
            cam.setXRot(mc.player.getXRot());
            cam.setOldPosAndRot();
            mc.setCameraEntity(cam);
        }

        @Override public void onDisable() {
            if (mc.player != null) mc.setCameraEntity(mc.player);
            cam = null;
            owner = null;
        }

        @Override public void onStart() {
            if (cam == null) return;
            if (mc.player == null || mc.level == null || mc.player != owner) {
                enabled = false;
                onDisable();
                return;
            }

            if (mc.mouseHandler.isMouseGrabbed()) {
                float yaw = mc.player.getYRot();
                float pitch = mc.player.getXRot();
                double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
                double fx = -Math.sin(yr) * Math.cos(pr);
                double fy = -Math.sin(pr);
                double fz = Math.cos(yr) * Math.cos(pr);
                double rx = -Math.cos(yr), rz = -Math.sin(yr);

                double mx = 0, my = 0, mz = 0;
                if (key(GLFW.GLFW_KEY_W)) { mx += fx; my += fy; mz += fz; }
                if (key(GLFW.GLFW_KEY_S)) { mx -= fx; my -= fy; mz -= fz; }
                if (key(GLFW.GLFW_KEY_A)) { mx -= rx; mz -= rz; }
                if (key(GLFW.GLFW_KEY_D)) { mx += rx; mz += rz; }
                if (key(GLFW.GLFW_KEY_SPACE)) my += 1;
                if (key(GLFW.GLFW_KEY_LEFT_SHIFT)) my -= 1;

                double len = Math.sqrt(mx * mx + my * my + mz * mz);
                double speed = key(GLFW.GLFW_KEY_LEFT_CONTROL) ? 1.6 : 0.8;
                if (len > 0) { mx = mx / len * speed; my = my / len * speed; mz = mz / len * speed; }

                cam.setOldPosAndRot();
                cam.setPos(cam.getX() + mx, cam.getY() + my, cam.getZ() + mz);
                cam.setYRot(yaw);
                cam.setXRot(pitch);
            }

            // Tu personaje se queda quieto
            mc.options.keyUp.setDown(false);
            mc.options.keyDown.setDown(false);
            mc.options.keyLeft.setDown(false);
            mc.options.keyRight.setDown(false);
            mc.options.keyJump.setDown(false);
            mc.options.keyShift.setDown(false);
            mc.options.keySprint.setDown(false);
        }
    }

    static class AirJump extends Hack {
        boolean last;

        AirJump() { super("AirJump", "Salta infinitamente en el aire"); }

        @Override public void onStart() {
            boolean down = mc.options.keyJump.isDown();
            if (down && !last && mc.player != null && !mc.player.onGround()) {
                Vec3 v = mc.player.getDeltaMovement();
                mc.player.setDeltaMovement(v.x, 0.42, v.z);
            }
            last = down;
        }
    }

    static class NoFall extends Hack {
        NoFall() { super("NoFall", "Sin dano por caida"); }

        @Override public void onEnd() {
            if (mc.player == null || mc.getConnection() == null) return;
            if (!mc.player.onGround() && mc.player.getDeltaMovement().y < -0.3) {
                mc.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(true, mc.player.horizontalCollision));
            }
        }
    }

    static class Fly extends Hack {
        Fly() { super("Fly", "Vuela con Espacio (subir) y Shift (bajar)"); }

        @Override public void onStart() {
            if (mc.player == null) return;
            Vec3 v = mc.player.getDeltaMovement();
            double vy = 0;
            if (mc.options.keyJump.isDown()) vy = 0.5;
            else if (mc.options.keyShift.isDown()) vy = -0.5;
            mc.player.setDeltaMovement(v.x * 1.05, vy, v.z * 1.05);
        }
    }

    static class Fullbright extends Hack {
        Fullbright() { super("Fullbright", "Ve todo iluminado"); }

        @Override public void onStart() {
            if (mc.player != null && !mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false));
            }
        }

        @Override public void onDisable() {
            if (mc.player != null) mc.player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    static class AutoSprint extends Hack {
        AutoSprint() { super("AutoSprint", "Corres solo al caminar hacia adelante"); }

        @Override public void onStart() {
            if (mc.player != null && mc.options.keyUp.isDown() && !mc.options.keyShift.isDown()) {
                mc.options.keySprint.setDown(true);
            }
        }
    }
}
