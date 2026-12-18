package com.ridtz.hack;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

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

    private static KeyMapping openKey;

    public static void init() {
        makeKey();

        ClientTickEvents.START_CLIENT_TICK.register(c -> {
            for (Hack h : ALL) if (h.enabled) h.onStart();
        });
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            for (Hack h : ALL) if (h.enabled) h.onEnd();

            if (openKey != null) {
                while (openKey.consumeClick()) {
                    if (c.player != null && c.mouseHandler.isMouseGrabbed()) {
                        c.gui.setScreen(new ClickGui());
                    }
                }
            }
        });
    }

        private static int rshiftCode() {
        try {
            return Class.forName("com.mojang.blaze3d.platform.InputConstants")
                    .getField("KEY_RSHIFT").getInt(null);
        } catch (Throwable t) {
            return 344;
        }
    }

    /** Crea la tecla Right Shift y la registra en Fabric. */
    private static void makeKey() {
        int code = rshiftCode();
        try {
            for (var c : KeyMapping.class.getDeclaredConstructors()) {
                Class<?>[] p = c.getParameterTypes();
                c.setAccessible(true);
                if (p.length == 3 && p[1] == int.class) {
                    openKey = (KeyMapping) c.newInstance("key.ridtzhack.menu", code, KeyMapping.Category.MISC);
                    break;
                }
                if (p.length == 4 && p[1].isEnum() && p[2] == int.class) {
                    Object type = null;
                    for (Object e : p[1].getEnumConstants()) {
                        if (((Enum<?>) e).name().equals("KEYSYM")) type = e;
                    }
                    openKey = (KeyMapping) c.newInstance("key.ridtzhack.menu", type, code, KeyMapping.Category.MISC);
                    break;
                }
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }

        if (openKey == null) return;

        String[] helpers = {
                "net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper",
                "net.fabricmc.fabric.api.client.keybinding.v1.KeyMappingHelper",
                "net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper"
        };
        for (String name : helpers) {
            try {
                Class<?> h = Class.forName(name);
                for (var m : h.getMethods()) {
                    if (!m.getName().startsWith("register")) continue;
                    if (m.getParameterCount() == 1) {
                        m.invoke(null, openKey);
                        return;
                    }
                    if (m.getParameterCount() == 2) {
                        Class<?> ctx = m.getParameterTypes()[1];
                        Object value = null;
                        for (String f : new String[]{"IN_GAME", "ALL"}) {
                            try { value = ctx.getField(f).get(null); break; } catch (Throwable ignored) {}
                        }
                        if (value != null) {
                            m.invoke(null, openKey, value);
                            return;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        System.err.println("[RIDTZHACK] No pude registrar la tecla en Fabric");
    }
    // ------------------------------------------------------------------

    static class Freecam extends Hack {
        Entity cam;
        LocalPlayer owner;
        ClientInput savedInput;

        Freecam() { super("Freecam", "Vuela la camara sin mover tu personaje"); }

        @Override public void onEnable() {
            if (mc.player == null || mc.level == null) { enabled = false; return; }
            cam = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), "RidtzCam"));
            owner = mc.player;
            cam.setNoGravity(true);
            Vec3 eye = mc.player.getEyePosition();
            cam.setPos(eye.x, eye.y - cam.getEyeHeight(), eye.z);
            cam.setYRot(mc.player.getYRot());
            cam.setXRot(mc.player.getXRot());
            cam.setOldPosAndRot();

            // input vacio: tu personaje no se mueve mientras vuelas la camara
            savedInput = mc.player.input;
            mc.player.input = new ClientInput() {};
            mc.setCameraEntity(cam);
        }

        @Override public void onDisable() {
            if (mc.player != null) mc.setCameraEntity(mc.player);
            if (owner != null && savedInput != null) owner.input = savedInput;
            cam = null;
            owner = null;
            savedInput = null;
        }

        @Override public void onStart() {
            if (cam == null) return;
            if (mc.player == null || mc.level == null || mc.player != owner) {
                enabled = false;
                onDisable();
                return;
            }
            if (!mc.mouseHandler.isMouseGrabbed()) return;

            float yaw = mc.player.getYRot();
            float pitch = mc.player.getXRot();
            double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
            double fx = -Math.sin(yr) * Math.cos(pr);
            double fy = -Math.sin(pr);
            double fz = Math.cos(yr) * Math.cos(pr);
            double rx = -Math.cos(yr), rz = -Math.sin(yr);

            double mx = 0, my = 0, mz = 0;
            if (mc.options.keyUp.isDown()) { mx += fx; my += fy; mz += fz; }
            if (mc.options.keyDown.isDown()) { mx -= fx; my -= fy; mz -= fz; }
            if (mc.options.keyLeft.isDown()) { mx -= rx; mz -= rz; }
            if (mc.options.keyRight.isDown()) { mx += rx; mz += rz; }
            if (mc.options.keyJump.isDown()) my += 1;
            if (mc.options.keyShift.isDown()) my -= 1;

            double len = Math.sqrt(mx * mx + my * my + mz * mz);
            double speed = mc.options.keySprint.isDown() ? 1.6 : 0.8;
            if (len > 0) { mx = mx / len * speed; my = my / len * speed; mz = mz / len * speed; }

            cam.setOldPosAndRot();
            cam.setPos(cam.getX() + mx, cam.getY() + my, cam.getZ() + mz);
            cam.setYRot(yaw);
            cam.setXRot(pitch);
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
